package com.xbot.kotogram.feature.language.data.account

import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.feature.language.data.repository.DefaultLanguageRepository
import io.xbot.tdlib.api.UpdateLanguagePackStrings
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

internal class LanguagePackUpdates(
    private val languages: DefaultLanguageRepository,
) : ManagedOperation {
    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            instance.client.updatesOf<UpdateLanguagePackStrings>().collect { languages.onStringsChanged(it) }
        }
    }
}
