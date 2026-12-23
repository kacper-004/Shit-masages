package com.blisko.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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

private data class RootTarget(val mode: Int, val peerId: String? = null)

@Composable
fun BliskoApp(controller: AppController) {
    val profile by controller.profile.collectAsState()
    val settings by controller.settings.collectAsState()

    var openChat by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(profile == null) {
        if (profile == null) openChat = null
    }

    BliskoTheme(settings = settings) {
        val target = when {
            profile == null -> RootTarget(0)
            openChat == null -> RootTarget(1)
            else -> RootTarget(2, openChat)
        }
        val animations = settings.animations
        AnimatedContent(
            targetState = target,
            transitionSpec = {
                when {
                    !animations -> fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                    targetState.mode >= initialState.mode ->
                        (slideInHorizontally(spring(dampingRatio = 0.82f, stiffness = 300f)) { it / 3 } + fadeIn(tween(280))) togetherWith
                            (slideOutHorizontally(tween(260)) { -it / 8 } + fadeOut(tween(180)))
                    else ->
                        (slideInHorizontally(spring(dampingRatio = 0.82f, stiffness = 300f)) { -it / 3 } + fadeIn(tween(280))) togetherWith
                            (slideOutHorizontally(tween(260)) { it / 8 } + fadeOut(tween(180)))
                }
            },
            label = "root",
        ) { screen ->
            when (screen.mode) {
                0 -> OnboardingScreen(controller = controller)
                1 -> HomeScreen(
                    controller = controller,
                    onOpenChat = { openChat = it },
                )
                else -> ChatScreen(
                    controller = controller,
                    peerId = screen.peerId.orEmpty(),
                    onBack = { openChat = null },
                )
            }
        }
    }
}
