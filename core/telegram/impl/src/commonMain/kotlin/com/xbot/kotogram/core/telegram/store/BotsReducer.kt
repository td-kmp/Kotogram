package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.hasFile
import io.xbot.tdlib.api.BotMediaPreview
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAllowedBotUsernamePremiumSuffixes

internal val BotsReducer = reducer(AccountState::bots, { copy(bots = it) }) {
    on<UpdateAllowedBotUsernamePremiumSuffixes> { copy(allowedUsernamePremiumSuffixes = it.suffixes) }

    on<BotsAction.OwnedLoaded> { copy(ownedBotIds = it.userIds) }
    on<BotsAction.MediaPreviewsLoaded> { copy(mediaPreviews = mediaPreviews.putting(it.botUserId, it.previews)) }
    on<BotsAction.MediaPreviewInfoLoaded> { copy(mediaPreviewInfos = mediaPreviewInfos.putting(it.key, it.info)) }
    on<BotsAction.PreviewAdded> { added -> editingPreviews(added.key) { [added.preview] + it } }
    on<BotsAction.PreviewEdited> { edited ->
        editingPreviews(edited.key) { previews ->
            previews.map { if (it.hasFile(edited.fileId)) edited.preview else it }
        }
    }
    on<BotsAction.PreviewsReordered> { reordered ->
        editingPreviews(reordered.key) { previews ->
            previews.sortedBy { preview ->
                reordered.fileIds.indexOfFirst(preview::hasFile).takeIf { it >= 0 }
                    ?: Int.MAX_VALUE
            }
        }
    }
    on<BotsAction.PreviewsDeleted> { deleted ->
        editingPreviews(deleted.key) { previews -> previews.filterNot { deleted.fileIds.any(it::hasFile) } }
    }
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
