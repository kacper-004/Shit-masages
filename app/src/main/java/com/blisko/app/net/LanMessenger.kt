package com.blisko.app.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

sealed interface NetEvent {
    data class Message(
        val id: String,
        val from: String,
        val name: String,
        val avatar: Int,
        val text: String,
        val ts: Long,
        val tcpPort: Int,
        val ip: String,
        val kind: String = "text",
        val data: String? = null,
        val mime: String = "",
        val fileName: String = "",
        val size: Long = 0L,
        val durationMs: Long = 0L,
        val avatarData: String = "",
    ) : NetEvent

    data class Read(val ids: List<String>) : NetEvent
    data class Typing(val from: String, val on: Boolean) : NetEvent
}

class LanMessenger(
    private val scope: CoroutineScope,
    private val self: () -> SelfInfo,
    private val onEvent: (NetEvent) -> Unit,
    private val onState: (running: Boolean, error: String?) -> Unit,
) {
    @Volatile
    private var server: ServerSocket? = null
    private var job: Job? = null

    fun start() {
        if (job?.isActive == true) return
        job = scope.launch(Dispatchers.IO) {
            try {
                val s = ServerSocket()
                s.reuseAddress = true
                s.bind(InetSocketAddress(Wire.TCP_PORT))
                server = s
                onState(true, null)
                while (isActive) {
                    val client = try {
                        s.accept()
                    } catch (e: Exception) {
                        if (!isActive || s.isClosed) break else continue
                    }
                    launch(Dispatchers.IO) { handleClient(client) }
                }
            } catch (e: Exception) {
                if (isActive) onState(false, e.message ?: "Nie udało się otworzyć portu nasłuchu")
            } finally {
                server = null
            }
        }
    }

    fun stop() {
        runCatching { server?.close() }
        server = null
        job?.cancel()
        job = null
        onState(false, null)
    }

    private fun handleClient(socket: Socket) {
        runCatching {
            socket.use { sock ->
                sock.tcpNoDelay = true
                sock.soTimeout = 8000
                val reader = sock.getInputStream().bufferedReader(Charsets.UTF_8)
                val writer = sock.getOutputStream().bufferedWriter(Charsets.UTF_8)
                val line = reader.readLine() ?: return@use
                val o = runCatching { JSONObject(line) }.getOrNull() ?: return@use
                if (o.optString("app") != Wire.APP_TAG) return@use
                val me = self()
                val ip = sock.inetAddress?.hostAddress ?: ""
                when (o.optString("t")) {
                    "msg" -> {
                        val id = o.optString("id")
                        val from = o.optString("from")
                        val to = o.optString("to")
                        if (id.isEmpty() || from.isEmpty() || from == me.id) {
                            writeLine(writer, Wire.ok())
                            return@use
                        }
                        if (to.isNotEmpty() && to != me.id) {
                            writeLine(writer, Wire.ack(id))
                            return@use
                        }
                        onEvent(
                            NetEvent.Message(
                                id = id,
                                from = from,
                                name = o.optString("name", "Nieznany"),
                                avatar = o.optInt("avatar"),
                                avatarData = o.optString("avatarImg"),
                                text = o.optString("text"),
                                ts = o.optLong("ts", System.currentTimeMillis()),
                                tcpPort = o.optInt("tcp", Wire.TCP_PORT),
                                ip = ip,
                                kind = o.optString("kind", "text"),
                                data = o.optString("data").takeIf { it.isNotEmpty() },
                                mime = o.optString("mime"),
                                fileName = o.optString("fname"),
                                size = o.optLong("size"),
                                durationMs = o.optLong("dur"),
                            ),
                        )
                        writeLine(writer, Wire.ack(id))
                    }
                    "ping" -> writeLine(writer, Wire.pong(me))
                    "typing" -> {
                        val from = o.optString("from")
                        if (from.isNotEmpty() && from != me.id) {
                            onEvent(NetEvent.Typing(from, o.optBoolean("on")))
                        }
                        writeLine(writer, Wire.ok())
                    }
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
                        writeLine(writer, Wire.ok())
                    }
                    else -> writeLine(writer, Wire.ok())
                }
            }
        }
    }

    private fun writeLine(writer: BufferedWriter, text: String) {
        writer.write(text)
        writer.write("\n")
        writer.flush()
    }

    private fun readLine(reader: BufferedReader): String? = reader.readLine()

    private fun exchange(ip: String, port: Int, json: String, timeoutMs: Int = 2500, soTimeoutMs: Int = timeoutMs): JSONObject? {
        if (ip.isEmpty() || port <= 0) return null
        return runCatching {
            Socket().use { sock ->
                sock.tcpNoDelay = true
                sock.connect(InetSocketAddress(ip, port), timeoutMs)
                sock.soTimeout = soTimeoutMs
                writeLine(sock.getOutputStream().bufferedWriter(Charsets.UTF_8), json)
                val line = readLine(sock.getInputStream().bufferedReader(Charsets.UTF_8))
                if (line != null) JSONObject(line) else null
            }
        }.getOrNull()
    }

    fun sendMessage(ip: String, port: Int, json: String): Boolean =
        exchange(ip, port, json, 4000, 15000)?.optString("t") == "ack"

    fun sendRead(ip: String, port: Int, json: String): Boolean =
        exchange(ip, port, json)?.optString("t") == "ok"

    fun sendTyping(ip: String, port: Int, json: String): Boolean =
        exchange(ip, port, json)?.optString("t") == "ok"

    fun ping(ip: String, port: Int): PongInfo? {
        val o = exchange(ip, port, Wire.ping()) ?: return null
        return Wire.parsePong(o)
    }
}
