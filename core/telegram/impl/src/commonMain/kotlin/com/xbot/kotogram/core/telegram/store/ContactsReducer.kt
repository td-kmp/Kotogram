package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.CloseBirthdayUser
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateContactCloseBirthdays
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList

internal fun AccountState.reduceContacts(update: Update): AccountState {
    val reduced = closeBirthdayUsers.reduce(update)
    return if (reduced === closeBirthdayUsers) this else copy(closeBirthdayUsers = reduced)
}

private fun PersistentList<CloseBirthdayUser>.reduce(update: Update): PersistentList<CloseBirthdayUser> =
    when (update) {
        is UpdateContactCloseBirthdays -> update.let { it.closeBirthdayUsers.toPersistentList() }
        else -> this
    }
