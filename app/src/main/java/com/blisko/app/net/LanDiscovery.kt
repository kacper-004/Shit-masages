package com.blisko.app.net

import android.content.Context
import android.net.wifi.WifiManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicBoolean

class LanDiscovery(
    private val context: Context,
    private val scope: CoroutineScope,
    private val self: () -> SelfInfo,
    private val onPeer: (DiscoveredPeer) -> Unit,
    private val onBye: (String) -> Unit,
    private val onState: (running: Boolean, error: String?) -> Unit,
) {
    private val running = AtomicBoolean(false)

    @Volatile
    private var socket: DatagramSocket? = null

    @Volatile
    private var multicastLock: WifiManager.MulticastLock? = null

    private var job: Job? = null

    fun start() {
        if (!running.compareAndSet(false, true)) return
        job = scope.launch(Dispatchers.IO) {
            try {
                acquireLock()
                val s = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(InetSocketAddress(Wire.DISCOVERY_PORT))
                }
                socket = s
                onState(true, null)
                sendBroadcast(s, Wire.probe(self().id))
                sendBroadcast(s, Wire.hello(self()))
                launch { senderLoop(s) }
                val buf = ByteArray(8192)
                while (isActive && running.get()) {
                    val packet = DatagramPacket(buf, buf.size)
                    try {
                        s.receive(packet)
                    } catch (e: Exception) {
                        if (!isActive || !running.get() || s.isClosed) break
                        continue
                    }
                    val addr = packet.address ?: continue
                    val text = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
                    handle(s, text, addr, packet.port)
                }
            } catch (e: Exception) {
                if (running.getAndSet(false)) {
                    onState(false, e.message ?: "Nie udało się nasłuchiwać w sieci lokalnej")
                }
            } finally {
                runCatching { socket?.close() }
                socket = null
                releaseLock()
            }
        }
    }

    fun stop() {
        if (!running.getAndSet(false)) return
        val s = socket
        if (s != null) sendBroadcast(s, Wire.bye(self().id))
        runCatching { s?.close() }
        socket = null
        job?.cancel()
        job = null
        releaseLock()
        onState(false, null)
    }

    fun probe() {
        val s = socket ?: return
        if (!s.isClosed) {
            sendBroadcast(s, Wire.probe(self().id))
            sendBroadcast(s, Wire.hello(self()))
        }
    }

    private suspend fun senderLoop(s: DatagramSocket) {
        while (currentCoroutineContext().isActive && running.get()) {
            sendBroadcast(s, Wire.hello(self()))
            delay(2500)
        }
    }

    private fun sendBroadcast(s: DatagramSocket, text: String) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        for (target in NetInfo.broadcastTargets()) {
            runCatching { s.send(DatagramPacket(bytes, bytes.size, target, Wire.DISCOVERY_PORT)) }
        }
    }

    private fun handle(s: DatagramSocket, text: String, addr: InetAddress, port: Int) {
        val o = runCatching { JSONObject(text) }.getOrNull() ?: return
        if (o.optString("app") != Wire.APP_TAG) return
        val me = self()
        when (o.optString("t")) {
            "hello" -> {
                val id = o.optString("id")
                if (id.isEmpty() || id == me.id) return
                val peer = DiscoveredPeer(
                    id = id,
                    name = o.optString("name", "Nieznany"),
                    status = o.optString("status"),
                    avatar = o.optInt("avatar"),
                    ip = addr.hostAddress ?: return,
                    tcpPort = o.optInt("tcp", Wire.TCP_PORT),
                )
                onPeer(peer)
                if (!o.optBoolean("re")) {
                    // Unicast reply so the other device learns about us without waiting for its next broadcast
                    runCatching {
                        val bytes = Wire.hello(me, reply = true).toByteArray(Charsets.UTF_8)
                        s.send(DatagramPacket(bytes, bytes.size, addr, port))
                    }
                }
            }
            "probe" -> {
                if (o.optString("id") == me.id) return
                runCatching {
                    val bytes = Wire.hello(me, reply = true).toByteArray(Charsets.UTF_8)
                    s.send(DatagramPacket(bytes, bytes.size, addr, port))
                }
            }
            "bye" -> {
                val id = o.optString("id")
                if (id.isNotEmpty() && id != me.id) onBye(id)
            }
        }
    }

    private fun acquireLock() {
        runCatching {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            multicastLock = wifi?.createMulticastLock("blisko-discovery")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }
    }

    private fun releaseLock() {
        runCatching { multicastLock?.release() }
        multicastLock = null
    }
}
