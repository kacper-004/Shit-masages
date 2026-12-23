package com.blisko.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.blisko.app.data.AuthMethod
import com.blisko.app.ui.components.Avatar
import com.blisko.app.ui.components.AvatarPalette
import com.blisko.app.ui.components.BlurredBlobs
import com.blisko.app.ui.components.ColorChoice
import com.blisko.app.ui.design.AppText
import com.blisko.app.ui.design.AppTextStyle
import com.blisko.app.ui.design.DsButton
import com.blisko.app.ui.design.DsCard
import com.blisko.app.ui.design.DsSegmented
import com.blisko.app.ui.design.DsTextField
import com.blisko.app.ui.theme.AppIcons
import com.blisko.app.ui.theme.AppTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onRegister: (name: String, method: AuthMethod, identifier: String, status: String, avatarColor: Int) -> Unit,
) {
    val colors = AppTheme.colors
    var method by rememberSaveable { mutableStateOf(AuthMethod.PHONE) }
    var identifier by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf("") }
    var avatar by rememberSaveable { mutableStateOf(0) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val scroll = rememberScrollState()
    val focusManager = LocalFocusManager.current

    fun validate(): String? {
        val id = identifier.trim()
        if (name.trim().length < 2) return "Podaj imię lub pseudonim (min. 2 znaki)"
        return if (method == AuthMethod.PHONE) {
            val digits = id.filter { it.isDigit() }
            if (digits.length < 9) "Numer telefonu powinien mieć co najmniej 9 cyfr" else null
        } else {
            if (!Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(id)) "Podaj poprawny adres e-mail" else null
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
                        .size(58.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(Brush.linearGradient(listOf(colors.primary, colors.tertiary))),
                    contentAlignment = Alignment.Center,
                ) {
                    M3Icon(
                        imageVector = AppIcons.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                        tint = colors.onPrimary,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    AppText(text = "Blisko", style = AppTextStyle.DISPLAY)
                    AppText(
                        text = "Prywatna rozmównica w Twoim Wi-Fi",
                        style = AppTextStyle.SUBTITLE,
                        color = colors.onBackgroundVariant,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FeatureChip(AppIcons.Wifi, "Lokalne Wi-Fi")
                FeatureChip(AppIcons.Lock, "Bez chmury")
                FeatureChip(AppIcons.Bolt, "Na żywo")
            }

            Spacer(Modifier.height(20.dp))

            DsCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp),
            ) {
                AppText(text = "Utwórz konto", style = AppTextStyle.TITLE)
                AppText(
                    text = "Konto powstaje tylko na tym urządzeniu — nic nie trafia do internetu.",
                    style = AppTextStyle.SUBTITLE,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )

                Spacer(Modifier.height(16.dp))
                DsSegmented(
                    options = listOf("Telefon", "E-mail"),
                    selectedIndex = if (method == AuthMethod.PHONE) 0 else 1,
                    onSelect = {
                        method = if (it == 0) AuthMethod.PHONE else AuthMethod.EMAIL
                        error = null
                    },
                )

                Spacer(Modifier.height(14.dp))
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
                    value = name,
                    onValueChange = { name = it; error = null },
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
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                )

                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(name = name.ifBlank { "?" }, colorIndex = avatar, size = 54.dp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        AppText(text = "Twój awatar", style = AppTextStyle.LABEL)
                        AppText(
                            text = "Wybierz kolor tła — inicjały ustawią się same",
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

                val err = error
                if (err != null) {
                    AppText(
                        text = err,
                        style = AppTextStyle.CAPTION,
                        color = colors.error,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                Spacer(Modifier.height(18.dp))
                DsButton(
                    text = "Utwórz konto",
                    onClick = {
                        val problem = validate()
                        if (problem != null) {
                            error = problem
                        } else {
                            focusManager.clearFocus()
                            onRegister(name.trim(), method, identifier.trim(), status.trim(), avatar)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    icon = AppIcons.Check,
                )
            }

            Spacer(Modifier.height(16.dp))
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
                    text = "Dane zostają na urządzeniu. Konto możesz usunąć w każdej chwili w Ustawieniach.",
                    style = AppTextStyle.CAPTION,
                    color = colors.onBackgroundVariant,
                )
            }
            Spacer(Modifier.height(20.dp))
            AppText(
                text = "Blisko 1.0 • rozmowy bezpośrednio między urządzeniami",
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
