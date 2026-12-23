package com.blisko.app.net

import com.blisko.app.data.DEFAULT_SERVER_HOST
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

data class ServerEndpoint(
    val id: String,
    val name: String,
    val region: String = "",
    val host: String,
    val port: Int,
    val hub: Boolean = false,
)

// Katalog serwerów (hub + węzły brzegowe). Lista jest wpisana w aplikację,
// a przy każdej próbie połączenia odświeżana z repozytorium (servers.json).
object Endpoints {
    const val DIRECTORY_URL = "https://raw.githubusercontent.com/kacper-004/Shit-masages/main/servers.json"

    val builtIn: List<ServerEndpoint> = listOf(
        ServerEndpoint(id = "hub", name = "Serwer główny", region = "Hub", host = DEFAULT_SERVER_HOST, port = Wire.SERVER_PORT, hub = true),
    )

    fun readCache(dir: File): List<ServerEndpoint>? = runCatching {
        val f = File(dir, "servers-cache.json")
        if (f.exists()) parse(f.readText())?.takeIf { it.isNotEmpty() } else null
    }.getOrNull()

    suspend fun loadDirectory(dir: File): List<ServerEndpoint> = withContext(Dispatchers.IO) {
        val remote = fetch()
        if (!remote.isNullOrEmpty()) {
            runCatching { File(dir, "servers-cache.json").writeText(serialize(remote)) }
            remote
        } else {
            readCache(dir) ?: builtIn
        }
    }

    // Szybki test: mierzy czas do pierwszego "pong" z serwera (lub węzła).
    suspend fun probe(ep: ServerEndpoint, timeoutMs: Int = 2500): Long? = withContext(Dispatchers.IO) {
        val started = System.nanoTime()
        runCatching {
            Socket().use { sock ->
                sock.tcpNoDelay = true
                sock.connect(InetSocketAddress(ep.host, ep.port), timeoutMs)
                sock.soTimeout = timeoutMs
                val writer = sock.getOutputStream().bufferedWriter(Charsets.UTF_8)
                val reader: BufferedReader = sock.getInputStream().bufferedReader(Charsets.UTF_8)
                writer.write(Wire.ping())
                writer.write("\n")
                writer.flush()
                val line = reader.readLine() ?: return@use null
                val o = runCatching { JSONObject(line) }.getOrNull() ?: return@use null
                if (o.optString("t") == "pong" || o.optString("t") == "info") {
                    (System.nanoTime() - started) / 1_000_000
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun fetch(): List<ServerEndpoint>? = runCatching {
        val conn = URL(DIRECTORY_URL).openConnection() as HttpURLConnection
        conn.connectTimeout = 3500
        conn.readTimeout = 3500
        conn.requestMethod = "GET"
        try {
            if (conn.responseCode in 200..299) {
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                parse(text)
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun parse(text: String): List<ServerEndpoint>? = runCatching {
        val root = JSONObject(text)
        val arr = root.optJSONArray("endpoints") ?: return@runCatching null
        val out = mutableListOf<ServerEndpoint>()
        for (i in 0 until arr.length()) {
            val e = arr.optJSONObject(i) ?: continue
            val host = e.optString("host").trim()
            val port = e.optInt("port", Wire.SERVER_PORT)
            if (host.isEmpty() || host.any { it.isWhitespace() } || port !in 1..65535) continue
            out += ServerEndpoint(
                id = e.optString("id").ifBlank { "$host:$port" },
                name = e.optString("name").ifBlank { host },
                region = e.optString("region"),
                host = host,
                port = port,
                hub = e.optBoolean("hub"),
            )
        }
        out
    }.getOrNull()

    private fun serialize(list: List<ServerEndpoint>): String {
        val arr = JSONArray()
        list.forEach { ep ->
            arr.put(
                JSONObject()
                    .put("id", ep.id)
                    .put("name", ep.name)
                    .put("region", ep.region)
                    .put("host", ep.host)
                    .put("port", ep.port)
                    .put("hub", ep.hub),
            )
        }
        return JSONObject().put("endpoints", arr).toString()
    }
}
