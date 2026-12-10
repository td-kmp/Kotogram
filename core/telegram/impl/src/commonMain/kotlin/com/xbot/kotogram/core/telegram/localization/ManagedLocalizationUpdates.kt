package com.xbot.kotogram.core.telegram.localization

import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.updatesOf
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.UpdateLanguagePackStrings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

// Adapted from TelegramCore's managedLocalizationUpdatesOperations: TDLib fetches the difference, the app the rest.
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
class ManagedLocalizationUpdates(
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: AccountClient,
    private val localizations: DefaultLocalizationRepository,
) : ManagedOperation {
    override fun start() {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            client.updatesOf<UpdateLanguagePackStrings>().collect { localizations.onStringsChanged(it) }
        }
    }
}
