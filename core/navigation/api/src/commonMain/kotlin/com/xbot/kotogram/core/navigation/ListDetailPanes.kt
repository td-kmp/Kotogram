package com.xbot.kotogram.core.navigation

import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.metadata

object ListDetailPanes {
    fun list(): Map<String, Any> = metadata { put(ListKey, true) }

    fun detail(): Map<String, Any> = metadata { put(DetailKey, true) }

    object ListKey : NavMetadataKey<Boolean>

    object DetailKey : NavMetadataKey<Boolean>
}
