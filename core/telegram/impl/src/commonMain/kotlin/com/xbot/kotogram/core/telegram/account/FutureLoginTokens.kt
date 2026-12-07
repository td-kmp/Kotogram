package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.AuthorizationStateClosed
import io.xbot.tdlib.api.OptionValue
import io.xbot.tdlib.api.OptionValueString
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAuthorizationState
import io.xbot.tdlib.api.UpdateOption
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Adapted from TelegramCore's storeFutureLoginToken; TDLib hands the token out as the option authentication_token.
internal class FutureLoginTokens(
    private val store: AccountStore,
    private val accountManager: AccountManager,
) : ManagedOperation {
    private val closed = CompletableDeferred<Unit>()

    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            store.actionsOf<Update>().collect { update ->
                when {
                    update is UpdateOption && update.name == AUTHENTICATION_TOKEN -> store(update.value)

                    update is UpdateAuthorizationState && update.authorizationState is AuthorizationStateClosed ->
                        closed.complete(Unit)
                }
            }
        }
    }

    // Workaround: the token comes just before Closed in one ordered stream, so a cleanup that waits here keeps it.
    suspend fun awaitClosed() = closed.await()

    private suspend fun store(value: OptionValue) {
        val token = (value as? OptionValueString)?.value?.takeIf(String::isNotEmpty) ?: return
        withContext(NonCancellable) { accountManager.transaction { storeFutureLoginToken(token) } }
    }

    private companion object {
        const val AUTHENTICATION_TOKEN = "authentication_token"
    }
}
