package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAttachmentMenuBots
import io.xbot.tdlib.api.UpdateTrustedMiniAppBots

internal object WebAppsReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        val webApps = state.webApps
        val reduced = when (update) {
            is UpdateAttachmentMenuBots -> webApps.copy(attachmentMenuBots = update.bots)
            is UpdateTrustedMiniAppBots -> webApps.copy(trustedMiniAppBotIds = update.botUserIds)
            else -> return state
        }
        return state.copy(webApps = reduced)
    }
}
