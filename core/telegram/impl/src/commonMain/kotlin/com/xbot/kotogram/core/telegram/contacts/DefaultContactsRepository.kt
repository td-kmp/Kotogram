package com.xbot.kotogram.core.telegram.contacts

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.stateView
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AddContact
import io.xbot.tdlib.api.ChangeImportedContacts
import io.xbot.tdlib.api.ClearImportedContacts
import io.xbot.tdlib.api.CloseBirthdayUser
import io.xbot.tdlib.api.GetImportedContactCount
import io.xbot.tdlib.api.ImportContacts
import io.xbot.tdlib.api.ImportedContact
import io.xbot.tdlib.api.ImportedContacts
import io.xbot.tdlib.api.RemoveContacts
import io.xbot.tdlib.api.SearchContacts
import io.xbot.tdlib.api.User
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's contacts view and TelegramEngine.Contacts: the store's users TDLib marks as contacts.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultContactsRepository(
    store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : ContactsRepository {
    override val contacts: StateFlow<List<User>> = store.state
        .map { it.peers.users }
        .distinctUntilChanged { old, new -> old === new }
        .map { users -> users.values.filter { it.isContact } }
        .stateIn(scope, SharingStarted.Eagerly, store.state.value.peers.users.values.filter { it.isContact })

    override val closeBirthdayUsers: StateFlow<List<CloseBirthdayUser>> =
        store.stateView(scope) { it.closeBirthdayUsers }

    override suspend fun searchContacts(
        query: String,
        limit: Int,
    ): Either<TelegramError, List<Long>> =
        client.request(SearchContacts(query = query, limit = limit)).map { it.userIds }

    override suspend fun addContact(
        userId: Long,
        contact: ImportedContact,
        sharePhoneNumber: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(AddContact(userId = userId, contact = contact, sharePhoneNumber = sharePhoneNumber)).map { }

    override suspend fun importContacts(contacts: List<ImportedContact>): Either<TelegramError, ImportedContacts> =
        client.request(ImportContacts(contacts = contacts))

    override suspend fun changeImportedContacts(
        contacts: List<ImportedContact>,
    ): Either<TelegramError, ImportedContacts> = client.request(ChangeImportedContacts(contacts = contacts))

    override suspend fun clearImportedContacts(): Either<TelegramError, Unit> =
        client.request(ClearImportedContacts).map { }

    override suspend fun getImportedContactCount(): Either<TelegramError, Int> =
        client.request(GetImportedContactCount).map { it.count }

    override suspend fun removeContacts(userIds: List<Long>): Either<TelegramError, Unit> =
        client.request(RemoveContacts(userIds = userIds)).map { }
}
