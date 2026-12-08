package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.CloseBirthdayUser
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateContactCloseBirthdays
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList

internal fun AccountState.reduceContacts(action: Any): AccountState {
    val reduced = closeBirthdayUsers.reduce(action)
    return if (reduced === closeBirthdayUsers) this else copy(closeBirthdayUsers = reduced)
}

private fun PersistentList<CloseBirthdayUser>.reduce(action: Any): PersistentList<CloseBirthdayUser> = when (action) {
    is UpdateContactCloseBirthdays -> action.let { it.closeBirthdayUsers.toPersistentList() }
    else -> this
}
