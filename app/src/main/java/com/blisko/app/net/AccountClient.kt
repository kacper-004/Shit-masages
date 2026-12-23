package com.blisko.app.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.net.InetSocketAddress
import java.net.Socket

data class AuthOutcome(
    val error: String? = null,
    val id: String = "",
    val name: String = "",
    val method: String = "",
    val identifier: String = "",
    val status: String = "",
    val avatar: Int = 0,
    val avatarData: String = "",
    val token: String = "",
)

// Jednorazowe logowanie/rejestracja konta na serwerze (osobne połączenie od relay).
suspend fun serverAccountAuth(
    host: String,
    port: Int,
    mode: String,
    identifier: String = "",
    password: String = "",
    name: String = "",
    method: String = "",
    status: String = "",
    avatar: Int = 0,
    avatarData: String = "",
    serverPassword: String = "",
): AuthOutcome = withContext(Dispatchers.IO) {
    val h = host.trim()
    if (h.isEmpty()) return@withContext AuthOutcome(error = "Nie ustawiono adresu serwera")
    runCatching {
        Socket().use { sock ->
            sock.tcpNoDelay = true
            sock.connect(InetSocketAddress(h, port), 6000)
            sock.soTimeout = 8000
            val writer = sock.getOutputStream().bufferedWriter(Charsets.UTF_8)
            val reader: BufferedReader = sock.getInputStream().bufferedReader(Charsets.UTF_8)
            val me = SelfInfo("", name, status, avatar, 0, avatarData)
            writeLine(
                writer,
                Wire.serverAuth(
                    mode = mode,
                    me = me,
                    serverPassword = serverPassword,
                    identifier = identifier,
                    accountPassword = password,
                    method = method,
                    name = name,
                    token = if (mode == "token") password else "",
                ),
            )
            var outcome: AuthOutcome? = null
            while (outcome == null) {
                val line = reader.readLine() ?: return@use AuthOutcome(error = "Serwer zamknął połączenie")
                val o = runCatching { JSONObject(line) }.getOrNull() ?: continue
                when (o.optString("t")) {
                    "auth" -> {
                        outcome = if (!o.optBoolean("ok")) {
                            AuthOutcome(error = o.optString("error", "Nie udało się zalogować"))
                        } else {
                            AuthOutcome(
                                id = o.optString("id"),
                                name = o.optString("name"),
                                method = o.optString("method", "PHONE"),
                                identifier = o.optString("identifier", identifier),
                                status = o.optString("status"),
                                avatar = o.optInt("avatar"),
                                avatarData = o.optString("avatarImg"),
                                token = o.optString("token"),
                            )
                        }
                    }
                    "error" -> outcome = AuthOutcome(error = o.optString("error", "Błąd serwera"))
                }
            }
            outcome ?: AuthOutcome(error = "Brak odpowiedzi serwera")
        }
    }.getOrElse {
        AuthOutcome(error = "Nie można połączyć z serwerem $h:$port")
    }
}

fun serverLogoutFire(host: String, port: Int, token: String) {
    if (token.isEmpty()) return
    runCatching {
        Socket().use { sock ->
            sock.connect(InetSocketAddress(host.trim(), port), 3000)
            sock.soTimeout = 2000
            writeLine(
                sock.getOutputStream().bufferedWriter(Charsets.UTF_8),
                Wire.logoutToken(token),
            )
        }
    }
}

private fun writeLine(writer: BufferedWriter, text: String) {
    writer.write(text)
    writer.write("\n")
    writer.flush()
}
