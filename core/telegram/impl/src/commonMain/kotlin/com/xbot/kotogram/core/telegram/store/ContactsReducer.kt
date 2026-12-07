package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.CloseBirthdayUser
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateContactCloseBirthdays
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList

internal val ContactsReducer = reducer(AccountState::closeBirthdayUsers, { copy(closeBirthdayUsers = it) }) {
    on<UpdateContactCloseBirthdays> { it.closeBirthdayUsers.toPersistentList() }
}
