package com.xbot.kotogram.feature.settings.impl.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.navigation.EntryProviderInstaller
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.feature.settings.api.SettingsRoute
import com.xbot.kotogram.feature.settings.impl.screen.SettingsScreen
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

@Inject
@ContributesIntoSet(AppScope::class)
internal class SettingsEntryProviderInstaller : EntryProviderInstaller {
    override val navKeys: SerializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(SettingsRoute::class)
        }
    }

    override fun EntryProviderScope<NavKey>.install() {
        entry<SettingsRoute>(metadata = ListPane) { SettingsScreen() }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private val ListPane: Map<String, Any> = ListDetailSceneStrategy.listPane(
    detailPlaceholder = { Box(Modifier.fillMaxSize().background(KotogramTheme.colors.surface)) },
)
