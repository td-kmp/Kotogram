package com.xbot.kotogram.core.telegram.localization

import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.UpdateLanguagePackStrings
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

// Adapted from TelegramCore's managedLocalizationUpdatesOperations: TDLib fetches the difference, the app the rest.
internal class ManagedLocalizationUpdates(
    private val store: AccountStore,
    private val localizations: DefaultLocalizationRepository,
) : ManagedOperation {
    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            store.actionsOf<UpdateLanguagePackStrings>().collect { localizations.onStringsChanged(it) }
        }
    }
}
