package com.xbot.kotogram.core.telegram.account

import kotlinx.serialization.Serializable

@Serializable
internal data class AccountRecord(
    val id: AccountRecordId,
    val attributes: List<AccountRecordAttribute> = [],
) {
    val sortOrder: Int
        get() = attributes.firstNotNullOfOrNull { (it as? AccountRecordAttribute.SortOrder)?.order } ?: 0

    val isLoggedOut: Boolean
        get() = AccountRecordAttribute.LoggedOut in attributes
}
