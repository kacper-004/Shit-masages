package com.blisko.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blisko.app.AppController
import com.blisko.app.data.BubbleStyle
import com.blisko.app.data.ChatMessage
import com.blisko.app.data.MessageStatus
import com.blisko.app.ui.components.BlurredBlobs
import com.blisko.app.ui.design.AppText
import com.blisko.app.ui.design.AppTextStyle
import com.blisko.app.ui.design.DsDialog
import com.blisko.app.ui.design.DsIconButton
import com.blisko.app.ui.design.DsScaffold
import com.blisko.app.ui.design.DsTextField
import com.blisko.app.ui.design.DsTopBar
import com.blisko.app.ui.theme.AppColors
import com.blisko.app.ui.theme.AppIcons
import com.blisko.app.ui.theme.AppTheme
import com.blisko.app.util.Formats

@Composable
fun ChatScreen(
    controller: AppController,
    peerId: String,
    onBack: () -> Unit,
) {
    val chats by controller.chats.collectAsState()
    val peers by controller.peers.collectAsState()
    val typing by controller.typing.collectAsState()
    val settings by controller.settings.collectAsState()
    val chat = chats[peerId]
    val colors = AppTheme.colors

    var draft by rememberSaveable(peerId) { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    BackHandler(onBack = onBack)

    val peer = peers[peerId]
    val isOnline = peer?.online ?: false
    val isTyping = peerId in typing && settings.typingIndicator
    val statusText = peer?.status?.takeIf { it.isNotBlank() }
    val subtitle = when {
        isTyping -> "pisze..."
        isOnline -> if (statusText != null) "online • $statusText" else "online"
        else -> if (statusText != null) "offline • $statusText" else "offline"
    }

    val messageCount = chat?.messages?.size ?: 0

    LaunchedEffect(peerId, messageCount) {
        if (messageCount > 0) controller.markRead(peerId)
    }
    LaunchedEffect(messageCount, isTyping) {
        if (messageCount > 0) listState.animateScrollToItem(0)
    }
    DisposableEffect(peerId) {
        onDispose { controller.notifyTyping(peerId, false) }
    }

    fun send() {
        val body = draft
        if (body.isBlank()) return
        draft = ""
        controller.sendMessage(peerId, body)
    }

    if (chat == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    DsScaffold(
        topBar = {
            DsTopBar(
                title = chat.peerName,
                subtitle = subtitle,
                onBack = onBack,
                actions = {
                    DsIconButton(
                        onClick = { confirmDelete = true },
                        icon = AppIcons.Delete,
                        contentDescription = "Usuń rozmowę",
                        tint = colors.onSurfaceVariant,
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (settings.chatWallpaper) {
                    BlurredBlobs(
                        modifier = Modifier.fillMaxSize().blur(80.dp),
                        intensity = 0.85f,
                        colors = colors,
                    )
                    ChatWallpaper(colors = colors)
                }
                if (messageCount == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(colors.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            M3Icon(
                                imageVector = AppIcons.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(32.dp),
                                tint = colors.onPrimaryContainer,
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        AppText(
                            text = "Początek rozmowy z ${chat.peerName}",
                            style = AppTextStyle.TITLE,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        AppText(
                            text = "Wiadomości lecą prosto przez Twoją sieć Wi-Fi — bez serwerów i chmury.",
                            style = AppTextStyle.SUBTITLE,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                LazyColumn(
                    state = listState,
                    reverseLayout = true,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp),
                ) {
                    if (isTyping) {
                        item(key = "__typing__") {
                            TypingBubble(cornerScale = settings.cornerScale)
                        }
                    }
                    items(chat.messages.asReversed(), key = { it.id }) { msg ->
                        MessageBubble(
                            msg = msg,
                            style = settings.bubbleStyle,
                            cornerScale = settings.cornerScale,
                            use24h = settings.time24h,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.divider.copy(alpha = 0.5f)),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    DsTextField(
                        value = draft,
                        onValueChange = { value ->
                            draft = value
                            controller.notifyTyping(peerId, value.isNotBlank())
                        },
                        placeholder = "Wiadomość...",
                        modifier = Modifier.weight(1f),
                        singleLine = settings.sendOnEnter,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = if (settings.sendOnEnter) ImeAction.Send else ImeAction.Default,
                        ),
                        keyboardActions = KeyboardActions(onSend = { send() }),
                    )
                    Spacer(Modifier.width(8.dp))
                    val canSend = draft.isNotBlank()
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(if (canSend) colors.primary else colors.surfaceContainerHigh)
                            .clickable(enabled = canSend) { send() },
                        contentAlignment = Alignment.Center,
                    ) {
                        M3Icon(
                            imageVector = AppIcons.Send,
                            contentDescription = "Wyślij",
                            modifier = Modifier.size(22.dp),
                            tint = if (canSend) colors.onPrimary else colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    DsDialog(
        show = confirmDelete,
        title = "Usunąć rozmowę?",
        text = "Cała historia rozmowy z ${chat.peerName} zostanie usunięta z tego urządzenia.",
        confirmText = "Usuń",
        dismissText = "Anuluj",
        destructive = true,
        onConfirm = {
            confirmDelete = false
            controller.deleteChat(peerId)
            onBack()
        },
        onDismiss = { confirmDelete = false },
    )
}

@Composable
private fun ChatWallpaper(colors: AppColors) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val step = 30.dp.toPx()
        val radius = 1.6.dp.toPx()
        val dot = colors.outlineVariant.copy(alpha = 0.45f)
        var y = step * 0.5f
        var row = 0
        while (y < size.height) {
            var x = if (row % 2 == 0) step * 0.5f else step
            while (x < size.width) {
                drawCircle(color = dot, radius = radius, center = Offset(x, y))
                x += step
            }
            y += step * 0.75f
            row++
        }
    }
}

@Composable
private fun MessageBubble(
    msg: ChatMessage,
    style: BubbleStyle,
    cornerScale: Float,
    use24h: Boolean,
) {
    val colors = AppTheme.colors
    val radius = (20f * cornerScale).dp
    val small = (7f * cornerScale).dp
    val shape = when (style) {
        BubbleStyle.ROUNDED -> if (msg.fromMe) {
            RoundedCornerShape(topStart = radius, topEnd = radius, bottomStart = radius, bottomEnd = small)
        } else {
            RoundedCornerShape(topStart = radius, topEnd = radius, bottomStart = small, bottomEnd = radius)
        }
        BubbleStyle.PILL -> RoundedCornerShape(percent = 50)
        BubbleStyle.COMPACT -> RoundedCornerShape((10f * cornerScale).dp)
    }
    val bg = if (msg.fromMe) colors.primary else colors.surfaceContainerHigh
    val fg = if (msg.fromMe) colors.onPrimary else colors.onSurface
    val metaColor = if (msg.fromMe) colors.onPrimary.copy(alpha = 0.78f) else colors.onSurfaceVariant

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        contentAlignment = if (msg.fromMe) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        val maxBubbleWidth = maxWidth * 0.80f
        Column(
            modifier = Modifier
                .widthIn(max = maxBubbleWidth)
                .clip(shape)
                .background(bg)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            AppText(
                text = msg.text,
                style = AppTextStyle.BODY,
                color = fg,
            )
            Spacer(Modifier.height(3.dp))
            Row(
                modifier = Modifier.align(Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                M3Text(
                    text = Formats.time(msg.timestamp, use24h),
                    color = metaColor,
                    fontSize = 11.sp,
                )
                if (msg.fromMe) {
                    Spacer(Modifier.width(4.dp))
                    StatusIcon(status = msg.status, metaColor = metaColor, colors = colors)
                }
            }
        }
    }
}

@Composable
private fun StatusIcon(status: MessageStatus, metaColor: Color, colors: AppColors) {
    when (status) {
        MessageStatus.SENDING -> M3Icon(
            imageVector = AppIcons.Check,
            contentDescription = "Wysyłanie",
            modifier = Modifier.size(15.dp),
            tint = metaColor.copy(alpha = 0.45f),
        )
        MessageStatus.SENT -> M3Icon(
            imageVector = AppIcons.Check,
            contentDescription = "Wysłano",
            modifier = Modifier.size(15.dp),
            tint = metaColor,
        )
        MessageStatus.DELIVERED -> M3Icon(
            imageVector = AppIcons.DoneAll,
            contentDescription = "Dostarczono",
            modifier = Modifier.size(16.dp),
            tint = metaColor,
        )
        MessageStatus.READ -> M3Icon(
            imageVector = AppIcons.DoneAll,
            contentDescription = "Przeczytano",
            modifier = Modifier.size(16.dp),
            tint = colors.onPrimary,
        )
        MessageStatus.FAILED -> M3Icon(
            imageVector = AppIcons.Close,
            contentDescription = "Nie wysłano",
            modifier = Modifier.size(15.dp),
            tint = colors.error,
        )
    }
}

@Composable
private fun TypingBubble(cornerScale: Float) {
    val colors = AppTheme.colors
    val transition = rememberInfiniteTransition(label = "typing")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape((18f * cornerScale).dp))
                .background(colors.surfaceContainerHigh)
                .padding(horizontal = 15.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) { index ->
                val alpha by transition.animateFloat(
                    initialValue = 0.25f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 450, delayMillis = index * 150, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "dot$index",
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(colors.onSurfaceVariant.copy(alpha = alpha)),
                )
            }
        }
    }
}
