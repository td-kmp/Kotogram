package com.xbot.kotogram.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.ProvidePlatformComponents
import com.xbot.kotogram.shared.di.AppGraph
import com.xbot.kotogram.shared.root.RootNavigation
import com.xbot.kotogram.shared.screen.splash.SplashScreen

@Composable
fun App(graph: AppGraph) {
    val state by graph.rootNav.state.collectAsStateWithLifecycle()

    KotogramTheme {
        ProvidePlatformComponents {
            when (val current = state) {
                Splash -> SplashScreen()
                is Ready -> RootNavigation(current, graph.navEntries, onBack = graph.rootNav::cancelNewAuth)
            }
        }
    }
}
