package com.blisko.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.blisko.app.AppController
import com.blisko.app.ui.components.BlurredBlobs
import com.blisko.app.ui.design.DsFloatingNavBar
import com.blisko.app.ui.design.DsNavItem
import com.blisko.app.ui.design.DsScaffold
import com.blisko.app.ui.theme.AppIcons
import com.blisko.app.ui.theme.AppTheme

@Composable
fun HomeScreen(
    controller: AppController,
    onOpenChat: (String) -> Unit,
) {
    val chats by controller.chats.collectAsState()
    val peers by controller.peers.collectAsState()
    val typing by controller.typing.collectAsState()
    val settings by controller.settings.collectAsState()
    val profile by controller.profile.collectAsState()
    val net by controller.net.collectAsState()
    val colors = AppTheme.colors

    var tab by rememberSaveable { mutableIntStateOf(0) }

    val unread = chats.values.sumOf { it.unreadCount }
    val items = listOf(
        DsNavItem("Czaty", AppIcons.Chat, badge = if (settings.showUnreadBadge) unread else 0),
        DsNavItem("Osoby", AppIcons.Person),
        DsNavItem("Ustawienia", AppIcons.Tune),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        BlurredBlobs(
            modifier = Modifier.fillMaxSize().blur(85.dp),
            intensity = 1f,
            colors = colors,
        )

        DsScaffold(containerColor = Color.Transparent) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                when (tab) {
                    0 -> ChatsScreen(
                        chats = chats,
                        settings = settings,
                        typing = typing,
                        onOpenChat = onOpenChat,
                        onDeleteChat = { controller.deleteChat(it) },
                        onGoNearby = { tab = 1 },
                    )
                    1 -> NearbyScreen(
                        controller = controller,
                        peers = peers,
                        net = net,
                        settings = settings,
                        onOpenChat = onOpenChat,
                    )
                    else -> SettingsScreen(
                        controller = controller,
                        profile = profile,
                        settings = settings,
                        net = net,
                    )
                }
            }
        }

        DsFloatingNavBar(
            items = items,
            selectedIndex = tab,
            onSelect = { tab = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 10.dp),
        )
    }
}
