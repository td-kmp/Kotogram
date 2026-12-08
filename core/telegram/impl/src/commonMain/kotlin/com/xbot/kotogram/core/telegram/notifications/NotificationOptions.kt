package com.xbot.kotogram.core.telegram.notifications

import com.xbot.kotogram.core.telegram.account.TdlibOptions
import com.xbot.kotogram.core.telegram.di.AccountScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.OptionValue
import io.xbot.tdlib.api.OptionValueInteger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

// Adapted from Telegram X's Tdlib: TDLib's notification API stays off until it is given a number of groups.
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<TdlibOptions>())
class NotificationOptions : TdlibOptions {
    override val options: Flow<Map<String, OptionValue>> = flowOf(
        mapOf(
            GROUP_COUNT_MAX to OptionValueInteger(GROUP_COUNT),
            GROUP_SIZE_MAX to OptionValueInteger(GROUP_SIZE),
        ),
    )

    private companion object {
        const val GROUP_COUNT_MAX = "notification_group_count_max"
        const val GROUP_SIZE_MAX = "notification_group_size_max"
        const val GROUP_COUNT = 25L
        const val GROUP_SIZE = 10L
    }
}
