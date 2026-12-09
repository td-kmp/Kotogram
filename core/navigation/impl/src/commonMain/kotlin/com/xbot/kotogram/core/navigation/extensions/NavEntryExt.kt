package com.xbot.kotogram.core.navigation.extensions

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.get
import com.xbot.kotogram.core.navigation.ListDetailPanes

// Hack: a pane's scene is its tab's, so the chats and the search, which share the chat pane, are two scenes.
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun NavEntry<*>.listDetailPanes(tab: String): Map<String, Any> {
    val placeholder = metadata[ListDetailPanes.ListKey]
    return when {
        placeholder != null -> ListDetailSceneStrategy.listPane(sceneKey = tab) { placeholder() }
        metadata[ListDetailPanes.DetailKey] == true -> ListDetailSceneStrategy.detailPane(sceneKey = tab)
        else -> emptyMap()
    }
}
