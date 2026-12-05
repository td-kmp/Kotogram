package com.xbot.kotogram.core.telegram.account

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.extensions.request
import io.xbot.tdlib.api.OptionValue
import io.xbot.tdlib.api.SetOption
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

internal class InstanceOptions(
    private val owners: List<TdlibOptions>,
) {
    suspend fun startSending(instance: TdlibInstance) {
        if (owners.isEmpty()) return
        val firstQueued = CompletableDeferred<Unit>()
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            var sent = emptyMap<String, OptionValue>()
            combine(owners.map(TdlibOptions::options)) { all -> all.reduce(Map<String, OptionValue>::plus) }
                .collect { options ->
                    for ((key, value) in options) {
                        if (sent[key] != value) queue(instance, key, value)
                    }
                    sent = options
                    firstQueued.complete(Unit)
                }
        }
        firstQueued.await()
    }

    // Workaround: TDLib answers options only after setTdlibParameters, so they are queued in order, not awaited.
    private fun queue(
        instance: TdlibInstance,
        name: String,
        value: OptionValue,
    ) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            instance.client.request(SetOption(name = name, value = value)).onLeft {
                Logger.e { "Option $name wasn't set for account ${instance.id.value}: $it" }
            }
        }
    }
}
