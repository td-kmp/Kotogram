package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateContactCloseBirthdays
import kotlinx.collections.immutable.toPersistentList

internal object ContactsReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState = if (update is UpdateContactCloseBirthdays) {
        state.copy(closeBirthdayUsers = update.closeBirthdayUsers.toPersistentList())
    } else {
        state
    }
}
