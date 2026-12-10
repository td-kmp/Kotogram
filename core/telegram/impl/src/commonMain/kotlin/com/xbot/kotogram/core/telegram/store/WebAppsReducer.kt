package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAttachmentMenuBots
import io.xbot.tdlib.api.UpdateTrustedMiniAppBots
import io.xbot.tdlib.api.UpdateWebAppMessageSent

internal fun AccountState.reduceWebApps(update: Update): AccountState {
    val reduced = webApps.reduce(update)
    return if (reduced === webApps) this else copy(webApps = reduced)
}

private fun WebAppsState.reduce(update: Update): WebAppsState = when (update) {
    is UpdateWebAppMessageSent -> update.let {
        copy(sentMessageLaunchIds = sentMessageLaunchIds.adding(it.webAppLaunchId))
    }

    is UpdateAttachmentMenuBots -> update.let { copy(attachmentMenuBots = it.bots) }

    is UpdateTrustedMiniAppBots -> update.let { copy(trustedMiniAppBotIds = it.botUserIds) }

    else -> this
}

internal fun WebAppsState.acknowledgingWebAppMessageSent(webAppLaunchId: Long): WebAppsState = if (webAppLaunchId in
    sentMessageLaunchIds
) copy(sentMessageLaunchIds = sentMessageLaunchIds.removing(webAppLaunchId)) else this
