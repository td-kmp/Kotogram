package com.xbot.kotogram.core.telegram.network

import androidx.datastore.core.DataStore
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.account.AccountRecords
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ExposeImplBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.DeleteMessages
import io.xbot.tdlib.api.ToggleAllDownloadsArePaused
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Adapted from TelegramUI's SharedWakeupManager and UnauthorizedApplicationContext.
@ExposeImplBinding
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class DefaultSharedWakeupManager(
    @ForScope(AppScope::class) appScope: CoroutineScope,
    bindings: ApplicationBindings,
    private val registry: DataStore<AccountRecords>,
) : SharedWakeupManager {
    val inForeground: StateFlow<Boolean>
        field = MutableStateFlow(false)

    // Workaround: a collector of inForeground can miss a short background, so the return is an event of its own.
    val enteredForeground: SharedFlow<Unit>
        field = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    init {
        appScope.launch {
            bindings.applicationInForeground.collect { value ->
                if (value && !inForeground.value) enteredForeground.tryEmit(Unit)
                inForeground.value = value
            }
        }
    }

    // Workaround: network kicks of the shell's background time are an event of their own, as the return to the front.
    val backgroundTimeStarted: SharedFlow<Unit>
        field = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    private val accounts = MutableStateFlow<PersistentMap<AccountRecordId, AccountEntry>>(persistentMapOf())

    override val backgroundWork: StateFlow<BackgroundWork> = combine(inForeground, accounts) { inForeground, accounts ->
        backgroundWork(inForeground, accounts.values.map(AccountEntry::tasks))
    }.stateIn(appScope, SharingStarted.Eagerly, BackgroundWork.None)

    override fun backgroundTimeBegan() {
        backgroundTimeStarted.tryEmit(Unit)
    }

    // Adapted from TelegramUI's SharedWakeupManager.cancelUploadingMessagesForCurrentTask; downloads are paused.
    override suspend fun cancelTransfers() {
        for (entry in accounts.value.values) {
            val uploadsByChat = entry.tasks.pendingMediaUploads.keys.groupBy({ it.chatId }, { it.messageId })
            for (chat in uploadsByChat) {
                entry.client.request(DeleteMessages(chatId = chat.key, messageIds = chat.value, revoke = false))
            }
            if (entry.tasks.activeDownloadCount > 0) entry.client.request(ToggleAllDownloadsArePaused(arePaused = true))
        }
    }

    fun update(
        id: AccountRecordId,
        client: AccountClient,
        tasks: AccountTasks,
    ) = accounts.update { it.putting(id, AccountEntry(client, tasks)) }

    fun remove(id: AccountRecordId) = accounts.update { it.removing(id) }

    fun shouldBeOnline(id: AccountRecordId): Flow<Boolean> =
        combine(inForeground, registry.data) { inForeground, records ->
            inForeground && (id == records.currentId || id == records.currentAuth?.id)
        }.distinctUntilChanged()
}

private class AccountEntry(
    val client: AccountClient,
    val tasks: AccountTasks,
)

private fun backgroundWork(
    inForeground: Boolean,
    tasks: List<AccountTasks>,
): BackgroundWork {
    val uploads = tasks.flatMap { it.pendingMediaUploads.values }
    val downloads = tasks.sumOf { it.activeDownloadCount }
    if (uploads.isNotEmpty() || downloads > 0) {
        val totalSize = tasks.sumOf { it.downloadTotalSize }
        val downloaded = if (totalSize > 0) tasks.sumOf { it.downloadedSize }.toFloat() / totalSize else 0f
        val progress = (uploads.sum() + downloaded * downloads) / (uploads.size + downloads)
        return BackgroundWork.Transfers(uploadCount = uploads.size, downloadCount = downloads, progress = progress)
    }
    val messages = tasks.sumOf { it.pendingMessageCount }
    return if (!inForeground && messages > 0) BackgroundWork.Messages(messages) else BackgroundWork.None
}
