package com.blisko.app.net

import org.json.JSONArray
import org.json.JSONObject

data class SelfInfo(
    val id: String,
    val name: String,
    val status: String,
    val avatar: Int,
    val tcpPort: Int = Wire.TCP_PORT,
    val avatarData: String = "",
)

data class DiscoveredPeer(
    val id: String,
    val name: String,
    val status: String,
    val avatar: Int,
    val ip: String,
    val tcpPort: Int,
    val avatarData: String = "",
)

data class PongInfo(
    val id: String,
    val name: String,
    val status: String,
    val avatar: Int,
    val tcpPort: Int,
    val avatarData: String = "",
)

object Wire {
    const val APP_TAG = "blisko"
    const val DISCOVERY_PORT = 42100
    const val TCP_PORT = 42101
    const val SERVER_PORT = 42102

    fun serverAuth(
        mode: String,
        me: SelfInfo,
        serverPassword: String = "",
        identifier: String = "",
        accountPassword: String = "",
        method: String = "",
        name: String = "",
        token: String = "",
    ): String {
        val o = JSONObject()
            .put("app", APP_TAG)
            .put("t", "auth")
            .put("mode", mode)
            .put("id", me.id)
            .put("sp", serverPassword)
            .put("name", name.ifEmpty { me.name })
            .put("status", me.status)
            .put("avatar", me.avatar)
        if (token.isNotEmpty()) o.put("token", token)
        if (identifier.isNotEmpty()) o.put("identifier", identifier)
        if (accountPassword.isNotEmpty()) o.put("pass", accountPassword)
        if (method.isNotEmpty()) o.put("method", method)
        if (me.avatarData.isNotEmpty()) o.put("avatarImg", me.avatarData)
        return o.toString()
    }

    fun profileUpdate(me: SelfInfo): String =
        JSONObject()
            .put("app", APP_TAG)
            .put("t", "profile")
            .put("name", me.name)
            .put("status", me.status)
            .put("avatar", me.avatar)
            .put("avatarImg", me.avatarData)
            .toString()

    fun logoutToken(token: String): String =
        JSONObject().put("app", APP_TAG).put("t", "logout").put("token", token).toString()

    fun hello(me: SelfInfo, reply: Boolean = false): String {
        val o = JSONObject()
            .put("app", APP_TAG)
            .put("t", "hello")
            .put("id", me.id)
            .put("name", me.name)
            .put("status", me.status)
            .put("avatar", me.avatar)
            .put("tcp", me.tcpPort)
            .put("re", reply)
        if (me.avatarData.isNotEmpty()) o.put("avatarImg", me.avatarData)
        return o.toString()
    }

    fun probe(id: String): String =
        JSONObject().put("app", APP_TAG).put("t", "probe").put("id", id).toString()

    fun bye(id: String): String =
        JSONObject().put("app", APP_TAG).put("t", "bye").put("id", id).toString()

    fun msg(
        id: String,
        from: SelfInfo,
        to: String,
        text: String,
        ts: Long,
        kind: String = "text",
        data: String? = null,
        mime: String = "",
        fileName: String = "",
        size: Long = 0L,
        durationMs: Long = 0L,
    ): String {
        val o = JSONObject()
            .put("app", APP_TAG)
            .put("t", "msg")
            .put("id", id)
            .put("from", from.id)
            .put("name", from.name)
            .put("avatar", from.avatar)
            .put("to", to)
            .put("text", text)
            .put("ts", ts)
            .put("tcp", from.tcpPort)
        if (kind != "text") o.put("kind", kind)
        if (from.avatarData.isNotEmpty()) o.put("avatarImg", from.avatarData)
        if (data != null) o.put("data", data)
        if (mime.isNotEmpty()) o.put("mime", mime)
        if (fileName.isNotEmpty()) o.put("fname", fileName)
        if (size > 0) o.put("size", size)
        if (durationMs > 0) o.put("dur", durationMs)
        return o.toString()
    }

    fun ack(id: String): String =
        JSONObject().put("app", APP_TAG).put("t", "ack").put("id", id).toString()

    fun ok(): String =
        JSONObject().put("app", APP_TAG).put("t", "ok").toString()

    fun read(ids: List<String>): String =
        JSONObject()
            .put("app", APP_TAG)
            .put("t", "read")
            .put("ids", JSONArray().apply { ids.forEach { put(it) } })
            .toString()

    fun typing(from: String, on: Boolean, to: String = ""): String {
        val o = JSONObject().put("app", APP_TAG).put("t", "typing").put("from", from).put("on", on)
        if (to.isNotEmpty()) o.put("to", to)
        return o.toString()
    }

    fun ping(): String =
        JSONObject().put("app", APP_TAG).put("t", "ping").toString()

    fun pong(me: SelfInfo): String {
        val o = JSONObject()
            .put("app", APP_TAG)
            .put("t", "pong")
            .put("id", me.id)
            .put("name", me.name)
            .put("status", me.status)
            .put("avatar", me.avatar)
            .put("tcp", me.tcpPort)
        if (me.avatarData.isNotEmpty()) o.put("avatarImg", me.avatarData)
        return o.toString()
    }

    fun parsePong(o: JSONObject): PongInfo? {
        if (o.optString("t") != "pong") return null
        val id = o.optString("id")
        if (id.isEmpty()) return null
        return PongInfo(
            id = id,
            name = o.optString("name", "Nieznany"),
            status = o.optString("status"),
            avatar = o.optInt("avatar"),
            tcpPort = o.optInt("tcp", TCP_PORT),
            avatarData = o.optString("avatarImg"),
        )
    }
}
