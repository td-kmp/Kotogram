package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.account.AccountManager
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

// Adapted from TelegramUI's SharedWakeupManager and UnauthorizedApplicationContext.
internal class SharedWakeupManager(
    appScope: CoroutineScope,
    bindings: ApplicationBindings,
    private val accountManager: AccountManager,
) {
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

    fun shouldBeOnline(id: AccountRecordId): Flow<Boolean> =
        combine(inForeground, accountManager.records) { inForeground, records ->
            inForeground && (id == records.currentId || id == records.currentAuth?.id)
        }.distinctUntilChanged()
}
