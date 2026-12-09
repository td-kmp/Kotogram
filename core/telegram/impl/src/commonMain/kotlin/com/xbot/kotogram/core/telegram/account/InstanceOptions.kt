package com.xbot.kotogram.core.telegram.account

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import io.xbot.tdlib.api.OptionValue
import io.xbot.tdlib.api.SetOption
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@Inject
class InstanceOptions(
    private val owners: Set<TdlibOptions>,
    private val client: AccountClient,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val accountId: AccountRecordId,
) {
    internal suspend fun startSending() {
        if (owners.isEmpty()) return
        val firstQueued = CompletableDeferred<Unit>()
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            var sent = emptyMap<String, OptionValue>()
            combine(owners.map(TdlibOptions::options)) { all -> all.reduce(Map<String, OptionValue>::plus) }
                .collect { options ->
                    for ((key, value) in options) {
                        if (sent[key] != value) queue(key, value)
                    }
                    sent = options
                    firstQueued.complete(Unit)
                }
        }
        firstQueued.await()
    }

    // Workaround: TDLib answers options only after setTdlibParameters, so they are queued in order, not awaited.
    private fun queue(
        name: String,
        value: OptionValue,
    ) {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            client.request(SetOption(name = name, value = value)).onLeft {
                Logger.e { "Option $name wasn't set for account ${accountId.value}: $it" }
            }
        }
    }
}
