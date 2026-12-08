package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAttachmentMenuBots
import io.xbot.tdlib.api.UpdateTrustedMiniAppBots

internal fun AccountState.reduceWebApps(action: Any): AccountState {
    val reduced = webApps.reduce(action)
    return if (reduced === webApps) this else copy(webApps = reduced)
}

private fun WebAppsState.reduce(action: Any): WebAppsState = when (action) {
    is UpdateAttachmentMenuBots -> action.let { copy(attachmentMenuBots = it.bots) }
    is UpdateTrustedMiniAppBots -> action.let { copy(trustedMiniAppBotIds = it.botUserIds) }
    else -> this
}
