package com.xbot.kotogram.core.telegram.account

import io.xbot.tdlib.api.OptionValueBoolean
import io.xbot.tdlib.api.OptionValueInteger
import io.xbot.tdlib.api.UpdateOption
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal class SelfUserOptions : ManagedOperation {
    val userId: StateFlow<Long?>
        field = MutableStateFlow<Long?>(null)

    val isPremium: StateFlow<Boolean>
        field = MutableStateFlow(false)

    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            instance.client.updatesOf<UpdateOption>().collect { update ->
                when (update.name) {
                    MY_ID -> userId.value = (update.value as? OptionValueInteger)?.value
                    IS_PREMIUM -> isPremium.value = (update.value as? OptionValueBoolean)?.value == true
                }
            }
        }
    }

    private companion object {
        const val MY_ID = "my_id"
        const val IS_PREMIUM = "is_premium"
    }
}
