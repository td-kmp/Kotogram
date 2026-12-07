package com.xbot.kotogram.core.telegram.store

internal sealed interface ProfilePhotosAction : AccountAction {
    data class Changed(
        val userId: Long,
    ) : ProfilePhotosAction

    data class Deleted(
        val profilePhotoId: Long,
    ) : ProfilePhotosAction
}
