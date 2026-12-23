package com.blisko.app

import android.app.Application
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.widget.Toast
import com.blisko.app.data.AppSettings
import com.blisko.app.data.AuthMethod
import com.blisko.app.data.Chat
import com.blisko.app.data.ChatMessage
import com.blisko.app.data.ConnMode
import com.blisko.app.data.JsonCodec
import com.blisko.app.data.ManualPeer
import com.blisko.app.data.MessageKind
import com.blisko.app.data.MessageStatus
import com.blisko.app.data.NetState
import com.blisko.app.data.Peer
import com.blisko.app.data.UserProfile
import com.blisko.app.net.DiscoveredPeer
import com.blisko.app.net.Endpoints
import com.blisko.app.net.LanDiscovery
import com.blisko.app.net.LanMessenger
import com.blisko.app.net.NetEvent
import com.blisko.app.net.NetInfo
import com.blisko.app.net.PongInfo
import com.blisko.app.net.SelfInfo
import com.blisko.app.net.ServerEndpoint
import com.blisko.app.net.ServerLink
import com.blisko.app.net.ServerPeer
import com.blisko.app.net.Wire
import com.blisko.app.net.serverAccountAuth
import com.blisko.app.net.serverLogoutFire
import com.blisko.app.util.Feedback
import com.blisko.app.util.compressAvatar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors

class AppController(private val app: Application) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val persistScope = CoroutineScope(
        SupervisorJob() + Executors.newSingleThreadExecutor { r ->
            Thread(r, "blisko-store").apply { isDaemon = true }
        }.asCoroutineDispatcher(),
    )

    private val profileFile = File(app.filesDir, "profile.json")
    private val settingsFile = File(app.filesDir, "settings.json")
    private val chatsFile = File(app.filesDir, "chats.json")
    val attachmentsDir: File = File(app.filesDir, "attachments").apply { mkdirs() }

    private val _profile = MutableStateFlow(loadProfile())
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _chats = MutableStateFlow(loadChats())
    val chats: StateFlow<Map<String, Chat>> = _chats.asStateFlow()

    private val _peers = MutableStateFlow<Map<String, Peer>>(emptyMap())
    val peers: StateFlow<Map<String, Peer>> = _peers.asStateFlow()

    private val _typing = MutableStateFlow<Set<String>>(emptySet())
    val typing: StateFlow<Set<String>> = _typing.asStateFlow()

    private val _net = MutableStateFlow(NetState())
    val net: StateFlow<NetState> = _net.asStateFlow()

    private val _manualProbing = MutableStateFlow(false)
    val manualProbing: StateFlow<Boolean> = _manualProbing.asStateFlow()

    private val _endpoints = MutableStateFlow(Endpoints.readCache(app.filesDir) ?: Endpoints.builtIn)
    val endpoints: StateFlow<List<ServerEndpoint>> = _endpoints.asStateFlow()

    private val _endpointPings = MutableStateFlow<Map<String, Long?>>(emptyMap())
    val endpointPings: StateFlow<Map<String, Long?>> = _endpointPings.asStateFlow()

    private val _endpointProbing = MutableStateFlow(false)
    val endpointProbing: StateFlow<Boolean> = _endpointProbing.asStateFlow()

    private var probeJob: Job? = null
    private var lastProbeAt = 0L

    private var discovery: LanDiscovery? = null
    private var messenger: LanMessenger? = null
    private var serverLink: ServerLink? = null
    private var tickerJob: Job? = null
    private var started = false

    private val typingSince = mutableMapOf<String, Long>()
    private val typingSent = mutableMapOf<String, Pair<Boolean, Long>>()

    init {
        if (_profile.value != null) start()
    }

    // ---------- account ----------

    suspend fun prepareAvatar(uri: Uri): String? = withContext(Dispatchers.IO) {
        compressAvatar(app, uri)
    }

    suspend fun registerAccount(
        name: String,
        method: AuthMethod,
        identifier: String,
        password: String,
        status: String,
        avatarColor: Int,
        avatarData: String,
    ): String? = withContext(Dispatchers.IO) {
        val s = _settings.value
        val (host, port) = resolveAuthServer()
        val out = serverAccountAuth(
            host = host,
            port = port,
            mode = "register",
            identifier = identifier.trim(),
            password = password,
            name = name.trim(),
            method = method.name,
            status = status.trim(),
            avatar = avatarColor.coerceIn(0, 7),
            avatarData = avatarData,
            serverPassword = s.serverPassword,
        )
        if (out.error != null) return@withContext out.error
        if (out.id.isEmpty() || out.token.isEmpty()) return@withContext "Nieprawidłowa odpowiedź serwera"
        val profile = UserProfile(
            id = out.id,
            name = out.name.ifEmpty { name.trim() },
            method = runCatching { AuthMethod.valueOf(out.method) }.getOrDefault(method),
            identifier = out.identifier.ifEmpty { identifier.trim() },
            status = out.status,
            avatarColor = out.avatar.coerceIn(0, 7),
            createdAt = System.currentTimeMillis(),
            avatarData = out.avatarData.ifEmpty { avatarData },
            token = out.token,
        )
        _profile.value = profile
        persistProfile()
        start()
        null
    }

    suspend fun loginAccount(identifier: String, password: String): String? = withContext(Dispatchers.IO) {
        val (host, port) = resolveAuthServer()
        val out = serverAccountAuth(
            host = host,
            port = port,
            mode = "login",
            identifier = identifier.trim(),
            password = password,
            serverPassword = _settings.value.serverPassword,
        )
        if (out.error != null) return@withContext out.error
        if (out.id.isEmpty() || out.token.isEmpty()) return@withContext "Nieprawidłowa odpowiedź serwera"
        val profile = UserProfile(
            id = out.id,
            name = out.name.ifEmpty { "Ja" },
            method = runCatching { AuthMethod.valueOf(out.method) }.getOrDefault(AuthMethod.PHONE),
            identifier = out.identifier.ifEmpty { identifier.trim() },
            status = out.status,
            avatarColor = out.avatar.coerceIn(0, 7),
            createdAt = System.currentTimeMillis(),
            avatarData = out.avatarData,
            token = out.token,
        )
        _profile.value = profile
        persistProfile()
        start()
        null
    }

    fun updateProfile(name: String, status: String, avatarColor: Int, avatarData: String) {
        val p = _profile.value ?: return
        val updated = p.copy(
            name = name.trim().ifEmpty { p.name },
            status = status.trim(),
            avatarColor = avatarColor.coerceIn(0, 7),
            avatarData = avatarData,
        )
        if (updated == p) return
        _profile.value = updated
        persistProfile()
        if (started) serverLink?.sendProfile(Wire.profileUpdate(selfInfo()))
    }

    fun logout() {
        val p = _profile.value
        val s = _settings.value
        stop()
        if (p != null && p.token.isNotEmpty()) {
            scope.launch { serverLogoutFire(s.serverHost, s.serverPort, p.token) }
        }
        _profile.value = null
        _chats.value = emptyMap()
        _peers.value = emptyMap()
        _typing.value = emptySet()
        typingSince.clear()
        typingSent.clear()
        persistScope.launch {
            runCatching { profileFile.delete() }
            runCatching { chatsFile.delete() }
        }
    }

    // ---------- settings ----------

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val old = _settings.value
        val new = transform(old)
        if (new == old) return
        _settings.value = new
        persistScope.launch {
            runCatching { settingsFile.writeText(JsonCodec.settingsToJson(new).toString()) }
        }
        if (!started) return
        if (transportChanged(old, new)) {
            applyTransport()
        }
        if (!old.serverAuto && new.serverAuto) refreshEndpoints()
    }

    fun resetSettings() {
        val new = AppSettings()
        _settings.value = new
        persistScope.launch {
            runCatching { settingsFile.writeText(JsonCodec.settingsToJson(new).toString()) }
        }
        if (started) {
            applyTransport()
            refreshEndpoints()
        }
    }

    private fun transportChanged(a: AppSettings, b: AppSettings): Boolean =
        a.connMode != b.connMode ||
            a.serverAuto != b.serverAuto ||
            a.serverHost != b.serverHost ||
            a.serverPort != b.serverPort ||
            a.serverPassword != b.serverPassword

    // ---------- katalog serwerów (hub + węzły) ----------

    fun refreshEndpoints() {
        if (probeJob?.isActive == true) return
        probeJob = scope.launch {
            _endpointProbing.value = true
            try {
                val dir = Endpoints.loadDirectory(app.filesDir)
                _endpoints.value = dir
                val best = probeAll(dir)
                val s = _settings.value
                if (s.serverAuto && best != null &&
                    (s.serverHost != best.host || s.serverPort != best.port || s.serverEndpointId != best.id)
                ) {
                    updateSettings { it.copy(serverHost = best.host, serverPort = best.port, serverEndpointId = best.id) }
                }
            } finally {
                _endpointProbing.value = false
            }
        }
    }

    private suspend fun probeAll(list: List<ServerEndpoint> = _endpoints.value): ServerEndpoint? = coroutineScope {
        val eps = list.ifEmpty { Endpoints.builtIn }
        if (_endpoints.value.isEmpty()) _endpoints.value = eps
        val results = eps.map { ep -> async { ep to Endpoints.probe(ep) } }.awaitAll()
        _endpointPings.value = results.associate { it.first.id to it.second }
        lastProbeAt = System.currentTimeMillis()
        results.filter { it.second != null }.minByOrNull { it.second ?: Long.MAX_VALUE }?.first
    }

    private suspend fun resolveAuthServer(): Pair<String, Int> {
        val s = _settings.value
        if (!s.serverAuto) return s.serverHost to s.serverPort
        val best = probeAll()
        if (best != null) {
            val cur = _settings.value
            if (cur.serverAuto && (cur.serverHost != best.host || cur.serverPort != best.port || cur.serverEndpointId != best.id)) {
                updateSettings { it.copy(serverHost = best.host, serverPort = best.port, serverEndpointId = best.id) }
            }
            return best.host to best.port
        }
        return _settings.value.serverHost to _settings.value.serverPort
    }

    // ---------- networking lifecycle ----------

    private fun selfInfo(): SelfInfo {
        val p = _profile.value
        return if (p == null) SelfInfo("", "", "", 0)
        else SelfInfo(p.id, p.name, p.status, p.avatarColor, Wire.TCP_PORT, p.avatarData)
    }

    private fun start() {
        if (started || _profile.value == null) return
        started = true
        refreshLocalIps()
        applyTransport()
        refreshEndpoints()
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive && started) {
                delay(2000)
                expirePeers()
                expireTyping()
                refreshLocalIps()
                serverLink?.sendPing()
            }
        }
    }

    private fun applyTransport() {
        discovery?.stop()
        discovery = null
        messenger?.stop()
        messenger = null
        _net.update {
            it.copy(
                discoveryRunning = false,
                discoveryError = null,
                serverRunning = false,
                serverError = null,
            )
        }
        _peers.value = emptyMap()
        _typing.value = emptySet()
        typingSince.clear()
        restartServerLink()
    }

    private fun restartServerLink() {
        serverLink?.stop()
        val link = ServerLink(
            scope = scope,
            self = ::selfInfo,
            host = { _settings.value.serverHost },
            port = { _settings.value.serverPort },
            serverPassword = { _settings.value.serverPassword },
            token = { _profile.value?.token.orEmpty() },
            onEvent = ::onNetEvent,
            onPeers = ::onServerPeers,
            onPeer = ::onServerPeer,
            onBye = ::onServerBye,
            onState = ::onLinkState,
        )
        serverLink = link
        link.start()
    }

    private fun stop() {
        started = false
        tickerJob?.cancel()
        tickerJob = null
        probeJob?.cancel()
        probeJob = null
        _endpointProbing.value = false
        discovery?.stop()
        discovery = null
        messenger?.stop()
        messenger = null
        serverLink?.stop()
        serverLink = null
        _net.value = NetState()
        _typing.value = emptySet()
        typingSince.clear()
    }

    fun refreshNetwork() {
        restartServerLink()
        refreshLocalIps()
        refreshEndpoints()
    }

    fun toggleDiscoverable(on: Boolean) {
        updateSettings { it.copy(discoverable = on) }
    }

    private fun refreshLocalIps() {
        val ips = NetInfo.localIpv4Addresses()
        if (_net.value.localIps != ips) _net.update { it.copy(localIps = ips) }
    }

    private fun onDiscoveryState(running: Boolean, error: String?) {
        _net.update { it.copy(discoveryRunning = running, discoveryError = error) }
    }

    private fun onServerState(running: Boolean, error: String?) {
        _net.update { it.copy(serverRunning = running, serverError = error) }
    }

    // ---------- discovery callbacks ----------

    private fun onPeer(d: DiscoveredPeer) {
        val now = System.currentTimeMillis()
        _peers.update { map ->
            val existing = map[d.id]
            val peer = if (existing != null) {
                existing.copy(
                    name = d.name,
                    status = d.status,
                    avatarColor = d.avatar,
                    ip = d.ip,
                    port = d.tcpPort,
                    lastSeen = now,
                    online = true,
                )
            } else {
                Peer(d.id, d.name, d.status, d.avatar, d.ip, d.tcpPort, now, online = true)
            }
            map + (d.id to peer)
        }
        updateChatMeta(d.id, d.name, d.status, d.avatar, d.avatarData, d.ip, d.tcpPort)
    }

    private fun onBye(id: String) {
        _peers.update { map ->
            val existing = map[id] ?: return@update map
            map + (id to existing.copy(online = false))
        }
        clearTyping(id)
    }

    // ---------- server relay callbacks ----------

    private fun onLinkState(connected: Boolean, error: String?) {
        val s = _settings.value
        val ep = _endpoints.value.firstOrNull { it.host == s.serverHost && it.port == s.serverPort }
        val ping = ep?.let { _endpointPings.value[it.id] } ?: -1L
        _net.update {
            it.copy(
                linkConnected = connected,
                linkError = error,
                activeEndpointName = ep?.name ?: "",
                activeLatencyMs = ping,
            )
        }
        if (!connected) {
            _peers.update { map ->
                map.mapValues { (_, p) -> if (p.online) p.copy(online = false) else p }
            }
            _typing.value = emptySet()
            typingSince.clear()
            if (s.serverAuto) {
                val now = System.currentTimeMillis()
                if (now - lastProbeAt > 12000) {
                    lastProbeAt = now
                    scope.launch {
                        delay(1500)
                        if (started && _settings.value.serverAuto && !_net.value.linkConnected) refreshEndpoints()
                    }
                }
            }
        }
    }

    private fun onServerPeers(list: List<ServerPeer>) {
        val now = System.currentTimeMillis()
        val host = _settings.value.serverHost
        val out = LinkedHashMap<String, Peer>()
        for (sp in list) {
            if (sp.id.isEmpty()) continue
            out[sp.id] = Peer(sp.id, sp.name, sp.status, sp.avatar, host, 0, now, online = true, avatarData = sp.avatarData)
        }
        for ((id, p) in _peers.value) {
            if (!out.containsKey(id)) out[id] = p.copy(online = false)
        }
        _peers.value = out
        list.forEach { updateChatMeta(it.id, it.name, it.status, it.avatar, it.avatarData, host, 0) }
    }

    private fun onServerPeer(sp: ServerPeer) {
        if (sp.id.isEmpty()) return
        val me = _profile.value
        if (me != null && sp.id == me.id) return
        val now = System.currentTimeMillis()
        val host = _settings.value.serverHost
        _peers.update { map ->
            val existing = map[sp.id]
            val peer = existing?.copy(
                name = sp.name,
                status = sp.status,
                avatarColor = sp.avatar,
                avatarData = sp.avatarData,
                lastSeen = now,
                online = true,
            ) ?: Peer(sp.id, sp.name, sp.status, sp.avatar, host, 0, now, online = true, avatarData = sp.avatarData)
            map + (sp.id to peer)
        }
        updateChatMeta(sp.id, sp.name, sp.status, sp.avatar, sp.avatarData, host, 0)
    }

    private fun onServerBye(id: String) {
        _peers.update { map ->
            val existing = map[id] ?: return@update map
            map + (id to existing.copy(online = false))
        }
        clearTyping(id)
    }

    private fun expirePeers() {
        return
    }

    // ---------- manual peers ----------

    suspend fun probeManual(ip: String, port: Int): PongInfo? = withContext(Dispatchers.IO) {
        messenger?.ping(ip.trim(), port)
    }

    fun addManualPeer(ip: String, port: Int, info: PongInfo): Peer? {
        val me = _profile.value ?: return null
        if (info.id == me.id) return null
        if (_settings.value.manualPeers.none { it.ip == ip && it.port == port }) {
            updateSettings { it.copy(manualPeers = it.manualPeers + ManualPeer(ip, port)) }
        }
        val now = System.currentTimeMillis()
        val existing = _peers.value[info.id]
        val peer = existing?.copy(
            name = info.name,
            status = info.status,
            avatarColor = info.avatar,
            avatarData = info.avatarData,
            ip = ip,
            port = info.tcpPort,
            lastSeen = now,
            online = true,
        ) ?: Peer(info.id, info.name, info.status, info.avatar, ip, info.tcpPort, now, online = true, manual = true, avatarData = info.avatarData)
        _peers.update { map -> map + (info.id to peer) }
        updateChatMeta(info.id, info.name, info.status, info.avatar, info.avatarData, ip, info.tcpPort)
        return peer
    }

    fun removeManualPeer(peer: ManualPeer) {
        updateSettings { it.copy(manualPeers = it.manualPeers.filterNot { p -> p.ip == peer.ip && p.port == peer.port }) }
        refreshNetwork()
    }

    private fun pingManual(addr: ManualPeer) {
        scope.launch {
            val info = messenger?.ping(addr.ip, addr.port) ?: return@launch
            val me = _profile.value ?: return@launch
            if (info.id == me.id) return@launch
            val now = System.currentTimeMillis()
            _peers.update { map ->
                val existing = map[info.id]
                val peer = existing?.copy(
                    name = info.name,
                    status = info.status,
                    avatarColor = info.avatar,
                    avatarData = info.avatarData,
                    ip = addr.ip,
                    port = info.tcpPort,
                    lastSeen = now,
                    online = true,
                ) ?: Peer(info.id, info.name, info.status, info.avatar, addr.ip, info.tcpPort, now, online = true, manual = true, avatarData = info.avatarData)
                map + (info.id to peer)
            }
            updateChatMeta(info.id, info.name, info.status, info.avatar, info.avatarData, addr.ip, info.tcpPort)
        }
    }

    // ---------- chats ----------

    fun ensureChat(peer: Peer) {
        val existing = _chats.value[peer.id]
        if (existing == null) {
            _chats.value = _chats.value + (
                peer.id to Chat(
                    peerId = peer.id,
                    peerName = peer.name,
                    peerStatus = peer.status,
                    peerAvatar = peer.avatarColor,
                    peerIp = peer.ip,
                    peerPort = peer.port,
                    messages = emptyList(),
                    peerAvatarData = peer.avatarData,
                )
                )
            persistChats()
        } else {
            val fresh = existing.copy(
                peerName = peer.name.ifEmpty { existing.peerName },
                peerStatus = peer.status,
                peerAvatar = peer.avatarColor,
                peerIp = peer.ip.ifEmpty { existing.peerIp },
                peerPort = peer.port,
                peerAvatarData = peer.avatarData.ifEmpty { existing.peerAvatarData },
            )
            if (fresh != existing) {
                _chats.value = _chats.value + (peer.id to fresh)
                persistChats()
            }
        }
    }

    fun deleteChat(peerId: String) {
        val chat = _chats.value[peerId] ?: return
        chat.messages.forEach { m ->
            if (m.mediaFile.isNotEmpty()) runCatching { File(attachmentsDir, m.mediaFile).delete() }
        }
        _chats.value = _chats.value - peerId
        typingSent.remove(peerId)
        clearTyping(peerId)
        persistChats()
    }

    private fun updateChatMeta(id: String, name: String, status: String, avatar: Int, avatarData: String, ip: String, port: Int) {
        val c = _chats.value[id] ?: return
        val nc = c.copy(
            peerName = name.ifEmpty { c.peerName },
            peerStatus = status,
            peerAvatar = avatar,
            peerIp = ip.ifEmpty { c.peerIp },
            peerPort = if (port > 0) port else c.peerPort,
            peerAvatarData = avatarData.ifEmpty { c.peerAvatarData },
        )
        if (nc != c) {
            _chats.value = _chats.value + (id to nc)
            persistChats()
        }
    }

    fun sendMessage(peerId: String, text: String) {
        val me = selfInfo()
        if (me.id.isEmpty()) return
        val body = text.trim()
        if (body.isEmpty()) return
        val chat = _chats.value[peerId] ?: return
        val msg = ChatMessage(
            id = UUID.randomUUID().toString(),
            fromMe = true,
            text = body,
            timestamp = System.currentTimeMillis(),
            status = MessageStatus.SENDING,
        )
        appendOutgoing(peerId, msg)
        notifyTyping(peerId, false)
        val payload = Wire.msg(msg.id, me, peerId, body, msg.timestamp)
        deliverPayload(peerId, chat.peerIp, chat.peerPort, msg, payload)
    }

    fun sendImage(peerId: String, uri: Uri) {
        val me = selfInfo()
        if (me.id.isEmpty() || _chats.value[peerId] == null) return
        scope.launch {
            val resolver = app.contentResolver
            val mime = resolver.getType(uri) ?: "image/jpeg"
            val bytes = runCatching { resolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            if (bytes == null || bytes.isEmpty()) {
                showToast("Nie udało się odczytać zdjęcia")
                return@launch
            }
            if (bytes.size > MAX_ATTACHMENT_BYTES) {
                showToast("Zdjęcie jest za duże (maks. 12 MB)")
                return@launch
            }
            val id = UUID.randomUUID().toString()
            val saved = runCatching { File(attachmentsDir, id).apply { writeBytes(bytes) } }.getOrNull()
            if (saved == null) {
                showToast("Nie udało się zapisać zdjęcia")
                return@launch
            }
            val ext = when {
                mime.contains("png") -> ".png"
                mime.contains("webp") -> ".webp"
                mime.contains("gif") -> ".gif"
                else -> ".jpg"
            }
            val msg = ChatMessage(
                id = id,
                fromMe = true,
                text = "Zdjęcie",
                timestamp = System.currentTimeMillis(),
                status = MessageStatus.SENDING,
                kind = MessageKind.IMAGE,
                mediaFile = saved.name,
                fileName = "zdjecie$ext",
                mime = mime,
                size = bytes.size.toLong(),
            )
            appendOutgoing(peerId, msg)
            val chat = _chats.value[peerId] ?: return@launch
            val payload = Wire.msg(
                id = msg.id,
                from = me,
                to = peerId,
                text = msg.text,
                ts = msg.timestamp,
                kind = MessageKind.IMAGE.wire,
                data = Base64.encodeToString(bytes, Base64.NO_WRAP),
                mime = mime,
                fileName = msg.fileName,
                size = msg.size,
            )
            deliverPayload(peerId, chat.peerIp, chat.peerPort, msg, payload)
        }
    }

    fun sendFile(peerId: String, uri: Uri, displayName: String) {
        val me = selfInfo()
        if (me.id.isEmpty() || _chats.value[peerId] == null) return
        scope.launch {
            val resolver = app.contentResolver
            val mime = resolver.getType(uri) ?: "application/octet-stream"
            val bytes = runCatching { resolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            if (bytes == null || bytes.isEmpty()) {
                showToast("Nie udało się odczytać pliku")
                return@launch
            }
            if (bytes.size > MAX_ATTACHMENT_BYTES) {
                showToast("Plik jest za duży (maks. 12 MB)")
                return@launch
            }
            val id = UUID.randomUUID().toString()
            val saved = runCatching { File(attachmentsDir, id).apply { writeBytes(bytes) } }.getOrNull()
            if (saved == null) {
                showToast("Nie udało się zapisać pliku")
                return@launch
            }
            val cleanName = displayName.trim().ifEmpty { "plik" }.take(80)
            val msg = ChatMessage(
                id = id,
                fromMe = true,
                text = "Plik: $cleanName",
                timestamp = System.currentTimeMillis(),
                status = MessageStatus.SENDING,
                kind = MessageKind.FILE,
                mediaFile = saved.name,
                fileName = cleanName,
                mime = mime,
                size = bytes.size.toLong(),
            )
            appendOutgoing(peerId, msg)
            val chat = _chats.value[peerId] ?: return@launch
            val payload = Wire.msg(
                id = msg.id,
                from = me,
                to = peerId,
                text = msg.text,
                ts = msg.timestamp,
                kind = MessageKind.FILE.wire,
                data = Base64.encodeToString(bytes, Base64.NO_WRAP),
                mime = mime,
                fileName = cleanName,
                size = msg.size,
            )
            deliverPayload(peerId, chat.peerIp, chat.peerPort, msg, payload)
        }
    }

    fun sendVoice(peerId: String, file: File, durationMs: Long) {
        val me = selfInfo()
        if (me.id.isEmpty() || _chats.value[peerId] == null) return
        scope.launch {
            val bytes = runCatching { file.readBytes() }.getOrNull()
            runCatching { file.delete() }
            if (bytes == null || bytes.isEmpty()) {
                showToast("Nie udało się nagrać wiadomości")
                return@launch
            }
            if (bytes.size > MAX_ATTACHMENT_BYTES) {
                showToast("Nagranie jest za duże")
                return@launch
            }
            val id = UUID.randomUUID().toString()
            val saved = runCatching { File(attachmentsDir, id).apply { writeBytes(bytes) } }.getOrNull()
            if (saved == null) {
                showToast("Nie udało się zapisać nagrania")
                return@launch
            }
            val dur = durationMs.coerceAtLeast(0L)
            val msg = ChatMessage(
                id = id,
                fromMe = true,
                text = "Wiadomość głosowa",
                timestamp = System.currentTimeMillis(),
                status = MessageStatus.SENDING,
                kind = MessageKind.VOICE,
                mediaFile = saved.name,
                fileName = "glosowka.m4a",
                mime = "audio/mp4",
                size = bytes.size.toLong(),
                durationMs = dur,
            )
            appendOutgoing(peerId, msg)
            val chat = _chats.value[peerId] ?: return@launch
            val payload = Wire.msg(
                id = msg.id,
                from = me,
                to = peerId,
                text = msg.text,
                ts = msg.timestamp,
                kind = MessageKind.VOICE.wire,
                data = Base64.encodeToString(bytes, Base64.NO_WRAP),
                mime = "audio/mp4",
                fileName = "glosowka.m4a",
                size = msg.size,
                durationMs = dur,
            )
            deliverPayload(peerId, chat.peerIp, chat.peerPort, msg, payload)
        }
    }

    private fun appendOutgoing(peerId: String, msg: ChatMessage) {
        _chats.update { map ->
            val c = map[peerId] ?: return@update map
            map + (peerId to c.copy(messages = c.messages + msg))
        }
        persistChats()
    }

    private fun deliverPayload(peerId: String, ip: String, port: Int, msg: ChatMessage, payload: String) {
        scope.launch {
            var ok = serverLink?.sendMessage(payload, msg.id) ?: false
            if (!ok) {
                delay(900)
                ok = serverLink?.sendMessage(payload, msg.id) ?: false
            }
            setMessageStatus(peerId, msg.id, if (ok) MessageStatus.DELIVERED else MessageStatus.FAILED)
        }
    }

    fun mediaFileFor(msg: ChatMessage): File? {
        if (msg.mediaFile.isEmpty()) return null
        val f = File(attachmentsDir, msg.mediaFile)
        return if (f.exists()) f else null
    }

    private fun showToast(text: String) {
        Handler(Looper.getMainLooper()).post { Toast.makeText(app, text, Toast.LENGTH_SHORT).show() }
    }

    private fun setMessageStatus(peerId: String, messageId: String, status: MessageStatus) {
        var changed = false
        _chats.update { map ->
            val c = map[peerId] ?: return@update map
            val msgs = c.messages.map { m ->
                if (m.id == messageId && shouldAdvance(m.status, status)) {
                    changed = true
                    m.copy(status = status)
                } else m
            }
            if (changed) map + (peerId to c.copy(messages = msgs)) else map
        }
        if (changed) persistChats()
    }

    private fun shouldAdvance(current: MessageStatus, next: MessageStatus): Boolean {
        if (current == next) return false
        if (next == MessageStatus.FAILED) return current == MessageStatus.SENDING
        return rank(next) > rank(current)
    }

    private fun rank(s: MessageStatus): Int = when (s) {
        MessageStatus.SENDING -> 0
        MessageStatus.FAILED -> 1
        MessageStatus.SENT -> 1
        MessageStatus.DELIVERED -> 2
        MessageStatus.READ -> 3
    }

    fun markRead(peerId: String) {
        val chat = _chats.value[peerId] ?: return
        val unread = chat.messages.filter { !it.fromMe && it.status != MessageStatus.READ }
        if (unread.isEmpty()) return
        val updated = chat.copy(
            messages = chat.messages.map { m ->
                if (!m.fromMe && m.status != MessageStatus.READ) m.copy(status = MessageStatus.READ) else m
            },
        )
        _chats.value = _chats.value + (peerId to updated)
        persistChats()
        if (_settings.value.readReceipts) {
            val payload = Wire.read(unread.map { it.id })
            serverLink?.sendRead(payload)
        }
    }

    // ---------- typing ----------

    fun notifyTyping(peerId: String, typing: Boolean) {
        val me = _profile.value ?: return
        if (!_settings.value.typingIndicator) return
        val chat = _chats.value[peerId] ?: return
        val now = System.currentTimeMillis()
        val last = typingSent[peerId]
        if (typing) {
            if (last != null && last.first && now - last.second < 2000) return
        } else {
            if (last == null || !last.first) return
        }
        typingSent[peerId] = typing to now
        val payload = Wire.typing(me.id, typing, peerId)
        serverLink?.sendTyping(payload)
    }

    private fun onRemoteTyping(from: String, on: Boolean) {
        if (!_settings.value.typingIndicator) return
        if (on) {
            typingSince[from] = System.currentTimeMillis()
            if (from !in _typing.value) _typing.value = _typing.value + from
        } else {
            clearTyping(from)
        }
    }

    private fun clearTyping(id: String) {
        typingSince.remove(id)
        if (id in _typing.value) _typing.value = _typing.value - id
    }

    private fun expireTyping() {
        if (typingSince.isEmpty()) return
        val now = System.currentTimeMillis()
        val stale = typingSince.filterValues { now - it > TYPING_TIMEOUT_MS }.keys
        if (stale.isEmpty()) return
        stale.forEach { typingSince.remove(it) }
        _typing.value = _typing.value - stale
    }

    // ---------- incoming network events ----------

    private fun onNetEvent(event: NetEvent) {
        when (event) {
            is NetEvent.Message -> onIncomingMessage(event)
            is NetEvent.Read -> onRemoteRead(event.ids)
            is NetEvent.Typing -> onRemoteTyping(event.from, event.on)
        }
    }

    private fun onIncomingMessage(m: NetEvent.Message) {
        val me = _profile.value ?: return
        if (m.from == me.id) return
        val text = m.text
        if (text.isBlank()) return
        val existing = _chats.value[m.from]
        if (existing != null && existing.messages.any { it.id == m.id }) return
        val now = System.currentTimeMillis()
        val kind = MessageKind.fromWire(m.kind)
        var mediaFile = ""
        var size = m.size
        if (kind != MessageKind.TEXT) {
            val data = m.data
            if (data.isNullOrEmpty()) return
            val bytes = runCatching { Base64.decode(data, Base64.DEFAULT) }.getOrNull() ?: return
            if (bytes.isEmpty() || bytes.size > MAX_ATTACHMENT_BYTES) return
            val safe = m.id.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(64)
                .ifEmpty { UUID.randomUUID().toString() }
            val f = File(attachmentsDir, safe)
            if (runCatching { f.writeBytes(bytes) }.isFailure) return
            mediaFile = f.name
            size = bytes.size.toLong()
        }
        val preview = when {
            text.isNotBlank() -> text
            kind == MessageKind.IMAGE -> "Zdjęcie"
            kind == MessageKind.VOICE -> "Wiadomość głosowa"
            kind == MessageKind.FILE -> "Plik: " + m.fileName.ifBlank { "plik" }
            else -> ""
        }
        val msg = ChatMessage(
            id = m.id,
            fromMe = false,
            text = preview,
            timestamp = if (m.ts > 0) m.ts else now,
            status = MessageStatus.DELIVERED,
            kind = kind,
            mediaFile = mediaFile,
            fileName = m.fileName,
            mime = m.mime,
            size = size,
            durationMs = m.durationMs,
        )
        val tcpPort = if (m.tcpPort > 0) m.tcpPort else Wire.TCP_PORT
        val fresh = existing?.copy(
            peerName = m.name.ifEmpty { existing.peerName },
            peerAvatar = m.avatar,
            peerAvatarData = m.avatarData.ifEmpty { existing.peerAvatarData },
            peerIp = m.ip.ifEmpty { existing.peerIp },
            peerPort = tcpPort,
            messages = existing.messages + msg,
        ) ?: Chat(
            peerId = m.from,
            peerName = m.name.ifEmpty { "Nieznany" },
            peerStatus = "",
            peerAvatar = m.avatar,
            peerIp = m.ip,
            peerPort = tcpPort,
            messages = listOf(msg),
            peerAvatarData = m.avatarData,
        )
        _chats.value = _chats.value + (m.from to fresh)
        persistChats()

        _peers.update { map ->
            val p = map[m.from]
            val peer = p?.copy(
                name = m.name.ifEmpty { p.name },
                avatarColor = m.avatar,
                avatarData = m.avatarData.ifEmpty { p.avatarData },
                ip = m.ip.ifEmpty { p.ip },
                port = tcpPort,
                lastSeen = now,
                online = true,
            ) ?: Peer(m.from, m.name.ifEmpty { "Nieznany" }, "", m.avatar, m.ip, tcpPort, now, online = true, avatarData = m.avatarData)
            map + (m.from to peer)
        }
        clearTyping(m.from)
        val s = _settings.value
        if (s.sounds || s.vibration) Feedback.incoming(app, s.sounds, s.vibration)
    }

    private fun onRemoteRead(ids: List<String>) {
        if (ids.isEmpty()) return
        val idSet = ids.toSet()
        var changed = false
        _chats.update { map ->
            var any = false
            val out = LinkedHashMap<String, Chat>()
            for ((pid, chat) in map) {
                if (chat.messages.none { it.fromMe && it.id in idSet && it.status != MessageStatus.READ }) {
                    out[pid] = chat
                    continue
                }
                val msgs = chat.messages.map { m ->
                    if (m.fromMe && m.id in idSet && m.status != MessageStatus.READ) {
                        any = true
                        m.copy(status = MessageStatus.READ)
                    } else m
                }
                out[pid] = chat.copy(messages = msgs)
            }
            if (any) {
                changed = true
                out
            } else map
        }
        if (changed) persistChats()
    }

    // ---------- persistence ----------

    private fun loadProfile(): UserProfile? = runCatching {
        if (!profileFile.exists()) return null
        val o = JSONObject(profileFile.readText())
        val p = JsonCodec.profileFromJson(o)
        if (p.id.isEmpty()) return null
        if (p.token.isEmpty()) {
            runCatching { profileFile.delete() }
            runCatching { chatsFile.delete() }
            return null
        }
        p
    }.getOrNull()

    private fun loadSettings(): AppSettings = runCatching {
        if (!settingsFile.exists()) return AppSettings()
        JsonCodec.settingsFromJson(JSONObject(settingsFile.readText()))
    }.getOrDefault(AppSettings())

    private fun loadChats(): Map<String, Chat> = runCatching {
        if (!chatsFile.exists()) return emptyMap()
        JsonCodec.chatsFromJson(JSONObject(chatsFile.readText()))
    }.getOrDefault(emptyMap())

    private fun persistProfile() {
        val p = _profile.value ?: return
        persistScope.launch {
            runCatching { profileFile.writeText(JsonCodec.profileToJson(p).toString()) }
        }
    }

    private fun persistChats() {
        val snapshot = _chats.value
        persistScope.launch {
            runCatching { chatsFile.writeText(JsonCodec.chatsToJson(snapshot).toString()) }
        }
    }

    companion object {
        const val MAX_ATTACHMENT_BYTES = 12 * 1024 * 1024
        private const val ONLINE_TIMEOUT_MS = 9000L
        private const val FORGET_MS = 30000L
        private const val TYPING_TIMEOUT_MS = 6000L
    }
}
