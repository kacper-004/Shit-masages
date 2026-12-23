package com.blisko.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blisko.app.ui.theme.AppIcons
import com.blisko.app.ui.theme.AppTheme

@Composable
fun ColorChoice(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
) {
    Box(
        modifier = modifier
            .size(size + 10.dp)
            .clip(CircleShape)
            .then(if (selected) Modifier.border(2.dp, AppTheme.colors.onSurface, CircleShape) else Modifier)
            .padding(if (selected) 3.dp else 5.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            M3Icon(
                imageVector = AppIcons.Check,
                contentDescription = "Wybrany",
                modifier = Modifier.size(size * 0.45f),
                tint = Color.White,
            )
        }
    }
}
