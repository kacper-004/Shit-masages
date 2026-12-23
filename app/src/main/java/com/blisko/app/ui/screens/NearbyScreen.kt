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
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.blisko.app.AppController
import com.blisko.app.data.AppSettings
import com.blisko.app.data.NetState
import com.blisko.app.data.Peer
import com.blisko.app.ui.components.Avatar
import com.blisko.app.ui.components.EmptyState
import com.blisko.app.ui.components.ScreenHeader
import com.blisko.app.ui.design.AppText
import com.blisko.app.ui.design.AppTextStyle
import com.blisko.app.ui.design.DsCard
import com.blisko.app.ui.design.DsIconButton
import com.blisko.app.ui.design.DsLoading
import com.blisko.app.ui.theme.AppIcons
import com.blisko.app.ui.theme.AppTheme

@Composable
fun NearbyScreen(
    controller: AppController,
    peers: Map<String, Peer>,
    net: NetState,
    settings: AppSettings,
    onOpenChat: (String) -> Unit,
) {
    val colors = AppTheme.colors
    val sortedPeers = remember(peers) {
        peers.values.sortedWith(compareByDescending<Peer> { it.online }.thenBy { it.name.lowercase() })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
    ) {
        item {
            ScreenHeader(
                title = "Osoby",
                subtitle = "Osoby połączone z serwerem",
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
        }

        item {
            NearbySectionTitle(
                text = "Na serwerze",
                trailing = if (sortedPeers.isNotEmpty()) "${sortedPeers.count { it.online }} online • ${sortedPeers.size} znanych" else null,
            )
        }

        if (sortedPeers.isEmpty()) {
            item {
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
                        description = "Sprawdź adres serwera w Ustawieniach → Sieć i upewnij się, że serwer Vmeseges działa.",
                    )
                }
            }
        } else {
            items(sortedPeers, key = { it.id }) { peer ->
                PeerRow(
                    peer = peer,
                    onOpen = {
                        controller.ensureChat(peer)
                        onOpenChat(peer.id)
                    },
                )
            }
        }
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
private fun PeerRow(peer: Peer, onOpen: () -> Unit) {
    val colors = AppTheme.colors
    DsCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        onClick = onOpen,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(
                name = peer.name,
                colorIndex = peer.avatarColor,
                size = 46.dp,
                online = peer.online,
                imageData = peer.avatarData,
            )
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
