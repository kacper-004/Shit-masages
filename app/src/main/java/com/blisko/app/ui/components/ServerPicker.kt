package com.blisko.app.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.blisko.app.net.ServerEndpoint
import com.blisko.app.ui.design.AppText
import com.blisko.app.ui.design.AppTextStyle
import com.blisko.app.ui.design.DsLoading
import com.blisko.app.ui.design.rememberPressScale
import com.blisko.app.ui.theme.AppIcons
import com.blisko.app.ui.theme.AppTheme

@Composable
fun ServerPickerList(
    endpoints: List<ServerEndpoint>,
    pings: Map<String, Long?>,
    probing: Boolean,
    autoSelected: Boolean,
    selectedEndpointId: String,
    customSelected: Boolean,
    onSelectAuto: () -> Unit,
    onSelectEndpoint: (ServerEndpoint) -> Unit,
    onSelectCustom: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(
                text = "WĘZŁY SERWERA",
                style = AppTextStyle.CAPTION,
                color = colors.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(enabled = !probing) { onRefresh() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (probing) {
                    DsLoading(size = 14.dp)
                } else {
                    M3Icon(
                        imageVector = AppIcons.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = colors.primary,
                    )
                }
                Spacer(Modifier.width(5.dp))
                AppText(
                    text = if (probing) "Sprawdzam..." else "Odśwież",
                    style = AppTextStyle.CAPTION,
                    color = colors.primary,
                )
            }
        }
        PickerRow(
            title = "Automatycznie (najbliższy)",
            subtitle = "Wybiera najszybszy dostępny węzeł",
            selected = autoSelected,
            badge = null,
            badgeGood = true,
            leadingIcon = AppIcons.Bolt,
            onClick = onSelectAuto,
        )
        endpoints.forEach { ep ->
            val ping = pings[ep.id]
            val known = pings.containsKey(ep.id)
            val badge = when {
                known && ping != null -> "$ping ms"
                known -> "offline"
                probing -> "..."
                else -> null
            }
            PickerRow(
                title = ep.name,
                subtitle = listOfNotNull(ep.region.takeIf { it.isNotBlank() }, "${ep.host}:${ep.port}").joinToString(" • "),
                selected = !autoSelected && selectedEndpointId == ep.id,
                badge = badge,
                badgeGood = ping != null,
                leadingIcon = if (ep.hub) AppIcons.Bolt else AppIcons.Wifi,
                onClick = { onSelectEndpoint(ep) },
            )
        }
        PickerRow(
            title = "Własny serwer",
            subtitle = "Wpisz adres i port ręcznie",
            selected = customSelected,
            badge = null,
            badgeGood = true,
            leadingIcon = AppIcons.Tune,
            onClick = onSelectCustom,
        )
    }
}

@Composable
private fun PickerRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    badge: String?,
    badgeGood: Boolean,
    leadingIcon: ImageVector,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberPressScale(interaction, pressedScale = 0.98f)
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(if (selected) colors.primaryContainer.copy(alpha = 0.55f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) colors.primary.copy(alpha = 0.5f) else colors.outlineVariant.copy(alpha = 0.35f),
                shape = shape,
            )
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        M3Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = if (selected) colors.primary else colors.onSurfaceVariant,
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = title,
                style = AppTextStyle.LABEL,
                fontWeight = if (selected) FontWeight.Bold else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            AppText(
                text = subtitle,
                style = AppTextStyle.CAPTION,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (badge != null) {
            Spacer(Modifier.width(6.dp))
            AppText(
                text = badge,
                style = AppTextStyle.CAPTION,
                color = if (badgeGood) colors.primary else colors.error,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
        if (selected) {
            Spacer(Modifier.width(6.dp))
            M3Icon(
                imageVector = AppIcons.Check,
                contentDescription = "Wybrany",
                modifier = Modifier.size(16.dp),
                tint = colors.primary,
            )
        }
    }
}
