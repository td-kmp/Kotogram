package com.xbot.kotogram.core.telegram.contacts

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.AuthorizationStateReady
import io.xbot.tdlib.api.GetContacts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// Adapted from TelegramCore's ContactSyncManager: the contacts are asked for once, and TDLib sends each as a user.
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
class ManagedContacts(
    private val client: AccountClient,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
) : ManagedOperation {
    override fun start() {
        scope.launch {
            client.authorizationState.first { it is AuthorizationStateReady }
            client.request(GetContacts).onLeft { Logger.e { "The contacts weren't loaded: $it" } }
        }
    }
}
