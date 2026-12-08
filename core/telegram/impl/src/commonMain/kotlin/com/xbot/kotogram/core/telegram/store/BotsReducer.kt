package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.hasFile
import io.xbot.tdlib.api.BotMediaPreview
import io.xbot.tdlib.api.BotMediaPreviewInfo
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAllowedBotUsernamePremiumSuffixes

internal fun AccountState.reduceBots(update: Update): AccountState {
    val reduced = bots.reduce(update)
    return if (reduced === bots) this else copy(bots = reduced)
}

private fun BotsState.reduce(update: Update): BotsState = when (update) {
    is UpdateAllowedBotUsernamePremiumSuffixes -> update.let { copy(allowedUsernamePremiumSuffixes = it.suffixes) }
    else -> this
}

// Adapted from TDLib's addBotMediaPreview: a new preview goes to the beginning, and the default list has no language.
private fun BotsState.editingPreviews(
    key: BotMediaPreviewsKey,
    transform: (List<BotMediaPreview>) -> List<BotMediaPreview>,
): BotsState {
    val info = mediaPreviewInfos[key]
    val previews = mediaPreviews[key.botUserId]
    return copy(
        mediaPreviewInfos = if (info == null) {
            mediaPreviewInfos
        } else {
            mediaPreviewInfos.putting(key, info.copy(previews = transform(info.previews)))
        },
        mediaPreviews = if (previews == null || key.languageCode.isNotEmpty()) {
            mediaPreviews
        } else {
            mediaPreviews.putting(key.botUserId, transform(previews))
        },
    )
}

internal fun BotsState.withOwnedBots(userIds: List<Long>): BotsState = copy(ownedBotIds = userIds)

internal fun BotsState.addingMediaPreview(
    key: BotMediaPreviewsKey,
    preview: BotMediaPreview,
): BotsState = editingPreviews(key) { [preview] + it }

internal fun BotsState.editingMediaPreview(
    key: BotMediaPreviewsKey,
    fileId: Int,
    preview: BotMediaPreview,
): BotsState = editingPreviews(key) { previews ->
    previews.map { if (it.hasFile(fileId)) preview else it }
}

internal fun BotsState.reorderingMediaPreviews(
    key: BotMediaPreviewsKey,
    fileIds: List<Int>,
): BotsState = editingPreviews(key) { previews ->
    previews.sortedBy { preview ->
        fileIds.indexOfFirst(preview::hasFile).takeIf { it >= 0 }
            ?: Int.MAX_VALUE
    }
}

internal fun BotsState.deletingMediaPreviews(
    key: BotMediaPreviewsKey,
    fileIds: List<Int>,
): BotsState = editingPreviews(key) { previews -> previews.filterNot { fileIds.any(it::hasFile) } }

internal fun BotsState.withMediaPreviews(
    botUserId: Long,
    previews: List<BotMediaPreview>,
): BotsState = copy(mediaPreviews = mediaPreviews.putting(botUserId, previews))

internal fun BotsState.withMediaPreviewInfo(
    key: BotMediaPreviewsKey,
    info: BotMediaPreviewInfo,
): BotsState = copy(mediaPreviewInfos = mediaPreviewInfos.putting(key, info))
