package com.blisko.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.blisko.app.AppController
import com.blisko.app.data.AuthMethod
import com.blisko.app.net.Wire
import com.blisko.app.ui.components.Avatar
import com.blisko.app.ui.components.AvatarPalette
import com.blisko.app.ui.components.BlurredBlobs
import com.blisko.app.ui.components.ColorChoice
import com.blisko.app.ui.components.ServerPickerList
import com.blisko.app.ui.design.AppText
import com.blisko.app.ui.design.AppTextStyle
import com.blisko.app.ui.design.DsButton
import com.blisko.app.ui.design.DsButtonStyle
import com.blisko.app.ui.design.DsCard
import com.blisko.app.ui.design.DsLoading
import com.blisko.app.ui.design.DsSegmented
import com.blisko.app.ui.design.DsTextField
import com.blisko.app.ui.theme.AppIcons
import com.blisko.app.ui.theme.AppTheme
import com.blisko.app.ui.theme.LocalUiConfig
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(controller: AppController) {
    val colors = AppTheme.colors
    val settings by controller.settings.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isRegister by rememberSaveable { mutableStateOf(false) }
    var method by rememberSaveable { mutableStateOf(AuthMethod.PHONE) }
    var identifier by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var password2 by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf("") }
    var avatar by rememberSaveable { mutableStateOf(0) }
    var avatarData by rememberSaveable { mutableStateOf("") }
    var busy by rememberSaveable { mutableStateOf(false) }
    var busyAvatar by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val endpoints by controller.endpoints.collectAsState()
    val pings by controller.endpointPings.collectAsState()
    val probing by controller.endpointProbing.collectAsState()
    var customHost by rememberSaveable { mutableStateOf(settings.serverHost) }
    var customPort by rememberSaveable { mutableStateOf(settings.serverPort.toString()) }
    var customError by rememberSaveable { mutableStateOf<String?>(null) }
    var showCustom by rememberSaveable { mutableStateOf(false) }
    var showServer by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    LaunchedEffect(Unit) {
        if (pings.isEmpty()) controller.refreshEndpoints()
    }
    val animations = LocalUiConfig.current.animations
    val logoFloat: Float
    if (animations) {
        val transition = rememberInfiniteTransition(label = "logo")
        logoFloat = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "logoFloat",
        ).value
    } else {
        logoFloat = 0f
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            busyAvatar = true
            scope.launch {
                val data = controller.prepareAvatar(uri)
                busyAvatar = false
                if (data.isNullOrEmpty()) {
                    error = "Nie udało się wczytać zdjęcia"
                } else {
                    avatarData = data
                    error = null
                }
            }
        }
    }

    fun validate(): String? {
        val id = identifier.trim()
        if (id.isEmpty()) return if (method == AuthMethod.PHONE) "Podaj numer telefonu" else "Podaj adres e-mail"
        val idProblem = if (method == AuthMethod.PHONE) {
            val digits = id.filter { it.isDigit() }
            if (digits.length < 9) "Numer telefonu powinien mieć co najmniej 9 cyfr" else null
        } else {
            if (!Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(id)) "Podaj poprawny adres e-mail" else null
        }
        if (idProblem != null) return idProblem
        if (password.isEmpty()) return "Podaj hasło"
        if (isRegister) {
            if (password.length < 4) return "Hasło musi mieć co najmniej 4 znaki"
            if (password != password2) return "Hasła się różnią"
            if (name.trim().length < 2) return "Podaj imię lub pseudonim (min. 2 znaki)"
        }
        return null
    }

    fun applyCustom(): String? {
        val cleanHost = customHost.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
        val cleanPort = customPort.trim().toIntOrNull()
        return when {
            cleanHost.isEmpty() || cleanHost.any { it.isWhitespace() } ->
                "Podaj adres serwera, np. 192.168.1.10 lub domena"
            cleanPort == null || cleanPort !in 1024..65535 ->
                "Port musi być liczbą z zakresu 1024–65535"
            else -> {
                controller.updateSettings {
                    it.copy(serverAuto = false, serverEndpointId = "", serverHost = cleanHost, serverPort = cleanPort)
                }
                null
            }
        }
    }

    fun submit() {
        if (busy) return
        val problem = validate()
        if (problem != null) {
            error = problem
            return
        }
        val cur = controller.settings.value
        if (!cur.serverAuto && cur.serverEndpointId.isEmpty()) {
            val customProblem = applyCustom()
            if (customProblem != null) {
                showServer = true
                showCustom = true
                customError = customProblem
                error = customProblem
                return
            }
        }
        error = null
        busy = true
        scope.launch {
            val result = if (isRegister) {
                controller.registerAccount(
                    name = name,
                    method = method,
                    identifier = identifier,
                    password = password,
                    status = status,
                    avatarColor = avatar,
                    avatarData = avatarData,
                )
            } else {
                controller.loginAccount(identifier, password)
            }
            busy = false
            if (result != null) error = result
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r1 = size.width * 0.75f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.primary.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.1f, size.height * 0.02f),
                    radius = r1,
                ),
                radius = r1,
                center = Offset(size.width * 0.1f, size.height * 0.02f),
            )
            val r2 = size.width * 0.65f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.tertiary.copy(alpha = 0.2f), Color.Transparent),
                    center = Offset(size.width * 0.95f, size.height * 0.4f),
                    radius = r2,
                ),
                radius = r2,
                center = Offset(size.width * 0.95f, size.height * 0.4f),
            )
        }
        BlurredBlobs(
            modifier = Modifier.fillMaxSize().blur(80.dp),
            intensity = 0.9f,
            colors = colors,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(26.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val s = 1f + 0.03f * logoFloat
                            scaleX = s
                            scaleY = s
                            translationY = -3.dp.toPx() * logoFloat
                        }
                        .shadow(
                            elevation = 14.dp,
                            shape = RoundedCornerShape(19.dp),
                            ambientColor = Color(0xFFE11D48).copy(alpha = 0.45f),
                            spotColor = Color(0xFF8F1236).copy(alpha = 0.6f),
                        )
                        .size(58.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF15090D), Color(0xFF8F1236))))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(19.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    M3Icon(
                        imageVector = AppIcons.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                        tint = Color.White,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    AppText(text = "Vmeseges", style = AppTextStyle.DISPLAY)
                    AppText(
                        text = "Komunikator z własnym serwerem",
                        style = AppTextStyle.SUBTITLE,
                        color = colors.onBackgroundVariant,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FeatureChip(AppIcons.Bolt, "Zdalny serwer")
                FeatureChip(AppIcons.Lock, "Konto z hasłem")
                FeatureChip(AppIcons.Mic, "Głosówki")
            }

            Spacer(Modifier.height(20.dp))

            DsCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp),
            ) {
                DsSegmented(
                    options = listOf("Zaloguj się", "Rejestracja"),
                    selectedIndex = if (isRegister) 1 else 0,
                    onSelect = {
                        isRegister = it == 1
                        error = null
                    },
                )
                AppText(
                    text = if (isRegister) "Utwórz konto na serwerze" else "Zaloguj się na swoje konto",
                    style = AppTextStyle.TITLE,
                    modifier = Modifier.padding(top = 14.dp),
                )
                AppText(
                    text = if (isRegister) "Konto zapisuje się na serwerze — możesz zalogować się z każdego urządzenia."
                    else "Użyj numeru telefonu lub e-maila i hasła ustawionego przy rejestracji.",
                    style = AppTextStyle.SUBTITLE,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )

                Spacer(Modifier.height(14.dp))
                DsSegmented(
                    options = listOf("Telefon", "E-mail"),
                    selectedIndex = if (method == AuthMethod.PHONE) 0 else 1,
                    onSelect = {
                        method = if (it == 0) AuthMethod.PHONE else AuthMethod.EMAIL
                        error = null
                    },
                )

                Spacer(Modifier.height(12.dp))
                DsTextField(
                    value = identifier,
                    onValueChange = { identifier = it; error = null },
                    placeholder = if (method == AuthMethod.PHONE) "Numer telefonu, np. 600 123 456" else "Adres e-mail, np. ty@przyklad.pl",
                    leadingIcon = if (method == AuthMethod.PHONE) AppIcons.Phone else AppIcons.Email,
                    modifier = Modifier.fillMaxWidth(),
                    isError = error != null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (method == AuthMethod.PHONE) KeyboardType.Phone else KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                )

                Spacer(Modifier.height(10.dp))
                DsTextField(
                    value = password,
                    onValueChange = { if (it.length <= 64) { password = it; error = null } },
                    placeholder = "Hasło",
                    leadingIcon = AppIcons.Lock,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = if (isRegister) ImeAction.Next else ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                )

                AnimatedVisibility(
                    visible = isRegister,
                    enter = expandVertically(
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f),
                    ) + fadeIn(tween(240, delayMillis = 60)),
                    exit = shrinkVertically(animationSpec = tween(220)) + fadeOut(tween(140)),
                ) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        DsTextField(
                            value = password2,
                            onValueChange = { if (it.length <= 64) { password2 = it; error = null } },
                            placeholder = "Powtórz hasło",
                            leadingIcon = AppIcons.Lock,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next,
                            ),
                        )

                        Spacer(Modifier.height(10.dp))
                        DsTextField(
                            value = name,
                            onValueChange = { if (it.length <= 30) { name = it; error = null } },
                            placeholder = "Twoje imię lub pseudonim",
                            leadingIcon = AppIcons.Person,
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next,
                            ),
                        )

                        Spacer(Modifier.height(10.dp))
                        DsTextField(
                            value = status,
                            onValueChange = { if (it.length <= 60) status = it },
                            placeholder = "Status (opcjonalnie)",
                            leadingIcon = AppIcons.Edit,
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submit() }),
                        )

                        Spacer(Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.clip(RoundedCornerShape(50)).clickable(enabled = !busyAvatar) {
                                    imagePicker.launch("image/*")
                                },
                                contentAlignment = Alignment.Center,
                            ) {
                                Avatar(
                                    name = name.ifBlank { "?" },
                                    colorIndex = avatar,
                                    size = 58.dp,
                                    imageData = avatarData,
                                )
                                if (busyAvatar) {
                                    DsLoading(size = 26.dp)
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                AppText(text = "Zdjęcie profilowe", style = AppTextStyle.LABEL)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    AppText(
                                        text = "Wybierz z galerii",
                                        style = AppTextStyle.CAPTION,
                                        color = colors.primary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable(enabled = !busyAvatar) { imagePicker.launch("image/*") }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                    )
                                    if (avatarData.isNotEmpty()) {
                                        AppText(
                                            text = "Usuń",
                                            style = AppTextStyle.CAPTION,
                                            color = colors.error,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable(enabled = !busyAvatar) { avatarData = "" }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                AppText(
                                    text = "Albo wybierz kolor tła z inicjałami",
                                    style = AppTextStyle.CAPTION,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                        ) {
                            AvatarPalette.forEachIndexed { index, color ->
                                ColorChoice(
                                    color = color,
                                    selected = avatar == index,
                                    onClick = { avatar = index },
                                    size = 32.dp,
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = error != null,
                    enter = expandVertically(animationSpec = tween(200)) + fadeIn(tween(200)),
                    exit = shrinkVertically(animationSpec = tween(160)) + fadeOut(tween(120)),
                ) {
                    AppText(
                        text = error.orEmpty(),
                        style = AppTextStyle.CAPTION,
                        color = colors.error,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }

                Spacer(Modifier.height(16.dp))
                AnimatedContent(
                    targetState = busy,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(
                            initialScale = 0.82f,
                            animationSpec = spring(dampingRatio = 0.6f, stiffness = 450f),
                        )) togetherWith (fadeOut(tween(120)) + scaleOut(targetScale = 0.82f, animationSpec = tween(140)))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = "authButton",
                ) { isBusy ->
                    if (isBusy) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DsLoading(size = 22.dp)
                            Spacer(Modifier.width(10.dp))
                            AppText(
                                text = if (isRegister) "Tworzenie konta na serwerze..." else "Łączenie z serwerem...",
                                style = AppTextStyle.SUBTITLE,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    } else {
                        DsButton(
                            text = if (isRegister) "Utwórz konto" else "Zaloguj się",
                            onClick = { submit() },
                            modifier = Modifier.fillMaxWidth(),
                            icon = AppIcons.Check,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            val activeEp = endpoints.firstOrNull { it.host == settings.serverHost && it.port == settings.serverPort }
            val serverSummary = when {
                settings.serverAuto -> {
                    val ping = activeEp?.let { pings[it.id] }
                    "Auto — ${activeEp?.name ?: "najbliższy serwer"}" + (ping?.let { " • $it ms" } ?: "")
                }
                activeEp != null -> activeEp.name + (pings[activeEp.id]?.let { " • $it ms" } ?: "")
                else -> "Własny — ${settings.serverHost.ifBlank { "nie ustawiono" }}:${settings.serverPort}"
            }
            DsCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showServer = !showServer },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        M3Icon(
                            imageVector = AppIcons.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = colors.onPrimaryContainer,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        AppText(text = "Serwer", style = AppTextStyle.BODY)
                        AppText(
                            text = serverSummary,
                            style = AppTextStyle.CAPTION,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                    AppText(
                        text = if (showServer) "Ukryj" else "Zmień",
                        style = AppTextStyle.CAPTION,
                        color = colors.primary,
                    )
                }
                AnimatedVisibility(
                    visible = showServer,
                    enter = expandVertically(
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 340f),
                    ) + fadeIn(tween(220)),
                    exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(tween(120)),
                ) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        ServerPickerList(
                            endpoints = endpoints,
                            pings = pings,
                            probing = probing,
                            autoSelected = settings.serverAuto,
                            selectedEndpointId = settings.serverEndpointId,
                            customSelected = !settings.serverAuto && settings.serverEndpointId.isEmpty(),
                            onSelectAuto = {
                                showCustom = false
                                customError = null
                                controller.updateSettings { it.copy(serverAuto = true) }
                                controller.refreshEndpoints()
                            },
                            onSelectEndpoint = { ep ->
                                showCustom = false
                                customError = null
                                controller.updateSettings {
                                    it.copy(
                                        serverAuto = false,
                                        serverEndpointId = ep.id,
                                        serverHost = ep.host,
                                        serverPort = ep.port,
                                    )
                                }
                            },
                            onSelectCustom = {
                                showCustom = true
                                customError = null
                                customHost = settings.serverHost
                                customPort = settings.serverPort.toString()
                            },
                            onRefresh = { controller.refreshEndpoints() },
                        )
                        AnimatedVisibility(
                            visible = showCustom,
                            enter = expandVertically(animationSpec = tween(220)) + fadeIn(tween(200)),
                            exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(tween(120)),
                        ) {
                            Column {
                                Spacer(Modifier.height(8.dp))
                                DsTextField(
                                    value = customHost,
                                    onValueChange = { customHost = it; customError = null },
                                    placeholder = "Adres serwera, np. 192.168.1.10 lub domena",
                                    leadingIcon = AppIcons.Bolt,
                                    modifier = Modifier.fillMaxWidth(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                                )
                                Spacer(Modifier.height(8.dp))
                                DsTextField(
                                    value = customPort,
                                    onValueChange = { customPort = it.filter { ch -> ch.isDigit() }.take(5); customError = null },
                                    placeholder = "Port (domyślnie ${Wire.SERVER_PORT})",
                                    leadingIcon = AppIcons.Wifi,
                                    modifier = Modifier.fillMaxWidth(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                )
                                val cErr = customError
                                if (cErr != null) {
                                    AppText(
                                        text = cErr,
                                        style = AppTextStyle.CAPTION,
                                        color = colors.error,
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                DsButton(
                                    text = "Zastosuj własny serwer",
                                    onClick = { customError = applyCustom() },
                                    modifier = Modifier.fillMaxWidth(),
                                    icon = AppIcons.Check,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        AppText(
                            text = "Wszystkie węzły prowadzą do tego samego konta — pisz z dowolnego miejsca na świecie.",
                            style = AppTextStyle.CAPTION,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                M3Icon(
                    imageVector = AppIcons.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = colors.onBackgroundVariant,
                )
                Spacer(Modifier.width(6.dp))
                AppText(
                    text = "Hasło jest szyfrowane na serwerze. Rozmowy przechodzą przez Twój serwer Vmeseges.",
                    style = AppTextStyle.CAPTION,
                    color = colors.onBackgroundVariant,
                )
            }
            Spacer(Modifier.height(20.dp))
            AppText(
                text = "Vmeseges 1.0",
                style = AppTextStyle.CAPTION,
                color = colors.onBackgroundVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun FeatureChip(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(AppTheme.colors.surfaceContainer)
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        M3Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = AppTheme.colors.primary,
        )
        Spacer(Modifier.width(5.dp))
        AppText(text = text, style = AppTextStyle.CAPTION, color = AppTheme.colors.onSurface)
    }
}
