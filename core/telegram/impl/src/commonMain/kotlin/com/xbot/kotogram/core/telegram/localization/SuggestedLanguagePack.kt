package com.xbot.kotogram.core.telegram.localization

import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import io.xbot.tdlib.api.OptionValueString
import io.xbot.tdlib.api.UpdateOption
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal class SuggestedLanguagePack : ManagedOperation {
    val languagePackId: StateFlow<String>
        field = MutableStateFlow("")

    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            instance.client.updatesOf<UpdateOption>().collect { update ->
                if (update.name == SUGGESTED_LANGUAGE_PACK_ID) {
                    languagePackId.value = (update.value as? OptionValueString)?.value.orEmpty()
                }
            }
        }
    }

    private companion object {
        const val SUGGESTED_LANGUAGE_PACK_ID = "suggested_language_pack_id"
    }
}
