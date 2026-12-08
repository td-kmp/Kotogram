package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

@Inject
class AccountStartup(
    private val store: AccountStore,
    private val followers: Set<ManagedOperation>,
    private val options: InstanceOptions,
    private val database: AccountDatabase,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
) {
    internal fun start() {
        store.start()
        followers.forEach(ManagedOperation::start)
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            options.startSending()
            database.open()
        }
    }
}
