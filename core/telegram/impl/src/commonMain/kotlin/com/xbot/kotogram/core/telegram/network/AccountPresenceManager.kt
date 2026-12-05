package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.account.TdlibOptions
import io.xbot.tdlib.api.OptionValue
import io.xbot.tdlib.api.OptionValueBoolean
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Adapted from TelegramCore's AccountPresenceManager: TDLib repeats the status itself while online.
internal class AccountPresenceManager(
    instance: TdlibInstance,
    wakeupManager: DefaultSharedWakeupManager,
) : TdlibOptions {
    override val options: Flow<Map<String, OptionValue>> =
        wakeupManager.shouldBeOnline(instance.id).map { mapOf(ONLINE to OptionValueBoolean(it)) }

    private companion object {
        const val ONLINE = "online"
    }
}
