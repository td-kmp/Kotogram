package com.xbot.kotogram.core.telegram.account

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface AccountRecordAttribute {
    @Serializable
    @SerialName("sortOrder")
    data class SortOrder(
        val order: Int,
    ) : AccountRecordAttribute

    @Serializable
    @SerialName("loggedOut")
    data object LoggedOut : AccountRecordAttribute
}
