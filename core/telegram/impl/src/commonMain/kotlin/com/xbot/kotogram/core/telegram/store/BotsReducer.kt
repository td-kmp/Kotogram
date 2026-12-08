package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.hasFile
import io.xbot.tdlib.api.BotMediaPreview
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAllowedBotUsernamePremiumSuffixes

internal fun AccountState.reduceBots(action: Any): AccountState {
    val reduced = bots.reduce(action)
    return if (reduced === bots) this else copy(bots = reduced)
}

private fun BotsState.reduce(action: Any): BotsState = when (action) {
    is UpdateAllowedBotUsernamePremiumSuffixes -> action.let { copy(allowedUsernamePremiumSuffixes = it.suffixes) }

    is BotsAction.OwnedLoaded -> action.let { copy(ownedBotIds = it.userIds) }

    is BotsAction.MediaPreviewsLoaded -> action.let {
        copy(mediaPreviews = mediaPreviews.putting(it.botUserId, it.previews))
    }

    is BotsAction.MediaPreviewInfoLoaded -> action.let {
        copy(mediaPreviewInfos = mediaPreviewInfos.putting(it.key, it.info))
    }

    is BotsAction.PreviewAdded -> action.let { added -> editingPreviews(added.key) { [added.preview] + it } }

    is BotsAction.PreviewEdited -> action.let { edited ->
        editingPreviews(edited.key) { previews ->
            previews.map { if (it.hasFile(edited.fileId)) edited.preview else it }
        }
    }

    is BotsAction.PreviewsReordered -> action.let { reordered ->
        editingPreviews(reordered.key) { previews ->
            previews.sortedBy { preview ->
                reordered.fileIds.indexOfFirst(preview::hasFile).takeIf { it >= 0 }
                    ?: Int.MAX_VALUE
            }
        }
    }

    is BotsAction.PreviewsDeleted -> action.let { deleted ->
        editingPreviews(deleted.key) { previews -> previews.filterNot { deleted.fileIds.any(it::hasFile) } }
    }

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
