package com.xbot.kotogram.shared.root

import androidx.lifecycle.ViewModel
import coil3.ImageLoader
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.peers.ChatFolderRepository
import com.xbot.kotogram.core.telegram.peers.ChatFolders
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.StateFlow

// Adapted from Now in Android's NiaAppState: the shell loads what its tabs show, the features give only screens.
@Inject
@ViewModelKey
@ContributesIntoMap(AccountScope::class)
internal class AccountShellViewModel(
    val imageLoader: ImageLoader,
    folderRepository: ChatFolderRepository,
) : ViewModel() {
    val chatFolders: StateFlow<ChatFolders?> = folderRepository.folders
}
