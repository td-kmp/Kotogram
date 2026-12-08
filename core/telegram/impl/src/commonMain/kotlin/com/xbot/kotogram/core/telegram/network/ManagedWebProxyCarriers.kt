package com.xbot.kotogram.core.telegram.network

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.ProcessWebProxyCarrierMessage
import io.xbot.tdlib.api.ReportWebProxyCarrierError
import io.xbot.tdlib.api.TdFunction
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateWebProxyCarrierClosed
import io.xbot.tdlib.api.UpdateWebProxyCarrierData
import io.xbot.tdlib.api.UpdateWebProxyCarrierOpened
import io.xbot.tdlib.api.WebProxyCarrier
import io.xbot.tdlib.api.WebProxyCarrierError
import io.xbot.tdlib.api.WebProxyCarrierErrorPaused
import io.xbot.tdlib.api.WebProxyCarrierErrorRefused
import io.xbot.tdlib.api.WebProxyCarrierErrorUnsupported
import io.xbot.tdlib.api.WebProxyCarrierMessage
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

// Adapted from Telegram for iOS's WebProxyTransport: TDLib frames the streams and asks the app only for the page.
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
class ManagedWebProxyCarriers(
    private val client: TdClient,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val store: AccountStore,
    private val bindings: ApplicationBindings,
    private val wakeupManager: DefaultSharedWakeupManager,
) : ManagedOperation {
    override fun start() {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            val pages = HashMap<Int, WebProxyCarrierPage>()
            try {
                store.actionsOf<Update>().collect { update ->
                    when (update) {
                        is UpdateWebProxyCarrierOpened -> {
                            pages.remove(update.carrier.id)?.close()
                            open(update.carrier)?.let { pages[update.carrier.id] = it }
                        }

                        is UpdateWebProxyCarrierData -> pages[update.carrierId]?.deliver(update.data)

                        is UpdateWebProxyCarrierClosed -> pages.remove(update.carrierId)?.close()

                        else -> Unit
                    }
                }
            } finally {
                pages.values.forEach(WebProxyCarrierPage::close)
            }
        }
    }

    private suspend fun open(carrier: WebProxyCarrier): WebProxyCarrierPage? {
        val host = bindings.webProxyCarrierHost ?: UnsupportedWebProxyCarrierHost
        // Adapted from the relay's IOS.md and ANDROID.md: no carrier for a ping, and none in the background.
        val refusal = when {
            carrier.isTemporary -> WebProxyCarrierErrorRefused
            !host.isSupported() -> WebProxyCarrierErrorUnsupported
            !wakeupManager.inForeground.value -> WebProxyCarrierErrorPaused
            else -> null
        }
        if (refusal != null) {
            send(ReportWebProxyCarrierError(carrierId = carrier.id, error = refusal))
            return null
        }
        return host.open(carrier, Events(carrier.id))
    }

    // Workaround: TDLib takes a carrier's messages in the page's order, so they are queued in order, not awaited.
    private fun send(function: TdFunction<*>) {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            client.request(function).onLeft { Logger.e { "A web proxy carrier request failed: $it" } }
        }
    }

    private inner class Events(
        private val carrierId: Int,
    ) : WebProxyCarrierEvents {
        override fun onMessage(message: WebProxyCarrierMessage) =
            send(ProcessWebProxyCarrierMessage(carrierId = carrierId, message = message))

        override fun onFailure(error: WebProxyCarrierError) =
            send(ReportWebProxyCarrierError(carrierId = carrierId, error = error))
    }
}
