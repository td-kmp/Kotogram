package com.xbot.kotogram.core.telegram.account

internal interface AccountDirectories {
    fun database(id: AccountRecordId): String

    fun files(id: AccountRecordId): String

    fun storage(
        id: AccountRecordId,
        name: String,
    ): String

    suspend fun existing(): Set<AccountRecordId>

    suspend fun delete(id: AccountRecordId)
}
