package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.CloseBirthdayUser
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateContactCloseBirthdays
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList

internal object ContactsReducer : SliceReducer<PersistentList<CloseBirthdayUser>>(
    AccountState::closeBirthdayUsers,
    { state, users -> state.copy(closeBirthdayUsers = users) },
) {
    override fun reduce(
        slice: PersistentList<CloseBirthdayUser>,
        update: Update,
    ): PersistentList<CloseBirthdayUser> = when (update) {
        is UpdateContactCloseBirthdays -> update.closeBirthdayUsers.toPersistentList()
        else -> slice
    }
}
