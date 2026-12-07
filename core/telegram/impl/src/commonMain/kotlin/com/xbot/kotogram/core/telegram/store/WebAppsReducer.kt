package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAttachmentMenuBots
import io.xbot.tdlib.api.UpdateTrustedMiniAppBots

internal object WebAppsReducer : SliceReducer<WebAppsState>(
    AccountState::webApps,
    { state, webApps -> state.copy(webApps = webApps) },
) {
    override fun reduce(
        slice: WebAppsState,
        update: Update,
    ): WebAppsState = when (update) {
        is UpdateAttachmentMenuBots -> slice.copy(attachmentMenuBots = update.bots)
        is UpdateTrustedMiniAppBots -> slice.copy(trustedMiniAppBotIds = update.botUserIds)
        else -> slice
    }
}
