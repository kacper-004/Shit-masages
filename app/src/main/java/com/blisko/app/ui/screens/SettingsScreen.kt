package com.blisko.app.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.blisko.app.AppController
import com.blisko.app.BuildConfig
import com.blisko.app.data.AppSettings
import com.blisko.app.data.AuthMethod
import com.blisko.app.data.BubbleStyle
import com.blisko.app.data.DesignSystem
import com.blisko.app.data.NetState
import com.blisko.app.data.PaletteId
import com.blisko.app.data.ThemeMode
import com.blisko.app.data.UserProfile
import com.blisko.app.net.Wire
import com.blisko.app.ui.components.Avatar
import com.blisko.app.ui.components.AvatarPalette
import com.blisko.app.ui.components.ColorChoice
import com.blisko.app.ui.components.RowDivider
import com.blisko.app.ui.components.ScreenHeader
import com.blisko.app.ui.components.ServerPickerList
import com.blisko.app.ui.components.SettingClickRow
import com.blisko.app.ui.components.SettingRow
import com.blisko.app.ui.components.SettingSwitchRow
import com.blisko.app.ui.components.SettingsSection
import com.blisko.app.ui.design.AppText
import com.blisko.app.ui.design.AppTextStyle
import com.blisko.app.ui.design.DsCard
import com.blisko.app.ui.design.DsDialog
import com.blisko.app.ui.design.DsIconButton
import com.blisko.app.ui.design.DsLoading
import com.blisko.app.ui.design.DsSegmented
import com.blisko.app.ui.design.DsSlider
import com.blisko.app.ui.design.DsTextField
import com.blisko.app.ui.theme.AppColors
import com.blisko.app.ui.theme.AppIcons
import com.blisko.app.ui.theme.AppTheme
import kotlinx.coroutines.launch
import kotlin.math.round
import kotlin.math.roundToInt

private fun roundToStep(v: Float, step: Float): Float = (round(v / step) * step)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    controller: AppController,
    profile: UserProfile?,
    settings: AppSettings,
    net: NetState,
) {
    val colors = AppTheme.colors
    var showEditProfile by remember { mutableStateOf(false) }
    var showLogout by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var showServerConfig by remember { mutableStateOf(false) }
    val canDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 116.dp),
    ) {
        item {
            ScreenHeader(title = "Ustawienia", subtitle = "Dopasuj Vmeseges do siebie")
        }

        if (profile != null) {
            item {
                DsCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(name = profile.name, colorIndex = profile.avatarColor, size = 54.dp, imageData = profile.avatarData)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            AppText(
                                text = profile.name,
                                style = AppTextStyle.TITLE,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            AppText(
                                text = (if (profile.method == AuthMethod.PHONE) "Telefon • " else "E-mail • ") + profile.identifier,
                                style = AppTextStyle.CAPTION,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (profile.status.isNotBlank()) {
                                AppText(
                                    text = profile.status,
                                    style = AppTextStyle.CAPTION,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        DsIconButton(
                            onClick = { showEditProfile = true },
                            icon = AppIcons.Edit,
                            contentDescription = "Edytuj profil",
                            background = colors.primaryContainer,
                            tint = colors.onPrimaryContainer,
                            size = 42.dp,
                        )
                    }
                }
            }
        }

        // ---------- Wygląd ----------
        item {
            Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                SettingsSection(title = "Wygląd") {
                    AppText(
                        text = "System designu",
                        style = AppTextStyle.BODY,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DesignSystem.entries.forEach { ds ->
                            DesignCard(
                                system = ds,
                                colors = colors,
                                selected = settings.design == ds,
                                onClick = { controller.updateSettings { it.copy(design = ds) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    RowDivider()
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        AppText(text = "Motyw", style = AppTextStyle.BODY, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(8.dp))
                        DsSegmented(
                            options = ThemeMode.entries.map { it.label },
                            selectedIndex = settings.themeMode.ordinal,
                            onSelect = { index ->
                                controller.updateSettings { it.copy(themeMode = ThemeMode.entries[index]) }
                            },
                        )
                    }
                    RowDivider()
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        AppText(text = "Paleta kolorów", style = AppTextStyle.BODY, fontWeight = FontWeight.Medium)
                        AppText(
                            text = if (settings.dynamicColor) "Paleta zastępcza, gdy dynamiczne kolory są niedostępne"
                            else "Kolor bazowy, z którego powstaje cały motyw",
                            style = AppTextStyle.CAPTION,
                            color = colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                            items(PaletteId.entries) { palette ->
                                PaletteSwatch(
                                    palette = palette,
                                    selected = settings.palette == palette,
                                    onClick = { controller.updateSettings { it.copy(palette = palette) } },
                                )
                            }
                        }
                    }
                    RowDivider()
                    SettingSwitchRow(
                        title = "Dynamiczne kolory",
                        subtitle = if (canDynamic) "Kolory z tapety (Material You / Monet)"
                        else "Wymaga Androida 12 lub nowszego",
                        checked = settings.dynamicColor && canDynamic,
                        enabled = canDynamic,
                        onCheckedChange = { on -> controller.updateSettings { it.copy(dynamicColor = on) } },
                    )
                    RowDivider()
                    SettingSwitchRow(
                        title = "Czarny AMOLED",
                        subtitle = "Czysta czerń tła w ciemnym motywie",
                        checked = settings.amoledBlack,
                        onCheckedChange = { on -> controller.updateSettings { it.copy(amoledBlack = on) } },
                    )
                    RowDivider()
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                AppText(text = "Rozmiar czcionki", style = AppTextStyle.BODY, fontWeight = FontWeight.Medium)
                                AppText(
                                    text = "Skaluje tekst w całej aplikacji",
                                    style = AppTextStyle.CAPTION,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            AppText(
                                text = "${(settings.fontScale * 100).roundToInt()}%",
                                style = AppTextStyle.LABEL,
                                color = colors.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        DsSlider(
                            value = settings.fontScale,
                            onValueChange = { v ->
                                controller.updateSettings {
                                    it.copy(fontScale = roundToStep(v, 0.05f).coerceIn(0.85f, 1.30f))
                                }
                            },
                            valueRange = 0.85f..1.30f,
                            steps = 8,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    RowDivider()
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                AppText(text = "Zaokrąglenie rogów", style = AppTextStyle.BODY, fontWeight = FontWeight.Medium)
                                AppText(
                                    text = "Kształt kart, przycisków i pól",
                                    style = AppTextStyle.CAPTION,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            AppText(
                                text = "${(settings.cornerScale * 100).roundToInt()}%",
                                style = AppTextStyle.LABEL,
                                color = colors.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        DsSlider(
                            value = settings.cornerScale,
                            onValueChange = { v ->
                                controller.updateSettings {
                                    it.copy(cornerScale = roundToStep(v, 0.05f).coerceIn(0.6f, 1.4f))
                                }
                            },
                            valueRange = 0.6f..1.4f,
                            steps = 15,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    RowDivider()
                    SettingSwitchRow(
                        title = "Animacje",
                        subtitle = "Sprężyste przejścia i ruch Material Expressive",
                        checked = settings.animations,
                        onCheckedChange = { on -> controller.updateSettings { it.copy(animations = on) } },
                    )
                }
            }
        }

        // ---------- Czat ----------
        item {
            Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                SettingsSection(title = "Czat") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        AppText(text = "Styl bąbelków", style = AppTextStyle.BODY, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(8.dp))
                        DsSegmented(
                            options = BubbleStyle.entries.map { it.label },
                            selectedIndex = settings.bubbleStyle.ordinal,
                            onSelect = { index ->
                                controller.updateSettings { it.copy(bubbleStyle = BubbleStyle.entries[index]) }
                            },
                        )
                    }
                    RowDivider()
                    SettingSwitchRow(
                        title = "Tapeta czatu",
                        subtitle = "Delikatny wzór w tle rozmowy",
                        checked = settings.chatWallpaper,
                        onCheckedChange = { on -> controller.updateSettings { it.copy(chatWallpaper = on) } },
                    )
                    RowDivider()
                    SettingSwitchRow(
                        title = "Kompaktowa lista czatów",
                        subtitle = "Mniejsza wysokość wierszy na liście",
                        checked = settings.compactChats,
                        onCheckedChange = { on -> controller.updateSettings { it.copy(compactChats = on) } },
                    )
                    RowDivider()
                    SettingSwitchRow(
                        title = "Format 24-godzinny",
                        subtitle = "Godziny jak 14:30 zamiast 2:30 PM",
                        checked = settings.time24h,
                        onCheckedChange = { on -> controller.updateSettings { it.copy(time24h = on) } },
                    )
                    RowDivider()
                    SettingSwitchRow(
                        title = "Wskaźnik pisania",
                        subtitle = "Pokazuj i wysyłaj „pisze...”",
                        checked = settings.typingIndicator,
                        onCheckedChange = { on -> controller.updateSettings { it.copy(typingIndicator = on) } },
                    )
                    RowDivider()
                    SettingSwitchRow(
                        title = "Potwierdzenia odczytu",
                        subtitle = "Ptaszki zmieniają się po przeczytaniu wiadomości",
                        checked = settings.readReceipts,
                        onCheckedChange = { on -> controller.updateSettings { it.copy(readReceipts = on) } },
                    )
                    RowDivider()
                    SettingSwitchRow(
                        title = "Wysyłaj Enterem",
                        subtitle = "Klawisz wysyłania od razu wysyła wiadomość",
                        checked = settings.sendOnEnter,
                        onCheckedChange = { on -> controller.updateSettings { it.copy(sendOnEnter = on) } },
                    )
                    RowDivider()
                    SettingSwitchRow(
                        title = "Odznaki nieprzeczytanych",
                        subtitle = "Liczba na rozmowie i zakładce Czaty",
                        checked = settings.showUnreadBadge,
                        onCheckedChange = { on -> controller.updateSettings { it.copy(showUnreadBadge = on) } },
                    )
                }
            }
        }

        // ---------- Powiadomienia ----------
        item {
            Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                SettingsSection(title = "Powiadomienia") {
                    SettingSwitchRow(
                        title = "Dźwięk nowej wiadomości",
                        subtitle = "Krótki sygnał przy odbiorze",
                        checked = settings.sounds,
                        onCheckedChange = { on -> controller.updateSettings { it.copy(sounds = on) } },
                    )
                    RowDivider()
                    SettingSwitchRow(
                        title = "Wibracja",
                        subtitle = "Delikatne wibrowanie przy odbiorze",
                        checked = settings.vibration,
                        onCheckedChange = { on -> controller.updateSettings { it.copy(vibration = on) } },
                    )
                }
            }
        }

        // ---------- Sieć ----------
        item {
            Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                SettingsSection(title = "Sieć") {
                    SettingClickRow(
                        title = "Serwer",
                        subtitle = when {
                            settings.serverAuto -> "Automatycznie — najbliższy węzeł" +
                                (net.activeEndpointName.takeIf { it.isNotEmpty() }?.let { " ($it)" } ?: "")
                            settings.serverHost.isBlank() -> "Nie ustawiono — dotknij, aby skonfigurować"
                            else -> "${settings.serverHost}:${settings.serverPort}"
                        },
                        leadingIcon = AppIcons.Bolt,
                        onClick = { showServerConfig = true },
                    )
                    RowDivider()
                    SettingRow(
                        title = "Status połączenia",
                        subtitle = when {
                            net.linkConnected -> buildString {
                                append("Połączono")
                                if (net.activeEndpointName.isNotEmpty()) append(" • ${net.activeEndpointName}")
                                if (net.activeLatencyMs >= 0) append(" • ${net.activeLatencyMs} ms")
                            }
                            net.linkError != null -> net.linkError
                            else -> "Łączenie..."
                        },
                        leadingIcon = AppIcons.Info,
                    )
                    RowDivider()
                    SettingRow(
                        title = "Hasło serwera",
                        subtitle = if (settings.serverPassword.isBlank()) "Brak" else "Ustawione",
                        leadingIcon = AppIcons.Lock,
                    )
                }
            }
        }

        // ---------- Konto ----------
        item {
            Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                SettingsSection(title = "Konto") {
                    SettingClickRow(
                        title = "Edytuj profil",
                        subtitle = "Imię, status, zdjęcie i kolor awatara",
                        leadingIcon = AppIcons.Person,
                        onClick = { showEditProfile = true },
                    )
                    RowDivider()
                    SettingClickRow(
                        title = "Wyloguj się",
                        subtitle = "Usuwa profil i historię z tego urządzenia (konto zostaje na serwerze)",
                        leadingIcon = AppIcons.Logout,
                        titleColor = colors.error,
                        onClick = { showLogout = true },
                    )
                }
            }
        }

        // ---------- O aplikacji ----------
        item {
            Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                SettingsSection(title = "O aplikacji") {
                    SettingRow(
                        title = "Vmeseges ${BuildConfig.VERSION_NAME}",
                        subtitle = "Komunikator z własnym serwerem — bez reklam",
                        leadingIcon = AppIcons.Chat,
                    )
                    RowDivider()
                    SettingClickRow(
                        title = "Resetuj ustawienia",
                        subtitle = "Przywraca domyślne wartości wyglądu i sieci",
                        leadingIcon = AppIcons.Refresh,
                        onClick = { showReset = true },
                    )
                    RowDivider()
                    SettingRow(
                        title = "Serwer relay",
                        subtitle = "TCP ${Wire.SERVER_PORT} • konta i wiadomości na Twoim serwerze",
                        leadingIcon = AppIcons.Bolt,
                    )
                }
                Spacer(Modifier.height(18.dp))
                AppText(
                    text = "Twój serwer, Twoje rozmowy. Bez chmury, bez reklam.",
                    style = AppTextStyle.CAPTION,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }

    if (showEditProfile && profile != null) {
        EditProfileDialog(
            controller = controller,
            profile = profile,
            onSave = { name, status, avatar, avatarData ->
                controller.updateProfile(name, status, avatar, avatarData)
                showEditProfile = false
            },
            onDismiss = { showEditProfile = false },
        )
    }

    DsDialog(
        show = showLogout,
        title = "Wylogować się?",
        text = "Profil i cała historia rozmów zostaną usunięte z tego urządzenia. Konto na serwerze zostaje — możesz zalogować się ponownie w każdej chwili.",
        confirmText = "Wyloguj",
        dismissText = "Anuluj",
        destructive = true,
        onConfirm = {
            showLogout = false
            controller.logout()
        },
        onDismiss = { showLogout = false },
    )

    DsDialog(
        show = showReset,
        title = "Resetować ustawienia?",
        text = "Wygląd, czaty i sieć wrócą do ustawień domyślnych. Konto i rozmowy zostaną.",
        confirmText = "Resetuj",
        dismissText = "Anuluj",
        destructive = true,
        onConfirm = {
            showReset = false
            controller.resetSettings()
        },
        onDismiss = { showReset = false },
    )

    if (showServerConfig) {
        ServerPickerDialog(
            controller = controller,
            settings = settings,
            onDismiss = { showServerConfig = false },
        )
    }
}

@Composable
private fun ServerPickerDialog(
    controller: AppController,
    settings: AppSettings,
    onDismiss: () -> Unit,
) {
    val endpoints by controller.endpoints.collectAsState()
    val pings by controller.endpointPings.collectAsState()
    val probing by controller.endpointProbing.collectAsState()
    var showCustom by remember { mutableStateOf(!settings.serverAuto && settings.serverEndpointId.isEmpty()) }
    var hostText by rememberSaveable { mutableStateOf(settings.serverHost) }
    var portText by rememberSaveable { mutableStateOf(settings.serverPort.toString()) }
    var passwordText by rememberSaveable { mutableStateOf(settings.serverPassword) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { controller.refreshEndpoints() }

    DsDialog(
        show = true,
        title = "Serwer Vmeseges",
        text = "Wybierz najbliższy węzeł automatycznie lub wskaż konkretny. Wszystkie węzły prowadzą do tego samego konta.",
        confirmText = "Zapisz",
        dismissText = "Anuluj",
        onConfirm = {
            val cleanHost = hostText.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
            val cleanPort = portText.trim().toIntOrNull()
            when {
                showCustom && (cleanHost.isEmpty() || cleanHost.any { it.isWhitespace() }) ->
                    error = "Podaj adres serwera, np. 192.168.1.10"
                showCustom && (cleanPort == null || cleanPort !in 1024..65535) ->
                    error = "Port musi być liczbą z zakresu 1024–65535"
                else -> {
                    controller.updateSettings { s ->
                        if (showCustom) {
                            s.copy(
                                serverAuto = false,
                                serverEndpointId = "",
                                serverHost = cleanHost,
                                serverPort = cleanPort ?: Wire.SERVER_PORT,
                                serverPassword = passwordText,
                            )
                        } else {
                            s.copy(serverPassword = passwordText)
                        }
                    }
                    onDismiss()
                }
            }
        },
        onDismiss = onDismiss,
        extraContent = {
            Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                ServerPickerList(
                    endpoints = endpoints,
                    pings = pings,
                    probing = probing,
                    autoSelected = settings.serverAuto,
                    selectedEndpointId = settings.serverEndpointId,
                    customSelected = showCustom,
                    onSelectAuto = {
                        showCustom = false
                        error = null
                        controller.updateSettings { it.copy(serverAuto = true) }
                        controller.refreshEndpoints()
                    },
                    onSelectEndpoint = { ep ->
                        showCustom = false
                        error = null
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
                        error = null
                        hostText = settings.serverHost
                        portText = settings.serverPort.toString()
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
                            value = hostText,
                            onValueChange = { hostText = it; error = null },
                            placeholder = "Adres serwera, np. 192.168.1.10",
                            leadingIcon = AppIcons.Bolt,
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                        )
                        Spacer(Modifier.height(8.dp))
                        DsTextField(
                            value = portText,
                            onValueChange = { portText = it.filter { ch -> ch.isDigit() }.take(5); error = null },
                            placeholder = "Port (domyślnie ${Wire.SERVER_PORT})",
                            leadingIcon = AppIcons.Wifi,
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                DsTextField(
                    value = passwordText,
                    onValueChange = { passwordText = it; error = null },
                    placeholder = "Hasło serwera (opcjonalnie)",
                    leadingIcon = AppIcons.Lock,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                )
                val err = error
                if (err != null) {
                    AppText(
                        text = err,
                        style = AppTextStyle.CAPTION,
                        color = AppTheme.colors.error,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        },
    )
}

@Composable
private fun PaletteSwatch(
    palette: PaletteId,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 3.dp),
    ) {
        ColorChoice(
            color = Color(palette.seed),
            selected = selected,
            onClick = onClick,
            size = 34.dp,
        )
        AppText(
            text = palette.label,
            style = AppTextStyle.CAPTION,
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else null,
            maxLines = 1,
        )
    }
}

@Composable
private fun DesignCard(
    system: DesignSystem,
    colors: AppColors,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .then(if (selected) Modifier.border(2.dp, colors.primary, shape) else Modifier.border(1.dp, colors.outlineVariant, shape))
            .clickable(onClick = onClick)
            .padding(9.dp),
    ) {
        DesignPreview(system = system, colors = colors)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppText(
                text = if (system == DesignSystem.MATERIAL) "Material 3" else "MIUIX",
                style = AppTextStyle.LABEL,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                M3Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = "Wybrany",
                    modifier = Modifier.size(16.dp),
                    tint = colors.primary,
                )
            }
        }
        AppText(
            text = if (system == DesignSystem.MATERIAL) "Expressive" else "HyperOS",
            style = AppTextStyle.CAPTION,
            color = colors.primary,
            fontWeight = FontWeight.SemiBold,
        )
        AppText(
            text = system.tagline,
            style = AppTextStyle.CAPTION,
            color = colors.onSurfaceVariant,
            maxLines = 2,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun DesignPreview(system: DesignSystem, colors: AppColors) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceContainerHigh)
            .padding(9.dp),
    ) {
        when (system) {
            DesignSystem.MATERIAL -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(colors.primary, colors.tertiary))),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(start = 38.dp, end = 26.dp)
                        .fillMaxWidth()
                        .height(15.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.primaryContainer),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(colors.tertiary),
                )
            }
            DesignSystem.MIUIX -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.primary),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(colors.primary.copy(alpha = 0.85f)),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(colors.primary.copy(alpha = 0.35f)),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
    controller: AppController,
    profile: UserProfile,
    onSave: (String, String, Int, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(profile.name) }
    var status by rememberSaveable { mutableStateOf(profile.status) }
    var avatar by rememberSaveable { mutableStateOf(profile.avatarColor) }
    var avatarData by rememberSaveable { mutableStateOf(profile.avatarData) }
    var busyAvatar by remember { mutableStateOf(false) }
    var avatarError by remember { mutableStateOf<String?>(null) }
    val colors = AppTheme.colors
    val scope = rememberCoroutineScope()

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            busyAvatar = true
            avatarError = null
            scope.launch {
                val data = controller.prepareAvatar(uri)
                busyAvatar = false
                if (data.isNullOrEmpty()) {
                    avatarError = "Nie udało się wczytać zdjęcia"
                } else {
                    avatarData = data
                }
            }
        }
    }

    DsDialog(
        show = true,
        title = "Edytuj profil",
        text = "Imię, status, zdjęcie i kolor awatara.",
        confirmText = "Zapisz",
        dismissText = "Anuluj",
        onConfirm = {
            if (name.trim().length >= 2 && !busyAvatar) onSave(name.trim(), status.trim(), avatar, avatarData)
        },
        onDismiss = onDismiss,
        extraContent = {
            Spacer(Modifier.height(8.dp))
            DsTextField(
                value = name,
                onValueChange = { if (it.length <= 30) name = it },
                placeholder = "Imię lub pseudonim",
                leadingIcon = AppIcons.Person,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            DsTextField(
                value = status,
                onValueChange = { if (it.length <= 60) status = it },
                placeholder = "Status (opcjonalnie)",
                leadingIcon = AppIcons.Edit,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = !busyAvatar) { imagePicker.launch("image/*") },
                    contentAlignment = Alignment.Center,
                ) {
                    Avatar(
                        name = name.ifBlank { "?" },
                        colorIndex = avatar,
                        size = 54.dp,
                        imageData = avatarData,
                    )
                    if (busyAvatar) DsLoading(size = 24.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        AppText(
                            text = if (avatarData.isEmpty()) "Dodaj zdjęcie" else "Zmień zdjęcie",
                            style = AppTextStyle.CAPTION,
                            color = colors.primary,
                            fontWeight = FontWeight.SemiBold,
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
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(enabled = !busyAvatar) { avatarData = "" }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                    }
                    AppText(
                        text = "Zdjęcie z galerii lub kolor tła poniżej",
                        style = AppTextStyle.CAPTION,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            val aerr = avatarError
            if (aerr != null) {
                AppText(
                    text = aerr,
                    style = AppTextStyle.CAPTION,
                    color = colors.error,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                AvatarPalette.forEachIndexed { index, color ->
                    ColorChoice(
                        color = color,
                        selected = avatar == index,
                        onClick = { avatar = index },
                        size = 30.dp,
                    )
                }
            }
            if (name.trim().length < 2) {
                AppText(
                    text = "Imię musi mieć co najmniej 2 znaki",
                    style = AppTextStyle.CAPTION,
                    color = colors.error,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        },
    )
}
