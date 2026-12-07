package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.BotMediaPreview
import io.xbot.tdlib.api.BotMediaPreviewInfo

internal sealed interface BotsAction : AccountAction {
    data class OwnedLoaded(
        val userIds: List<Long>,
    ) : BotsAction

    data class MediaPreviewsLoaded(
        val botUserId: Long,
        val previews: List<BotMediaPreview>,
    ) : BotsAction

    data class MediaPreviewInfoLoaded(
        val key: BotMediaPreviewsKey,
        val info: BotMediaPreviewInfo,
    ) : BotsAction

    data class PreviewAdded(
        val key: BotMediaPreviewsKey,
        val preview: BotMediaPreview,
    ) : BotsAction

    data class PreviewEdited(
        val key: BotMediaPreviewsKey,
        val fileId: Int,
        val preview: BotMediaPreview,
    ) : BotsAction

    data class PreviewsReordered(
        val key: BotMediaPreviewsKey,
        val fileIds: List<Int>,
    ) : BotsAction

    data class PreviewsDeleted(
        val key: BotMediaPreviewsKey,
        val fileIds: List<Int>,
    ) : BotsAction
}
