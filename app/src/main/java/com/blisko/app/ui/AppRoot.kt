package com.blisko.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.blisko.app.AppController
import com.blisko.app.ui.screens.ChatScreen
import com.blisko.app.ui.screens.HomeScreen
import com.blisko.app.ui.screens.OnboardingScreen
import com.blisko.app.ui.theme.BliskoTheme

@Composable
fun BliskoApp(controller: AppController) {
    val profile by controller.profile.collectAsState()
    val settings by controller.settings.collectAsState()

    var openChat by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(profile == null) {
        if (profile == null) openChat = null
    }

    BliskoTheme(settings = settings) {
        if (profile == null) {
            OnboardingScreen(
                onRegister = { name, method, identifier, status, avatarColor ->
                    controller.register(name, method, identifier, status, avatarColor)
                },
            )
        } else {
            val peerId = openChat
            if (peerId == null) {
                HomeScreen(
                    controller = controller,
                    onOpenChat = { openChat = it },
                )
            } else {
                ChatScreen(
                    controller = controller,
                    peerId = peerId,
                    onBack = { openChat = null },
                )
            }
        }
    }
}
