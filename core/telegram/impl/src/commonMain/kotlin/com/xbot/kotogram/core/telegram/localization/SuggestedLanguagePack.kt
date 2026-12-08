package com.xbot.kotogram.core.telegram.localization

import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ExposeImplBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.OptionValueString
import io.xbot.tdlib.api.UpdateOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@ExposeImplBinding
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
class SuggestedLanguagePack(
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val store: AccountStore,
) : ManagedOperation {
    val languagePackId: StateFlow<String>
        field = MutableStateFlow("")

    override fun start() {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            store.actionsOf<UpdateOption>().collect { update ->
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
