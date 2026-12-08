package com.xbot.kotogram.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.ProvidePlatformComponents
import com.xbot.kotogram.core.resources.ProvideLocalization
import com.xbot.kotogram.core.resources.extensions.toLocalization
import com.xbot.kotogram.shared.di.AppGraph
import com.xbot.kotogram.shared.root.RootNavigation
import com.xbot.kotogram.shared.screen.splash.SplashScreen

@Composable
fun App(graph: AppGraph) {
    val language by graph.localization.state.collectAsStateWithLifecycle()
    val localization = remember(language) { language.toLocalization() }

    KotogramTheme {
        ProvidePlatformComponents {
            when (val current = localization) {
                null -> SplashScreen()
                else -> ProvideLocalization(current) { RootNavigation(graph.accounts) }
            }
        }
    }
}
