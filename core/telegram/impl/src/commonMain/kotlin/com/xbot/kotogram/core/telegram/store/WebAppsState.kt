package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.AttachmentMenuBot
import io.xbot.tdlib.api.FoundUsers
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal class WebAppsState(
    val attachmentMenuBots: List<AttachmentMenuBot> = [],
    val trustedMiniAppBotIds: List<Long> = [],
    val grossingWebAppBots: PersistentMap<Unit, FoundUsers> = persistentMapOf(),
) {
    fun copy(
        attachmentMenuBots: List<AttachmentMenuBot> = this.attachmentMenuBots,
        trustedMiniAppBotIds: List<Long> = this.trustedMiniAppBotIds,
        grossingWebAppBots: PersistentMap<Unit, FoundUsers> = this.grossingWebAppBots,
    ) = WebAppsState(attachmentMenuBots, trustedMiniAppBotIds, grossingWebAppBots)
}
