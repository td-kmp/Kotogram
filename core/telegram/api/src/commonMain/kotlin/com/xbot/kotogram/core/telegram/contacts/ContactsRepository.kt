package com.xbot.kotogram.core.telegram.contacts

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.CloseBirthdayUser
import io.xbot.tdlib.api.ImportedContact
import io.xbot.tdlib.api.ImportedContacts
import io.xbot.tdlib.api.User
import kotlinx.coroutines.flow.StateFlow

interface ContactsRepository {
    val contacts: StateFlow<List<User>>

    val closeBirthdayUsers: StateFlow<List<CloseBirthdayUser>>

    suspend fun searchContacts(
        query: String,
        limit: Int,
    ): Either<TelegramError, List<Long>>

    suspend fun addContact(
        userId: Long,
        contact: ImportedContact,
        sharePhoneNumber: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun importContacts(contacts: List<ImportedContact>): Either<TelegramError, ImportedContacts>

    suspend fun changeImportedContacts(contacts: List<ImportedContact>): Either<TelegramError, ImportedContacts>

    suspend fun clearImportedContacts(): Either<TelegramError, Unit>

    suspend fun getImportedContactCount(): Either<TelegramError, Int>

    suspend fun removeContacts(userIds: List<Long>): Either<TelegramError, Unit>
}
