package com.blisko.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blisko.app.data.AppSettings
import com.blisko.app.data.Chat
import com.blisko.app.ui.components.Avatar
import com.blisko.app.ui.components.EmptyState
import com.blisko.app.ui.components.ScreenHeader
import com.blisko.app.ui.design.AppText
import com.blisko.app.ui.design.AppTextStyle
import com.blisko.app.ui.design.DsButton
import com.blisko.app.ui.design.DsButtonStyle
import com.blisko.app.ui.design.DsCard
import com.blisko.app.ui.design.DsDialog
import com.blisko.app.ui.design.DsTextField
import com.blisko.app.ui.theme.AppIcons
import com.blisko.app.ui.theme.AppTheme
import com.blisko.app.util.Formats

private fun chatsCountLabel(n: Int): String = when {
    n == 1 -> "1 rozmowa"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "$n rozmowy"
    else -> "$n rozmów"
}

@Composable
fun ChatsScreen(
    chats: Map<String, Chat>,
    settings: AppSettings,
    typing: Set<String>,
    onOpenChat: (String) -> Unit,
    onDeleteChat: (String) -> Unit,
    onGoNearby: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    val colors = AppTheme.colors

    val sorted = remember(chats) { chats.values.sortedByDescending { it.lastMessage?.timestamp ?: 0L } }
    val filtered = remember(sorted, query) {
        val q = query.trim()
        if (q.isEmpty()) sorted
        else sorted.filter {
            it.peerName.contains(q, ignoreCase = true) ||
                (it.lastMessage?.text?.contains(q, ignoreCase = true) == true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 108.dp),
    ) {
        item {
            ScreenHeader(
                title = "Czaty",
                subtitle = if (chats.isEmpty()) "Brak rozmów" else chatsCountLabel(chats.size),
            )
        }

        if (chats.isNotEmpty()) {
            item {
                DsTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Szukaj rozmowy",
                    leadingIcon = AppIcons.Search,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(6.dp))
            }
        }

        when {
            chats.isEmpty() -> {
                item {
                    EmptyState(
                        icon = AppIcons.Chat,
                        title = "Cisza jak w bibliotece",
                        description = "Gdy ktoś z Twojego serwera zacznie pisać, rozmowa pojawi się tutaj. Sprawdź zakładkę Osoby, aby zobaczyć, kto jest online.",
                    )
                }
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        DsButton(
                            text = "Zobacz osoby",
                            onClick = onGoNearby,
                            style = DsButtonStyle.TONAL,
                            icon = AppIcons.Person,
                        )
                    }
                }
            }

            filtered.isEmpty() -> {
                item {
                    EmptyState(
                        icon = AppIcons.Search,
                        title = "Brak wyników",
                        description = "Żadna rozmowa nie pasuje do „${query.trim()}”.",
                    )
                }
            }

            else -> {
                items(filtered, key = { it.peerId }) { chat ->
                    ChatRow(
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(260),
                            fadeOutSpec = tween(160),
                            placementSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
                        ),
                        chat = chat,
                        use24h = settings.time24h,
                        compact = settings.compactChats,
                        isTyping = chat.peerId in typing && settings.typingIndicator,
                        onClick = { onOpenChat(chat.peerId) },
                        onLongClick = { pendingDelete = chat.peerId },
                    )
                }
            }
        }
    }

    val del = pendingDelete
    if (del != null) {
        val chat = chats[del]
        DsDialog(
            show = true,
            title = "Usunąć rozmowę?",
            text = if (chat != null) "Cała historia rozmowy z ${chat.peerName} zostanie usunięta z tego urządzenia." else null,
            confirmText = "Usuń",
            dismissText = "Anuluj",
            destructive = true,
            onConfirm = {
                onDeleteChat(del)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun ChatRow(
    chat: Chat,
    use24h: Boolean,
    compact: Boolean,
    isTyping: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val last = chat.lastMessage
    val unread = chat.unreadCount
    DsCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        onClick = onClick,
        onLongClick = onLongClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = if (compact) 8.dp else 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(name = chat.peerName, colorIndex = chat.peerAvatar, size = if (compact) 40.dp else 48.dp, imageData = chat.peerAvatarData)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppText(
                        text = chat.peerName,
                        style = AppTextStyle.HEADLINE,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (last != null) {
                        AppText(
                            text = Formats.chatStamp(last.timestamp, use24h),
                            style = AppTextStyle.CAPTION,
                            color = if (unread > 0) colors.primary else colors.onSurfaceVariant,
                            fontWeight = if (unread > 0) FontWeight.SemiBold else null,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val preview = when {
                        isTyping -> "pisze..."
                        last == null -> "Brak wiadomości"
                        else -> (if (last.fromMe) "Ty: " else "") + last.text
                    }
                    AppText(
                        text = preview,
                        style = AppTextStyle.SUBTITLE,
                        color = when {
                            isTyping -> colors.primary
                            unread > 0 -> colors.onSurface
                            else -> colors.onSurfaceVariant
                        },
                        fontWeight = if (unread > 0 || isTyping) FontWeight.SemiBold else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    AnimatedVisibility(
                        visible = unread > 0,
                        enter = fadeIn(tween(180)) + scaleIn(
                            initialScale = 0.5f,
                            animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
                        ),
                        exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.5f),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                                    .clip(CircleShape)
                                    .background(colors.primary)
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                M3Text(
                                    text = if (unread > 99) "99+" else unread.toString(),
                                    color = colors.onPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
