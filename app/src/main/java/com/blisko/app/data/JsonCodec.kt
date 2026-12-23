package com.blisko.app.data

import org.json.JSONArray
import org.json.JSONObject

object JsonCodec {

    fun profileToJson(p: UserProfile): JSONObject = JSONObject()
        .put("id", p.id)
        .put("name", p.name)
        .put("method", p.method.name)
        .put("identifier", p.identifier)
        .put("status", p.status)
        .put("avatar", p.avatarColor)
        .put("createdAt", p.createdAt)
        .put("avatarData", p.avatarData)
        .put("token", p.token)

    fun profileFromJson(o: JSONObject): UserProfile = UserProfile(
        id = o.optString("id"),
        name = o.optString("name", "Ja"),
        method = runCatching { AuthMethod.valueOf(o.optString("method", "PHONE")) }.getOrDefault(AuthMethod.PHONE),
        identifier = o.optString("identifier"),
        status = o.optString("status"),
        avatarColor = o.optInt("avatar", 0),
        createdAt = o.optLong("createdAt", 0L),
        avatarData = o.optString("avatarData"),
        token = o.optString("token"),
    )

    fun settingsToJson(s: AppSettings): JSONObject = JSONObject()
        .put("design", s.design.name)
        .put("themeMode", s.themeMode.name)
        .put("palette", s.palette.name)
        .put("dynamicColor", s.dynamicColor)
        .put("amoledBlack", s.amoledBlack)
        .put("fontScale", s.fontScale.toDouble())
        .put("cornerScale", s.cornerScale.toDouble())
        .put("bubbleStyle", s.bubbleStyle.name)
        .put("chatWallpaper", s.chatWallpaper)
        .put("animations", s.animations)
        .put("compactChats", s.compactChats)
        .put("discoverable", s.discoverable)
        .put("autoDiscovery", s.autoDiscovery)
        .put("manualPeers", JSONArray().apply {
            s.manualPeers.forEach { put(JSONObject().put("ip", it.ip).put("port", it.port)) }
        })
        .put("sounds", s.sounds)
        .put("vibration", s.vibration)
        .put("sendOnEnter", s.sendOnEnter)
        .put("typingIndicator", s.typingIndicator)
        .put("readReceipts", s.readReceipts)
        .put("time24h", s.time24h)
        .put("showUnreadBadge", s.showUnreadBadge)
        .put("connMode", s.connMode.name)
        .put("serverAuto", s.serverAuto)
        .put("serverEndpointId", s.serverEndpointId)
        .put("serverHost", s.serverHost)
        .put("serverPort", s.serverPort)
        .put("serverPassword", s.serverPassword)

    fun settingsFromJson(o: JSONObject): AppSettings {
        val d = AppSettings()
        val manual = mutableListOf<ManualPeer>()
        o.optJSONArray("manualPeers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                val ip = m.optString("ip")
                val port = m.optInt("port", 42101)
                if (ip.isNotEmpty()) manual += ManualPeer(ip, port)
            }
        }
        return AppSettings(
            design = enumOr(o.optString("design"), d.design),
            themeMode = enumOr(o.optString("themeMode"), d.themeMode),
            palette = PaletteId.fromName(o.optString("palette")),
            dynamicColor = o.optBoolean("dynamicColor", d.dynamicColor),
            amoledBlack = o.optBoolean("amoledBlack", d.amoledBlack),
            fontScale = o.optDouble("fontScale", d.fontScale.toDouble()).toFloat().coerceIn(0.8f, 1.4f),
            cornerScale = o.optDouble("cornerScale", d.cornerScale.toDouble()).toFloat().coerceIn(0.5f, 1.5f),
            bubbleStyle = enumOr(o.optString("bubbleStyle"), d.bubbleStyle),
            chatWallpaper = o.optBoolean("chatWallpaper", d.chatWallpaper),
            animations = o.optBoolean("animations", d.animations),
            compactChats = o.optBoolean("compactChats", d.compactChats),
            discoverable = o.optBoolean("discoverable", d.discoverable),
            autoDiscovery = o.optBoolean("autoDiscovery", d.autoDiscovery),
            manualPeers = manual,
            sounds = o.optBoolean("sounds", d.sounds),
            vibration = o.optBoolean("vibration", d.vibration),
            sendOnEnter = o.optBoolean("sendOnEnter", d.sendOnEnter),
            typingIndicator = o.optBoolean("typingIndicator", d.typingIndicator),
            readReceipts = o.optBoolean("readReceipts", d.readReceipts),
            time24h = o.optBoolean("time24h", d.time24h),
            showUnreadBadge = o.optBoolean("showUnreadBadge", d.showUnreadBadge),
            connMode = ConnMode.SERVER,
            serverAuto = o.optBoolean("serverAuto", o.optString("serverHost", "").isBlank() || o.optString("serverHost", "") == d.serverHost),
            serverEndpointId = o.optString("serverEndpointId", ""),
            serverHost = o.optString("serverHost", "").ifBlank { d.serverHost },
            serverPort = o.optInt("serverPort", d.serverPort).coerceIn(1, 65535),
            serverPassword = o.optString("serverPassword", d.serverPassword),
        )
    }

    fun chatsToJson(chats: Map<String, Chat>): JSONObject = JSONObject().apply {
        chats.forEach { (peerId, chat) ->
            val msgs = JSONArray()
            chat.messages.forEach { m ->
                msgs.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("fromMe", m.fromMe)
                        .put("text", m.text)
                        .put("ts", m.timestamp)
                        .put("status", m.status.name)
                        .put("kind", m.kind.name)
                        .put("mediaFile", m.mediaFile)
                        .put("fileName", m.fileName)
                        .put("mime", m.mime)
                        .put("size", m.size)
                        .put("dur", m.durationMs),
                )
            }
            put(
                peerId,
                JSONObject()
                    .put("name", chat.peerName)
                    .put("status", chat.peerStatus)
                    .put("avatar", chat.peerAvatar)
                    .put("avatarData", chat.peerAvatarData)
                    .put("ip", chat.peerIp)
                    .put("port", chat.peerPort)
                    .put("messages", msgs),
            )
        }
    }

    fun chatsFromJson(o: JSONObject): Map<String, Chat> {
        val result = LinkedHashMap<String, Chat>()
        val keys = o.keys()
        while (keys.hasNext()) {
            val peerId = keys.next()
            val c = o.optJSONObject(peerId) ?: continue
            val msgs = mutableListOf<ChatMessage>()
            c.optJSONArray("messages")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val m = arr.optJSONObject(i) ?: continue
                    msgs += ChatMessage(
                        id = m.optString("id"),
                        fromMe = m.optBoolean("fromMe"),
                        text = m.optString("text"),
                        timestamp = m.optLong("ts"),
                        status = enumOr(m.optString("status"), MessageStatus.SENT),
                        kind = enumOr(m.optString("kind"), MessageKind.TEXT),
                        mediaFile = m.optString("mediaFile"),
                        fileName = m.optString("fileName"),
                        mime = m.optString("mime"),
                        size = m.optLong("size"),
                        durationMs = m.optLong("dur"),
                    )
                }
            }
            result[peerId] = Chat(
                peerId = peerId,
                peerName = c.optString("name", "Nieznany"),
                peerStatus = c.optString("status"),
                peerAvatar = c.optInt("avatar", defaultAvatarColor(peerId)),
                peerIp = c.optString("ip"),
                peerPort = c.optInt("port", 42101),
                messages = msgs,
                peerAvatarData = c.optString("avatarData"),
            )
        }
        return result
    }

    private inline fun <reified E : Enum<E>> enumOr(name: String?, fallback: E): E =
        runCatching { enumValueOf<E>(name ?: "") }.getOrDefault(fallback)
}
