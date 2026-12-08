package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.store.AccountDataState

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
