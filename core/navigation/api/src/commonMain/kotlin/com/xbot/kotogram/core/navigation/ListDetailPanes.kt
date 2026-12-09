package com.xbot.kotogram.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.metadata

object ListDetailPanes {
    fun list(placeholder: @Composable () -> Unit = {}): Map<String, Any> = metadata { put(ListKey, placeholder) }

    fun detail(): Map<String, Any> = metadata { put(DetailKey, true) }

    object ListKey : NavMetadataKey<@Composable () -> Unit>

    object DetailKey : NavMetadataKey<Boolean>
}
