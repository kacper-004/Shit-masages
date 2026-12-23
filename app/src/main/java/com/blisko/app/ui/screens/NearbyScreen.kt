package com.blisko.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.blisko.app.AppController
import com.blisko.app.data.AppSettings
import com.blisko.app.data.ConnMode
import com.blisko.app.data.NetState
import com.blisko.app.data.Peer
import com.blisko.app.net.Wire
import com.blisko.app.ui.components.Avatar
import com.blisko.app.ui.components.EmptyState
import com.blisko.app.ui.components.RowDivider
import com.blisko.app.ui.components.ScreenHeader
import com.blisko.app.ui.components.SettingSwitchRow
import com.blisko.app.ui.design.AppText
import com.blisko.app.ui.design.AppTextStyle
import com.blisko.app.ui.design.DsButton
import com.blisko.app.ui.design.DsButtonStyle
import com.blisko.app.ui.design.DsCard
import com.blisko.app.ui.design.DsDialog
import com.blisko.app.ui.design.DsIconButton
import com.blisko.app.ui.design.DsLoading
import com.blisko.app.ui.design.DsTextField
import com.blisko.app.ui.theme.AppIcons
import com.blisko.app.ui.theme.AppTheme
import kotlinx.coroutines.launch

@Composable
fun NearbyScreen(
    controller: AppController,
    peers: Map<String, Peer>,
    net: NetState,
    settings: AppSettings,
    onOpenChat: (String) -> Unit,
) {
    val colors = AppTheme.colors
    var showAdd by remember { mutableStateOf(false) }
    val serverMode = settings.connMode == ConnMode.SERVER
    val sortedPeers = remember(peers) {
        peers.values.sortedWith(compareByDescending<Peer> { it.online }.thenBy { it.name.lowercase() })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
    ) {
        item {
            ScreenHeader(
                title = "Blisko",
                subtitle = if (serverMode) "Osoby połączone z serwerem" else "Urządzenia w Twojej sieci Wi-Fi",
                trailing = {
                    DsIconButton(
                        onClick = { controller.refreshNetwork() },
                        icon = AppIcons.Refresh,
                        contentDescription = "Odśwież",
                        background = colors.surfaceContainer,
                        size = 42.dp,
                    )
                },
            )
        }

        item {
            if (serverMode) {
                DsCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(46.dp).clip(CircleShape).background(colors.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                M3Icon(
                                    imageVector = AppIcons.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                    tint = colors.onPrimaryContainer,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                AppText(
                                    text = if (net.linkConnected) "Połączono z serwerem" else "Brak połączenia z serwerem",
                                    style = AppTextStyle.HEADLINE,
                                )
                                AppText(
                                    text = if (settings.serverHost.isBlank()) "Nie ustawiono adresu serwera"
                                    else "${settings.serverHost}:${settings.serverPort}",
                                    style = AppTextStyle.CAPTION,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(
                                active = net.linkConnected,
                                label = if (net.linkConnected) "Serwer online" else "Serwer offline",
                            )
                            if (!net.linkConnected && net.linkError != null) {
                                AppText(
                                    text = net.linkError,
                                    style = AppTextStyle.CAPTION,
                                    color = colors.error,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            } else {
                DsCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(46.dp).clip(CircleShape).background(colors.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                M3Icon(
                                    imageVector = AppIcons.Wifi,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                    tint = colors.onPrimaryContainer,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                AppText(
                                    text = if (net.localIps.isEmpty()) "Brak połączenia z Wi-Fi" else "Połączono z siecią lokalną",
                                    style = AppTextStyle.HEADLINE,
                                )
                                AppText(
                                    text = if (net.localIps.isEmpty()) "Włącz Wi-Fi, aby rozmawiać z urządzeniami obok"
                                    else "Twój adres: " + net.localIps.joinToString(", "),
                                    style = AppTextStyle.CAPTION,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(
                                active = net.discoveryRunning,
                                label = when {
                                    net.discoveryError != null -> "Błąd nasłuchu"
                                    net.discoveryRunning -> "Nasłuchiwanie aktywne"
                                    else -> "Widoczność wyłączona"
                                },
                            )
                            StatusPill(
                                active = net.serverRunning,
                                label = if (net.serverRunning) "Port ${Wire.TCP_PORT} otwarty" else "Port ${Wire.TCP_PORT} zamknięty",
                            )
                        }
                    }
                    RowDivider()
                    SettingSwitchRow(
                        title = "Widoczność w sieci",
                        subtitle = "Inne urządzenia z Blisko mogą Cię znaleźć",
                        checked = settings.discoverable,
                        onCheckedChange = { controller.toggleDiscoverable(it) },
                    )
                }
            }
        }

        item {
            NearbySectionTitle(
                text = if (serverMode) "Na serwerze" else "W pobliżu",
                trailing = if (sortedPeers.isNotEmpty()) "${sortedPeers.count { it.online }} online • ${sortedPeers.size} znanych" else null,
            )
        }

        if (sortedPeers.isEmpty()) {
            item {
                if (serverMode) {
                    if (net.linkConnected) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            DsLoading(size = 40.dp)
                            Spacer(Modifier.height(14.dp))
                            AppText(
                                text = "Czekam na innych na serwerze...",
                                style = AppTextStyle.SUBTITLE,
                                color = colors.onSurfaceVariant,
                            )
                            AppText(
                                text = "Osoby pojawią się tutaj, gdy tylko połączą się z tym samym serwerem.",
                                style = AppTextStyle.CAPTION,
                                color = colors.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 36.dp, vertical = 6.dp),
                            )
                        }
                    } else {
                        EmptyState(
                            icon = AppIcons.Bolt,
                            title = "Brak połączenia z serwerem",
                            description = "Ustaw adres serwera w Ustawieniach → Sieć. Możesz też wrócić do trybu Wi-Fi (LAN).",
                        )
                    }
                } else if (net.discoveryRunning) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        DsLoading(size = 40.dp)
                        Spacer(Modifier.height(14.dp))
                        AppText(
                            text = "Szukanie urządzeń w sieci...",
                            style = AppTextStyle.SUBTITLE,
                            color = colors.onSurfaceVariant,
                        )
                        AppText(
                            text = "Upewnij się, że druga osoba ma otwarte Blisko i jest w tej samej sieci Wi-Fi.",
                            style = AppTextStyle.CAPTION,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 36.dp, vertical = 6.dp),
                        )
                    }
                } else {
                    EmptyState(
                        icon = AppIcons.Wifi,
                        title = "Widoczność wyłączona",
                        description = "Włącz „Widoczność w sieci”, aby szukać urządzeń. Możesz też dodać urządzenie ręcznie po adresie IP.",
                    )
                }
            }
        } else {
            items(sortedPeers, key = { it.id }) { peer ->
                PeerRow(
                    peer = peer,
                    serverMode = serverMode,
                    onOpen = {
                        controller.ensureChat(peer)
                        onOpenChat(peer.id)
                    },
                )
            }
        }

        if (!serverMode) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    DsButton(
                        text = "Dodaj przez adres IP",
                        onClick = { showAdd = true },
                        modifier = Modifier.fillMaxWidth(),
                        style = DsButtonStyle.TONAL,
                        icon = AppIcons.Add,
                    )
                }
            }
        }

        if (!serverMode && settings.manualPeers.isNotEmpty()) {
            item { NearbySectionTitle(text = "Zapamiętane adresy") }
            items(settings.manualPeers, key = { "${it.ip}:${it.port}" }) { addr ->
                val match = peers.values.firstOrNull { it.ip == addr.ip && it.port == addr.port }
                DsCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            AppText(text = "${addr.ip}:${addr.port}", style = AppTextStyle.HEADLINE)
                            AppText(
                                text = when {
                                    match == null -> "Brak połączenia"
                                    match.online -> "${match.name} • online"
                                    else -> "${match.name} • offline"
                                },
                                style = AppTextStyle.CAPTION,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        DsIconButton(
                            onClick = { controller.removeManualPeer(addr) },
                            icon = AppIcons.Delete,
                            contentDescription = "Usuń adres",
                            tint = colors.onSurfaceVariant,
                            size = 38.dp,
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddByIpDialog(
            controller = controller,
            onDismiss = { showAdd = false },
            onConnected = { peerId ->
                showAdd = false
                onOpenChat(peerId)
            },
        )
    }
}

@Composable
private fun NearbySectionTitle(text: String, trailing: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppText(
            text = text.uppercase(),
            style = AppTextStyle.CAPTION,
            color = AppTheme.colors.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            AppText(
                text = trailing,
                style = AppTextStyle.CAPTION,
                color = AppTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatusPill(active: Boolean, label: String) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) colors.primaryContainer else colors.surfaceContainerHigh)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (active) Color(0xFF2ECC71) else colors.outline),
        )
        Spacer(Modifier.width(6.dp))
        AppText(
            text = label,
            style = AppTextStyle.CAPTION,
            color = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun PeerRow(peer: Peer, serverMode: Boolean, onOpen: () -> Unit) {
    val colors = AppTheme.colors
    DsCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        onClick = onOpen,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(name = peer.name, colorIndex = peer.avatarColor, size = 46.dp, online = peer.online)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = peer.name,
                    style = AppTextStyle.HEADLINE,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                AppText(
                    text = buildString {
                        append(if (peer.online) "online" else "offline")
                        if (peer.status.isNotBlank()) append(" • ").append(peer.status)
                        if (!serverMode) append(" • ").append(peer.ip)
                    },
                    style = AppTextStyle.CAPTION,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.primaryContainer)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                M3Icon(
                    imageVector = AppIcons.Chat,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = colors.onPrimaryContainer,
                )
                Spacer(Modifier.width(5.dp))
                AppText(
                    text = "Napisz",
                    style = AppTextStyle.CAPTION,
                    color = colors.onPrimaryContainer,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun AddByIpDialog(
    controller: AppController,
    onDismiss: () -> Unit,
    onConnected: (String) -> Unit,
) {
    val colors = AppTheme.colors
    val scope = rememberCoroutineScope()
    var ip by rememberSaveable { mutableStateOf("") }
    var portText by rememberSaveable { mutableStateOf(Wire.TCP_PORT.toString()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    DsDialog(
        show = true,
        title = "Dodaj przez adres IP",
        text = "Wpisz adres urządzenia w tej samej sieci Wi-Fi. Port możesz zostawić domyślny.",
        confirmText = if (busy) "Łączenie..." else "Połącz",
        dismissText = "Anuluj",
        onConfirm = {
            if (!busy) {
                val cleanIp = ip.trim()
                val port = portText.trim().toIntOrNull()
                if (cleanIp.isEmpty() || cleanIp.any { it.isWhitespace() }) {
                    error = "Podaj poprawny adres IP, np. 192.168.1.42"
                } else if (port == null || port !in 1024..65535) {
                    error = "Port musi być liczbą z zakresu 1024–65535"
                } else {
                    busy = true
                    error = null
                    scope.launch {
                        val pong = controller.probeManual(cleanIp, port)
                        busy = false
                        if (pong == null) {
                            error = "Nie udało się połączyć. Sprawdź adres IP, port i czy druga osoba ma otwarte Blisko."
                        } else {
                            val peer = controller.addManualPeer(cleanIp, port, pong)
                            if (peer == null) {
                                error = "To Twoje własne urządzenie."
                            } else {
                                controller.ensureChat(peer)
                                onConnected(peer.id)
                            }
                        }
                    }
                }
            }
        },
        onDismiss = { if (!busy) onDismiss() },
        extraContent = {
            Spacer(Modifier.height(8.dp))
            DsTextField(
                value = ip,
                onValueChange = { ip = it; error = null },
                placeholder = "Adres IP, np. 192.168.1.42",
                leadingIcon = AppIcons.Wifi,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
            )
            Spacer(Modifier.height(8.dp))
            DsTextField(
                value = portText,
                onValueChange = { portText = it.filter { ch -> ch.isDigit() }.take(5); error = null },
                placeholder = "Port (domyślnie ${Wire.TCP_PORT})",
                leadingIcon = AppIcons.Bolt,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            )
            val err = error
            if (err != null) {
                AppText(
                    text = err,
                    style = AppTextStyle.CAPTION,
                    color = colors.error,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (busy) {
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DsLoading(size = 20.dp)
                    Spacer(Modifier.width(8.dp))
                    AppText(
                        text = "Łączenie z urządzeniem...",
                        style = AppTextStyle.CAPTION,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        },
    )
}
