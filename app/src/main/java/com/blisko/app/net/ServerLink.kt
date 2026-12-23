package com.blisko.app.net

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.BufferedWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

data class ServerPeer(
    val id: String,
    val name: String,
    val status: String,
    val avatar: Int,
    val avatarData: String = "",
)

class ServerLink(
    private val scope: CoroutineScope,
    private val self: () -> SelfInfo,
    private val host: () -> String,
    private val port: () -> Int,
    private val serverPassword: () -> String,
    private val token: () -> String,
    private val onEvent: (NetEvent) -> Unit,
    private val onPeers: (List<ServerPeer>) -> Unit,
    private val onPeer: (ServerPeer) -> Unit,
    private val onBye: (String) -> Unit,
    private val onState: (connected: Boolean, error: String?) -> Unit,
) {
    private var job: Job? = null

    @Volatile
    private var socket: Socket? = null

    @Volatile
    private var writer: BufferedWriter? = null

    @Volatile
    private var lastError: String? = null

    @Volatile
    private var hostCache: String = ""

    @Volatile
    private var authOk: Boolean = false

    private val writeLock = Any()
    private val acks = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()

    fun start() {
        if (job?.isActive == true) return
        job = scope.launch(Dispatchers.IO) {
            var attempt = 0
            while (isActive) {
                val h = host().trim()
                val p = port()
                hostCache = h
                if (h.isEmpty()) {
                    lastError = "Najpierw ustaw adres serwera w Ustawieniach"
                    onState(false, lastError)
                    delay(4000)
                    continue
                }
                val tok = token()
                if (tok.isEmpty()) {
                    lastError = "Sesja wygasła — wyloguj się i zaloguj ponownie"
                    onState(false, lastError)
                    delay(4000)
                    continue
                }
                try {
                    lastError = null
                    authOk = false
                    val s = Socket()
                    s.tcpNoDelay = true
                    s.connect(InetSocketAddress(h, p), 5000)
                    socket = s
                    val w = s.getOutputStream().bufferedWriter(Charsets.UTF_8)
                    writer = w
                    writeLine(w, Wire.serverAuth("token", self(), serverPassword = serverPassword(), token = tok))
                    val reader = s.getInputStream().bufferedReader(Charsets.UTF_8)
                    var greetingDone = false
                    while (isActive) {
                        val line = reader.readLine() ?: break
                        val err = handleLine(line)
                        if (err != null) {
                            lastError = err
                            break
                        }
                        if (!greetingDone && authOk) {
                            greetingDone = true
                            attempt = 0
                            onState(true, null)
                        }
                    }
                    if (isActive && lastError == null) lastError = "Rozłączono z serwerem"
                } catch (e: Exception) {
                    if (isActive && lastError == null) lastError = "Nie można połączyć z serwerem"
                } finally {
                    writer = null
                    runCatching { socket?.close() }
                    socket = null
                    failAcks()
                }
                if (!isActive) break
                onState(false, lastError)
                attempt++
                delay(minOf(10000L, 1500L + 1000L * attempt))
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        writer = null
        runCatching { socket?.close() }
        socket = null
        failAcks()
        onState(false, null)
    }

    suspend fun sendMessage(json: String, messageId: String): Boolean {
        val w = writer ?: return false
        val ack = CompletableDeferred<Boolean>()
        acks[messageId] = ack
        return try {
            synchronized(writeLock) { writeLine(w, json) }
            withTimeoutOrNull(12000) { ack.await() } ?: false
        } catch (e: Exception) {
            false
        } finally {
            acks.remove(messageId)
        }
    }

    fun sendRead(json: String) = sendFire(json)

    fun sendTyping(json: String) = sendFire(json)

    fun sendPing() = sendFire(Wire.ping())

    fun sendProfile(json: String) = sendFire(json)

    fun sendLogout(json: String) = sendFire(json)

    private fun sendFire(json: String) {
        val w = writer ?: return
        runCatching { synchronized(writeLock) { writeLine(w, json) } }
    }

    private fun writeLine(w: BufferedWriter, text: String) {
        w.write(text)
        w.write("\n")
        w.flush()
    }

    private fun failAcks() {
        acks.values.forEach { it.complete(false) }
        acks.clear()
    }

    private fun handleLine(line: String): String? {
        val o = runCatching { JSONObject(line) }.getOrNull() ?: return null
        when (o.optString("t")) {
            "auth" -> {
                if (o.optBoolean("ok")) authOk = true else return o.optString("error", "Nie udało się zalogować")
            }
            "peers" -> {
                val arr = o.optJSONArray("list")
                val list = mutableListOf<ServerPeer>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { list += parsePeer(it) }
                    }
                }
                onPeers(list)
            }
            "peer" -> o.optJSONObject("peer")?.let { onPeer(parsePeer(it)) }
            "bye" -> {
                val id = o.optString("id")
                if (id.isNotEmpty()) onBye(id)
            }
            "msg" -> {
                val id = o.optString("id")
                val from = o.optString("from")
                if (id.isNotEmpty() && from.isNotEmpty()) {
                    onEvent(
                        NetEvent.Message(
                            id = id,
                            from = from,
                            name = o.optString("name", "Nieznany"),
                            avatar = o.optInt("avatar"),
                            avatarData = o.optString("avatarImg"),
                            text = o.optString("text"),
                            ts = o.optLong("ts", System.currentTimeMillis()),
                            tcpPort = 0,
                            ip = hostCache,
                            kind = o.optString("kind", "text"),
                            data = o.optString("data").takeIf { it.isNotEmpty() },
                            mime = o.optString("mime"),
                            fileName = o.optString("fname"),
                            size = o.optLong("size"),
                            durationMs = o.optLong("dur"),
                        ),
                    )
                }
            }
            "ack" -> acks.remove(o.optString("id"))?.complete(true)
            "read" -> {
                val arr = o.optJSONArray("ids")
                val ids = mutableListOf<String>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val v = arr.optString(i)
                        if (v.isNotEmpty()) ids += v
                    }
                }
                if (ids.isNotEmpty()) onEvent(NetEvent.Read(ids))
            }
            "typing" -> {
                val from = o.optString("from")
                if (from.isNotEmpty()) onEvent(NetEvent.Typing(from, o.optBoolean("on")))
            }
            "error" -> return o.optString("error", "Błąd serwera")
        }
        return null
    }

    private fun parsePeer(o: JSONObject): ServerPeer = ServerPeer(
        id = o.optString("id"),
        name = o.optString("name", "Nieznany"),
        status = o.optString("status"),
        avatar = o.optInt("avatar"),
        avatarData = o.optString("avatarImg"),
    )
}
