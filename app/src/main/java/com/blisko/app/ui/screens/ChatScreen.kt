package com.blisko.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.blisko.app.AppController
import com.blisko.app.data.BubbleStyle
import com.blisko.app.data.ChatMessage
import com.blisko.app.data.MessageKind
import com.blisko.app.data.MessageStatus
import com.blisko.app.ui.components.BlurredBlobs
import com.blisko.app.ui.design.AppText
import com.blisko.app.ui.design.AppTextStyle
import com.blisko.app.ui.design.DsButton
import com.blisko.app.ui.design.DsButtonStyle
import com.blisko.app.ui.design.DsDialog
import com.blisko.app.ui.design.DsIconButton
import com.blisko.app.ui.design.DsLoading
import com.blisko.app.ui.design.DsScaffold
import com.blisko.app.ui.design.DsTextField
import com.blisko.app.ui.design.DsTopBar
import com.blisko.app.ui.design.rememberPressScale
import com.blisko.app.ui.theme.AppColors
import com.blisko.app.ui.theme.AppIcons
import com.blisko.app.ui.theme.AppTheme
import com.blisko.app.util.Formats
import com.blisko.app.util.VoiceRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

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
    val context = LocalContext.current

    var draft by rememberSaveable(peerId) { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    var showEmoji by remember { mutableStateOf(false) }
    var showAttach by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }
    val recorder = remember { VoiceRecorder(context) }
    val listState = rememberLazyListState()
    val pulseTransition = rememberInfiniteTransition(label = "recordingPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    BackHandler(onBack = onBack)

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) controller.sendImage(peerId, uri)
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) controller.sendFile(peerId, uri, queryDisplayName(context, uri))
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (recorder.start()) {
                recordSeconds = 0
                recording = true
            } else {
                Toast.makeText(context, "Nie można rozpocząć nagrywania", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Brak zgody na mikrofon", Toast.LENGTH_SHORT).show()
        }
    }

    fun startRecording() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (recorder.start()) {
                recordSeconds = 0
                recording = true
            } else {
                Toast.makeText(context, "Nie można rozpocząć nagrywania", Toast.LENGTH_SHORT).show()
            }
        } else {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun stopRecording(send: Boolean) {
        recording = false
        if (send) {
            val res = recorder.stop()
            if (res == null) {
                Toast.makeText(context, "Nie udało się nagrać wiadomości", Toast.LENGTH_SHORT).show()
            } else if (res.second < 600) {
                runCatching { res.first.delete() }
                Toast.makeText(context, "Nagranie jest za krótkie", Toast.LENGTH_SHORT).show()
            } else {
                controller.sendVoice(peerId, res.first, res.second)
            }
        } else {
            recorder.cancel()
        }
    }

    LaunchedEffect(recording) {
        if (recording) {
            val start = System.currentTimeMillis()
            while (recording) {
                recordSeconds = ((System.currentTimeMillis() - start) / 1000).toInt()
                delay(200)
            }
        }
    }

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
        onDispose {
            controller.notifyTyping(peerId, false)
            recorder.cancel()
        }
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
                androidx.compose.animation.AnimatedVisibility(
                    visible = messageCount == 0,
                    enter = fadeIn(tween(300)) + scaleIn(
                        initialScale = 0.92f,
                        animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f),
                    ),
                    exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180)),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(CircleShape)
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        listOf(colors.primaryContainer, colors.tertiaryContainer),
                                    ),
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            M3Icon(
                                imageVector = AppIcons.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(34.dp),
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
                            text = "Pisz, wysyłaj zdjęcia, pliki i głosówki — prosto i prywatnie.",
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
                            Box(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(220),
                                    fadeOutSpec = tween(140),
                                    placementSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
                                ),
                            ) {
                                TypingBubble(cornerScale = settings.cornerScale)
                            }
                        }
                    }
                    items(chat.messages.asReversed(), key = { it.id }) { msg ->
                        Box(
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(260),
                                fadeOutSpec = tween(160),
                                placementSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
                            ),
                        ) {
                            MessageBubble(
                                msg = msg,
                                style = settings.bubbleStyle,
                                cornerScale = settings.cornerScale,
                                use24h = settings.time24h,
                                mediaFile = controller.mediaFileFor(msg),
                                context = context,
                            )
                        }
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
                AnimatedVisibility(
                    visible = showEmoji,
                    enter = expandVertically(animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f)) + fadeIn(tween(200)),
                    exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(tween(140)),
                ) {
                    EmojiPanel(onPick = { emoji ->
                        draft = draft + emoji
                        controller.notifyTyping(peerId, true)
                    })
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    BarIconButton(
                        icon = AppIcons.Emoji,
                        contentDescription = "Emoji",
                        tint = if (showEmoji) colors.primary else colors.onSurfaceVariant,
                        background = if (showEmoji) colors.primaryContainer else Color.Transparent,
                        onClick = { showEmoji = !showEmoji },
                    )
                    Spacer(Modifier.width(4.dp))
                    if (recording) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(25.dp))
                                .background(colors.surfaceContainerHigh)
                                .border(1.dp, colors.error.copy(alpha = 0.35f), RoundedCornerShape(25.dp))
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .graphicsLayer {
                                        scaleX = 0.75f + 0.45f * pulse
                                        scaleY = 0.75f + 0.45f * pulse
                                        alpha = pulse
                                    }
                                    .clip(CircleShape)
                                    .background(colors.error),
                            )
                            Spacer(Modifier.width(10.dp))
                            AppText(
                                text = "Nagrywanie... %d:%02d".format(recordSeconds / 60, recordSeconds % 60),
                                style = AppTextStyle.BODY,
                                color = colors.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            AppText(
                                text = "Anuluj",
                                style = AppTextStyle.CAPTION,
                                color = colors.error,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { stopRecording(false) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        BarIconButton(
                            icon = AppIcons.Send,
                            contentDescription = "Wyślij głosówkę",
                            tint = colors.onPrimary,
                            background = colors.primary,
                            size = 50.dp,
                            elevated = true,
                            onClick = { stopRecording(true) },
                        )
                    } else {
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
                        Spacer(Modifier.width(6.dp))
                        val canSend = draft.isNotBlank()
                        AnimatedContent(
                            targetState = canSend,
                            transitionSpec = {
                                (fadeIn(tween(180)) + scaleIn(
                                    initialScale = 0.7f,
                                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
                                )) togetherWith
                                    (fadeOut(tween(110)) + scaleOut(targetScale = 0.7f, animationSpec = tween(130)))
                            },
                            modifier = Modifier.animateContentSize(
                                animationSpec = spring(dampingRatio = 0.8f, stiffness = 450f),
                            ),
                            label = "inputActions",
                        ) { sendable ->
                            if (sendable) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    BarIconButton(
                                        icon = AppIcons.Send,
                                        contentDescription = "Wyślij",
                                        tint = colors.onPrimary,
                                        background = colors.primary,
                                        size = 50.dp,
                                        elevated = true,
                                        onClick = { send() },
                                    )
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    BarIconButton(
                                        icon = AppIcons.Attach,
                                        contentDescription = "Załącznik",
                                        tint = colors.onSurfaceVariant,
                                        background = colors.surfaceContainerHigh,
                                        size = 46.dp,
                                        onClick = { showAttach = true },
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    BarIconButton(
                                        icon = AppIcons.Mic,
                                        contentDescription = "Nagraj głosówkę",
                                        tint = colors.onPrimary,
                                        background = colors.primary,
                                        size = 46.dp,
                                        elevated = true,
                                        onClick = { startRecording() },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    DsDialog(
        show = showAttach,
        title = "Wyślij",
        text = "Co chcesz wysłać? Głosówka nagrywa się od razu w aplikacji.",
        confirmText = "Anuluj",
        onConfirm = { showAttach = false },
        onDismiss = { showAttach = false },
        extraContent = {
            Spacer(Modifier.height(8.dp))
            DsButton(
                text = "Zdjęcie z galerii",
                onClick = {
                    showAttach = false
                    imagePicker.launch("image/*")
                },
                modifier = Modifier.fillMaxWidth(),
                style = DsButtonStyle.TONAL,
                icon = AppIcons.Image,
            )
            Spacer(Modifier.height(8.dp))
            DsButton(
                text = "Głosówka — nagraj teraz",
                onClick = {
                    showAttach = false
                    startRecording()
                },
                modifier = Modifier.fillMaxWidth(),
                style = DsButtonStyle.TONAL,
                icon = AppIcons.Mic,
            )
            Spacer(Modifier.height(8.dp))
            DsButton(
                text = "Plik",
                onClick = {
                    showAttach = false
                    filePicker.launch("*/*")
                },
                modifier = Modifier.fillMaxWidth(),
                style = DsButtonStyle.TONAL,
                icon = AppIcons.File,
            )
        },
    )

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
private fun BarIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    background: Color,
    size: Dp = 42.dp,
    elevated: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, 0.88f)
    val bg by animateColorAsState(
        targetValue = background,
        animationSpec = tween(220),
        label = "barBg",
    )
    Box(
        modifier = Modifier
            .size(size)
            .then(
                if (elevated) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = colors.primary.copy(alpha = 0.35f),
                        spotColor = colors.primary.copy(alpha = 0.45f),
                    )
                } else {
                    Modifier
                },
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bg)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        M3Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(size * 0.5f),
            tint = tint,
        )
    }
}

private val EmojiList = listOf(
    "😀", "😁", "😂", "🤣", "😊", "😇", "🙂", "😉",
    "😍", "🥰", "😘", "😋", "😎", "🤩", "🥳", "😏",
    "😒", "😞", "😔", "😢", "😭", "😤", "😡", "🤯",
    "😱", "😳", "🤔", "🤭", "🤫", "😴", "🤤", "😷",
    "🤒", "🤕", "🥶", "🥵", "😈", "👻", "💀", "🤖",
    "🎃", "😺", "👍", "👎", "👌", "✌️", "🤞", "🤝",
    "🙏", "👏", "🙌", "💪", "✋", "👋", "🖐️", "🫶",
    "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
    "💔", "💕", "💯", "🔥", "✨", "🎉", "🎁", "🎂",
    "🌹", "🌸", "🌺", "🌞", "🌙", "⭐", "🍕", "🍔",
    "🍟", "🍩", "☕", "🍺", "🎵", "⚽", "🏀", "🚗",
    "✈️", "🏠", "💤", "✅", "❌", "❗", "❓", "😜",
)

@Composable
private fun EmojiPanel(onPick: (String) -> Unit) {
    val colors = AppTheme.colors
    LazyVerticalGrid(
        columns = GridCells.Fixed(8),
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .background(colors.surfaceContainer),
    ) {
        gridItems(EmojiList) { emoji ->
            Box(
                modifier = Modifier
                    .height(44.dp)
                    .clickable { onPick(emoji) },
                contentAlignment = Alignment.Center,
            ) {
                M3Text(text = emoji, fontSize = 24.sp)
            }
        }
    }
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
    mediaFile: File?,
    context: Context,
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
                .then(
                    if (msg.fromMe) {
                        Modifier.shadow(
                            elevation = 6.dp,
                            shape = shape,
                            ambientColor = colors.primary.copy(alpha = 0.30f),
                            spotColor = colors.primary.copy(alpha = 0.38f),
                        )
                    } else {
                        Modifier
                    },
                )
                .clip(shape)
                .then(
                    if (msg.fromMe) {
                        Modifier.background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(colors.primary, lerp(colors.primary, colors.secondary, 0.38f)),
                            ),
                        )
                    } else {
                        Modifier
                            .background(bg)
                            .border(1.dp, colors.outlineVariant.copy(alpha = 0.35f), shape)
                    },
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            when (msg.kind) {
                MessageKind.TEXT -> AppText(
                    text = msg.text,
                    style = AppTextStyle.BODY,
                    color = fg,
                )
                MessageKind.IMAGE -> ImageMessage(
                    file = mediaFile,
                    width = (maxBubbleWidth - 28.dp).coerceAtLeast(120.dp),
                    metaColor = metaColor,
                )
                MessageKind.VOICE -> VoiceMessage(
                    msg = msg,
                    file = mediaFile,
                    fg = fg,
                    metaColor = metaColor,
                )
                MessageKind.FILE -> FileMessage(
                    msg = msg,
                    file = mediaFile,
                    fg = fg,
                    metaColor = metaColor,
                    context = context,
                )
            }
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
private fun ImageMessage(file: File?, width: Dp, metaColor: Color) {
    var full by remember { mutableStateOf(false) }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, file?.absolutePath) {
        value = if (file == null) null else withContext(Dispatchers.IO) { decodeScaled(file, 900) }
    }
    val bmp = bitmap
    if (bmp != null) {
        val ratio = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
        Image(
            bitmap = bmp,
            contentDescription = "Zdjęcie",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(width.coerceAtMost(240.dp))
                .heightIn(max = 300.dp)
                .aspectRatio(ratio, matchHeightConstraintsFirst = ratio < 1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable { full = true },
        )
        if (full) {
            Dialog(
                onDismissRequest = { full = false },
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .clickable { full = false },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    } else if (file == null) {
        AppText(
            text = "Nie można wczytać zdjęcia",
            style = AppTextStyle.CAPTION,
            color = metaColor,
        )
    } else {
        Box(
            modifier = Modifier
                .width(180.dp)
                .height(120.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            DsLoading(size = 24.dp)
        }
    }
}

private fun decodeScaled(file: File, maxDim: Int): ImageBitmap? {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            null
        } else {
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxDim || bounds.outHeight / (sample * 2) >= maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
        }
    }.getOrNull()
}

@Composable
private fun VoiceMessage(msg: ChatMessage, file: File?, fg: Color, metaColor: Color) {
    var playing by remember { mutableStateOf(false) }
    var position by remember { mutableIntStateOf(0) }
    val playerRef = remember { arrayOfNulls<MediaPlayer>(1) }
    val total = msg.durationMs.coerceAtLeast(1L)

    DisposableEffect(Unit) {
        onDispose { runCatching { playerRef[0]?.release() } }
    }
    LaunchedEffect(playing) {
        while (playing) {
            val p = playerRef[0]
            if (p != null) position = runCatching { p.currentPosition }.getOrDefault(0)
            delay(100)
        }
    }

    fun toggle() {
        if (file == null) return
        if (playing) {
            runCatching { playerRef[0]?.pause() }
            playing = false
            return
        }
        runCatching {
            var p = playerRef[0]
            if (p == null) {
                p = MediaPlayer()
                p.setDataSource(file.absolutePath)
                p.prepare()
                p.setOnCompletionListener {
                    playing = false
                    position = 0
                    runCatching { it.seekTo(0) }
                }
                playerRef[0] = p
            }
            p.start()
            playing = true
        }.onFailure {
            playing = false
            position = 0
        }
    }

    val progress = if (msg.durationMs > 0 && (playing || position > 0)) {
        (position.toFloat() / total).coerceIn(0f, 1f)
    } else 0f

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.width(210.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(fg.copy(alpha = 0.18f))
                .clickable(enabled = file != null) { toggle() },
            contentAlignment = Alignment.Center,
        ) {
            M3Icon(
                imageVector = if (playing) AppIcons.Pause else AppIcons.Play,
                contentDescription = if (playing) "Pauza" else "Odtwórz",
                modifier = Modifier.size(20.dp),
                tint = fg,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            VoiceWave(
                progress = progress,
                playing = playing,
                color = fg,
                modifier = Modifier.fillMaxWidth().height(22.dp),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                val shownMs = if (playing || position > 0) position.toLong() else msg.durationMs
                M3Text(
                    text = formatDuration(shownMs),
                    color = metaColor,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.weight(1f))
                if (file == null) {
                    M3Text(text = "brak pliku", color = metaColor, fontSize = 11.sp)
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60, totalSec % 60)
}

@Composable
private fun VoiceWave(progress: Float, playing: Boolean, color: Color, modifier: Modifier) {
    val phase = if (playing) {
        val transition = rememberInfiniteTransition(label = "wave")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
            label = "wavePhase",
        )
        p
    } else {
        0f
    }
    Canvas(modifier) {
        val bars = 24
        val gap = 2.dp.toPx()
        val barW = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(1.5f)
        for (i in 0 until bars) {
            val t = i / (bars - 1f)
            val base = 0.28f + 0.72f * abs(sin((i + 1) * 1.7f))
            val live = if (playing) {
                (base * (0.72f + 0.28f * abs(sin(phase + i * 0.85f)))).coerceIn(0.16f, 1f)
            } else {
                base
            }
            val h = live * size.height
            val x = i * (barW + gap)
            val alpha = if (t <= progress) 1f else 0.35f
            drawRoundRect(
                color = color.copy(alpha = alpha),
                topLeft = Offset(x, (size.height - h) / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f),
            )
        }
    }
}

@Composable
private fun FileMessage(msg: ChatMessage, file: File?, fg: Color, metaColor: Color, context: Context) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .widthIn(max = 220.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = file != null) {
                if (file != null) openFile(context, file, msg.mime)
            }
            .padding(vertical = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(fg.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            M3Icon(
                imageVector = AppIcons.File,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = fg,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f, fill = false)) {
            AppText(
                text = msg.fileName.ifEmpty { "Plik" },
                style = AppTextStyle.BODY,
                color = fg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            M3Text(
                text = if (file == null) "brak pliku" else formatSize(msg.size) + " • dotknij, aby otworzyć",
                color = metaColor,
                fontSize = 11.sp,
            )
        }
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    bytes >= 1024 -> "%d KB".format(bytes / 1024)
    else -> "$bytes B"
}

private fun openFile(context: Context, file: File, mime: String) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, null).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        context.startActivity(chooser)
    }.onFailure {
        Toast.makeText(context, "Brak aplikacji do otwarcia pliku", Toast.LENGTH_SHORT).show()
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = c.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
    }
    return "plik"
}

@Composable
private fun StatusIcon(status: MessageStatus, metaColor: Color, colors: AppColors) {
    val (icon, desc, iconSize) = when (status) {
        MessageStatus.SENDING -> Triple(AppIcons.Check, "Wysyłanie", 15.dp)
        MessageStatus.SENT -> Triple(AppIcons.Check, "Wysłano", 15.dp)
        MessageStatus.DELIVERED -> Triple(AppIcons.DoneAll, "Dostarczono", 16.dp)
        MessageStatus.READ -> Triple(AppIcons.DoneAll, "Przeczytano", 16.dp)
        MessageStatus.FAILED -> Triple(AppIcons.Close, "Nie wysłano", 15.dp)
    }
    val tint by animateColorAsState(
        targetValue = when (status) {
            MessageStatus.READ -> colors.onPrimary
            MessageStatus.FAILED -> colors.error
            MessageStatus.SENDING -> metaColor.copy(alpha = 0.45f)
            else -> metaColor
        },
        animationSpec = tween(220),
        label = "statusTint",
    )
    val scale by animateFloatAsState(
        targetValue = if (status == MessageStatus.READ) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "statusScale",
    )
    M3Icon(
        imageVector = icon,
        contentDescription = desc,
        modifier = Modifier
            .size(iconSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        tint = tint,
    )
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
                .border(1.dp, colors.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape((18f * cornerScale).dp))
                .padding(horizontal = 15.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) { index ->
                val bounce by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 420, delayMillis = index * 140, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "dot$index",
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .graphicsLayer {
                            translationY = -2.8.dp.toPx() * bounce
                            alpha = 0.35f + 0.65f * bounce
                        }
                        .clip(CircleShape)
                        .background(colors.onSurfaceVariant),
                )
            }
        }
    }
}
