package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow

internal class AccountManager(
    private val dataStore: DataStore<AccountRecords>,
) {
    val records: Flow<AccountRecords> get() = dataStore.data

    suspend fun transaction(change: AccountManagerModifier.() -> Unit): AccountRecords =
        dataStore.updateData { current -> AccountManagerModifier(current).apply(change).state }
}
