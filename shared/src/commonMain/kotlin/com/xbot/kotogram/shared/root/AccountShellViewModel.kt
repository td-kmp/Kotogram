package com.xbot.kotogram.shared.root

import androidx.lifecycle.ViewModel
import coil3.ImageLoader
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteDestination
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.feature.chats.api.ChatListRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import com.xbot.kotogram.feature.settings.api.SettingsRoute
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlin.reflect.KClass

@Inject
@ViewModelKey
@ContributesIntoMap(AccountScope::class)
internal class AccountShellViewModel(
    val imageLoader: ImageLoader,
    destinations: Set<NavigationSuiteDestination>,
) : ViewModel() {
    val destinations: List<NavigationSuiteDestination> = destinations.sortedBy { TopLevelOrder.indexOf(it.key::class) }
}
private val TopLevelOrder: List<KClass<*>> = [ChatListRoute::class, SettingsRoute::class, ChatSearchRoute::class]
