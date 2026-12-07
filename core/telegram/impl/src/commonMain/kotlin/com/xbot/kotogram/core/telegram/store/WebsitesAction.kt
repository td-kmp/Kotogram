package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ConnectedWebsites

internal sealed interface WebsitesAction : AccountAction {
    data class Loaded(
        val websites: ConnectedWebsites,
    ) : WebsitesAction

    data class Disconnected(
        val websiteId: Long,
    ) : WebsitesAction

    data object AllDisconnected : WebsitesAction
}
