package com.xbot.kotogram.core.telegram.contacts

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.request
import io.xbot.tdlib.api.AuthorizationStateReady
import io.xbot.tdlib.api.GetContacts
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// Adapted from TelegramCore's ContactSyncManager: the contacts are asked for once, and TDLib sends each as a user.
internal class ManagedContacts : ManagedOperation {
    override fun start(instance: TdlibInstance) {
        instance.scope.launch {
            instance.authorizationState.first { it is AuthorizationStateReady }
            instance.client.request(GetContacts).onLeft { Logger.e { "The contacts weren't loaded: $it" } }
        }
    }
}
