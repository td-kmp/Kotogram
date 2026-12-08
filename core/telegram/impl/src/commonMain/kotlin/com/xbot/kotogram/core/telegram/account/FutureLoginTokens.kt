package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ExposeImplBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.AuthorizationStateClosed
import io.xbot.tdlib.api.OptionValue
import io.xbot.tdlib.api.OptionValueString
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAuthorizationState
import io.xbot.tdlib.api.UpdateOption
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Adapted from TelegramCore's storeFutureLoginToken; TDLib hands the token out as the option authentication_token.
@ExposeImplBinding
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
class FutureLoginTokens(
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val store: AccountStore,
    private val accountManager: AccountManager,
) : ManagedOperation {
    private val closed = CompletableDeferred<Unit>()

    override fun start() {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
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
