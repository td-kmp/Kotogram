package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.account.TdlibOptions
import com.xbot.kotogram.core.telegram.di.AccountScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.OptionValue
import io.xbot.tdlib.api.OptionValueBoolean
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Adapted from TelegramCore's AccountPresenceManager: TDLib repeats the status itself while online.
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<TdlibOptions>())
class AccountPresenceManager(
    private val accountId: AccountRecordId,
    wakeupManager: DefaultSharedWakeupManager,
) : TdlibOptions {
    override val options: Flow<Map<String, OptionValue>> =
        wakeupManager.shouldBeOnline(accountId).map { mapOf(ONLINE to OptionValueBoolean(it)) }

    private companion object {
        const val ONLINE = "online"
    }
}
