package com.blisko.app.data

enum class DesignSystem(val label: String, val tagline: String) {
    MATERIAL("Material 3 Expressive", "Żywe kolory, sprężyste animacje, miękkie kształty"),
    MIUIX("MIUIX", "Czysty styl HyperOS: karty, squircle, delikatne cienie"),
}

enum class ThemeMode(val label: String) {
    SYSTEM("Systemowy"),
    LIGHT("Jasny"),
    DARK("Ciemny"),
}

enum class PaletteId(val label: String, val seed: Long) {
    INDIGO("Fiolet", 0xFF6750A4),
    BLUE("Ocean", 0xFF1E6FE8),
    CYAN("Lazur", 0xFF0088B3),
    TEAL("Morska", 0xFF00897B),
    GREEN("Las", 0xFF2E8B57),
    MATCHA("Matcha", 0xFF7C9A3E),
    AMBER("Miód", 0xFFE08E00),
    ORANGE("Zachód", 0xFFF4511E),
    ROSE("Róża", 0xFFE11D48),
    PINK("Bubblegum", 0xFFEC4899),
    PURPLE("Ametyst", 0xFF8B5CF6),
    GRAPHITE("Grafit", 0xFF5B6472),
    ;

    companion object {
        fun fromName(name: String?): PaletteId =
            entries.firstOrNull { it.name == name } ?: INDIGO
    }
}

enum class BubbleStyle(val label: String) {
    ROUNDED("Zaokrąglone"),
    PILL("Kapsułki"),
    COMPACT("Kompaktowe"),
}

enum class AuthMethod(val label: String) {
    PHONE("Telefon"),
    EMAIL("E-mail"),
}

enum class ConnMode(val label: String) {
    LAN("Wi-Fi (LAN)"),
    SERVER("Serwer"),
}

enum class MessageStatus {
    SENDING,
    SENT,
    DELIVERED,
    READ,
    FAILED,
}

data class UserProfile(
    val id: String,
    val name: String,
    val method: AuthMethod,
    val identifier: String,
    val status: String,
    val avatarColor: Int,
    val createdAt: Long,
    val avatarData: String = "",
    val token: String = "",
)

data class ManualPeer(
    val ip: String,
    val port: Int,
)

// Domyślny adres serwera proponowany w nowych instalacjach.
// Zmień tutaj (np. na adres VPS lub tunelu), żeby wszyscy łączyli się automatycznie.
const val DEFAULT_SERVER_HOST = "192.168.0.10"

data class AppSettings(
    val design: DesignSystem = DesignSystem.MATERIAL,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val palette: PaletteId = PaletteId.INDIGO,
    val dynamicColor: Boolean = false,
    val amoledBlack: Boolean = false,
    val fontScale: Float = 1f,
    val cornerScale: Float = 1f,
    val bubbleStyle: BubbleStyle = BubbleStyle.ROUNDED,
    val chatWallpaper: Boolean = true,
    val animations: Boolean = true,
    val compactChats: Boolean = false,
    val discoverable: Boolean = true,
    val autoDiscovery: Boolean = true,
    val manualPeers: List<ManualPeer> = emptyList(),
    val sounds: Boolean = true,
    val vibration: Boolean = true,
    val sendOnEnter: Boolean = true,
    val typingIndicator: Boolean = true,
    val readReceipts: Boolean = true,
    val time24h: Boolean = true,
    val showUnreadBadge: Boolean = true,
    val connMode: ConnMode = ConnMode.SERVER,
    val serverAuto: Boolean = true,
    val serverEndpointId: String = "",
    val serverHost: String = DEFAULT_SERVER_HOST,
    val serverPort: Int = 42102,
    val serverPassword: String = "",
)

data class Peer(
    val id: String,
    val name: String,
    val status: String,
    val avatarColor: Int,
    val ip: String,
    val port: Int,
    val lastSeen: Long,
    val online: Boolean,
    val manual: Boolean = false,
    val avatarData: String = "",
)

enum class MessageKind(val wire: String) {
    TEXT("text"),
    IMAGE("image"),
    VOICE("voice"),
    FILE("file"),
    ;

    companion object {
        fun fromWire(value: String?): MessageKind =
            entries.firstOrNull { it.wire == value } ?: TEXT
    }
}

data class ChatMessage(
    val id: String,
    val fromMe: Boolean,
    val text: String,
    val timestamp: Long,
    val status: MessageStatus,
    val kind: MessageKind = MessageKind.TEXT,
    val mediaFile: String = "",
    val fileName: String = "",
    val mime: String = "",
    val size: Long = 0L,
    val durationMs: Long = 0L,
)

data class Chat(
    val peerId: String,
    val peerName: String,
    val peerStatus: String,
    val peerAvatar: Int,
    val peerIp: String,
    val peerPort: Int,
    val messages: List<ChatMessage>,
    val peerAvatarData: String = "",
) {
    val lastMessage: ChatMessage? get() = messages.lastOrNull()
    val unreadCount: Int get() = messages.count { !it.fromMe && it.status != MessageStatus.READ }
}

data class NetState(
    val localIps: List<String> = emptyList(),
    val discoveryRunning: Boolean = false,
    val discoveryError: String? = null,
    val serverRunning: Boolean = false,
    val serverError: String? = null,
    val linkConnected: Boolean = false,
    val linkError: String? = null,
    val activeEndpointName: String = "",
    val activeLatencyMs: Long = -1L,
)

val AvatarColorCount = 8

fun defaultAvatarColor(seed: String): Int {
    if (seed.isEmpty()) return 0
    var h = 7
    for (c in seed) h = h * 31 + c.code
    return ((h % AvatarColorCount) + AvatarColorCount) % AvatarColorCount
}
