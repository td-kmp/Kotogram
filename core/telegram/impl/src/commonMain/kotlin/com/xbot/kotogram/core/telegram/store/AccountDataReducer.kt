package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.editingList
import com.xbot.kotogram.core.telegram.extensions.reloading
import com.xbot.kotogram.core.telegram.extensions.removing
import io.xbot.tdlib.api.EmojiStatus
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAccentColors
import io.xbot.tdlib.api.UpdateProfileAccentColors
import io.xbot.tdlib.api.UpdateTermsOfService

internal fun AccountState.reduceAccountData(update: Update): AccountState {
    val reduced = accountData.reduce(update)
    return if (reduced === accountData) this else copy(accountData = reduced)
}

private fun AccountDataState.reduce(update: Update): AccountDataState = when (update) {
    is UpdateAccentColors -> update.let { copy(accentColors = it) }
    is UpdateProfileAccentColors -> update.let { copy(profileAccentColors = it) }
    is UpdateTermsOfService -> update.let { copy(termsOfService = it) }
    else -> this
}

internal fun AccountDataState.withDefaultEmojiStatuses(customEmojiIds: List<Long>): AccountDataState =
    copy(defaultEmojiStatusIds = customEmojiIds)

internal fun AccountDataState.withThemedEmojiStatuses(customEmojiIds: List<Long>): AccountDataState =
    copy(themedEmojiStatusIds = customEmojiIds)

// Adapted from TelegramCore's RecentEmojiStatuses: a set status goes first, once per kind.
internal fun AccountDataState.settingEmojiStatus(emojiStatus: EmojiStatus): AccountDataState =
    copy(recentEmojiStatuses = [emojiStatus] + recentEmojiStatuses.filter { it.type != emojiStatus.type })

internal fun AccountDataState.clearingRecentEmojiStatuses(): AccountDataState = copy(recentEmojiStatuses = [])

internal fun AccountDataState.acceptingTermsOfService(termsOfServiceId: String): AccountDataState =
    if (termsOfService?.termsOfServiceId == termsOfServiceId) copy(termsOfService = null) else this

internal fun AccountDataState.withRecentEmojiStatuses(emojiStatuses: List<EmojiStatus>): AccountDataState =
    copy(recentEmojiStatuses = emojiStatuses)

// Workaround: TDLib answers setProfilePhoto with Ok and no photo, so the photos are asked for again.
internal fun AccountDataState.reloadingProfilePhotos(userId: Long): AccountDataState {
    val slot = profilePhotos[userId] ?: return this
    return copy(profilePhotos = profilePhotos.putting(userId, slot.reloading()))
}

internal fun AccountDataState.withoutProfilePhoto(
    userId: Long,
    profilePhotoId: Long,
): AccountDataState {
    val slot = profilePhotos[userId] ?: return this
    return copy(
        profilePhotos = profilePhotos.putting(
            userId,
            slot.editingList {
                removing { it.id == profilePhotoId }
            },
        ),
    )
}
