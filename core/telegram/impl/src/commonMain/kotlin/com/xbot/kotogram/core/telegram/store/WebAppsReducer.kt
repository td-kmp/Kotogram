package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAttachmentMenuBots
import io.xbot.tdlib.api.UpdateTrustedMiniAppBots

internal val WebAppsReducer = reducer(AccountState::webApps, { copy(webApps = it) }) {
    on<UpdateAttachmentMenuBots> { copy(attachmentMenuBots = it.bots) }

    on<UpdateTrustedMiniAppBots> { copy(trustedMiniAppBotIds = it.botUserIds) }
}
