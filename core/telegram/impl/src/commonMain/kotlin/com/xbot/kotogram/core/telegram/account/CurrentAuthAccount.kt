package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.extensions.isEnding
import com.xbot.kotogram.core.telegram.extensions.isSignedIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// Adapted from TelegramUI's SharedAccountContext, its currentAuth: the one sign-in in progress.
internal class CurrentAuthAccount(
    private val appScope: CoroutineScope,
    private val accountManager: AccountManager,
    private val instances: TdlibInstances,
) {
    var account: UnauthorizedAccount? = null
        private set

    private var follower: Job? = null

    suspend fun update(
        records: AccountRecords,
        signedInAccountOf: suspend (userId: Long) -> AccountRecordId?,
    ) {
        if (account?.id == records.currentAuth?.id) return
        val previous = account
        follower?.cancel()
        account = records.currentAuth?.let { open(it.id, signedInAccountOf) }
        if (previous != null) {
            if (records.records.any { it.id == previous.id }) {
                instances.endSignIn(previous.id)
            } else {
                appScope.launch { instances.destroy(previous.id) }
            }
        }
    }

    private suspend fun open(
        id: AccountRecordId,
        signedInAccountOf: suspend (userId: Long) -> AccountRecordId?,
    ): UnauthorizedAccount {
        val instance = instances.open(id, signIn = true)
        follower = appScope.launch {
            instance.authorizationState.collect { state ->
                when {
                    state.isSignedIn -> authorize(instance, signedInAccountOf)
                    state.isEnding -> accountManager.transaction { if (currentAuth?.id == id) removeAuth() }
                }
            }
        }
        return UnauthorizedAccount(instance, checkNotNull(instances.signInScope(id)))
    }

    private suspend fun authorize(
        instance: TdlibInstance,
        signedInAccountOf: suspend (userId: Long) -> AccountRecordId?,
    ) {
        val userId = instance.koinScope.get<SelfUserOptions>().userId.filterNotNull().first()
        val existing = signedInAccountOf(userId)
        accountManager.transaction {
            if (existing == null) {
                switchToAuthorizedAccount(instance.id)
            } else {
                // Adapted from Telegram X: a user already signed in is switched to, and the new session logs out.
                updateRecord(instance.id) { AccountRecord(instance.id, [AccountRecordAttribute.LoggedOut]) }
                setCurrentId(existing)
                removeAuth()
            }
        }
    }
}
