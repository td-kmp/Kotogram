@file:OptIn(ExperimentalWasmJsInterop::class)

package com.xbot.kotogram.core.telegram.resources

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.awaitJs
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import org.w3c.dom.Worker
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.JsException
import kotlin.js.JsString
import kotlin.js.Promise
import kotlin.js.js

// Workaround: WorkerTdLib owns the worker's messages, so the worker's files take a channel of their own.
@Inject
@SingleIn(AppScope::class)
internal class WorkerFiles(
    worker: Worker,
) {
    private val channel = openFilesChannel(worker)

    suspend fun mount(file: JsAny): Either<TelegramError, String> = try {
        mountFile(channel, file).awaitJs().toString().right()
    } catch (e: JsException) {
        Logger.w(e) { "A file wasn't mounted in the worker" }
        TelegramError.Unavailable(e.message ?: "The file can't be opened").left()
    }
}

@Suppress("UnusedParameter")
private fun openFilesChannel(worker: Worker): JsAny = js(
    """(() => {
        const channel = new MessageChannel();
        const pending = new Map();
        let next = 0;
        channel.port1.onmessage = ({ data }) => {
            const call = pending.get(data.id);
            if (!call) return;
            pending.delete(data.id);
            if (data.error) call.reject(new Error(data.error)); else call.resolve(data.path);
        };
        worker.postMessage({ data: { cmd: 'files', port: channel.port2 } }, [channel.port2]);
        return {
            mount: (file) => new Promise((resolve, reject) => {
                const id = next++;
                pending.set(id, { resolve, reject });
                channel.port1.postMessage({ id, file });
            }),
        };
    })()""",
)

@Suppress("UnusedParameter")
private fun mountFile(
    channel: JsAny,
    file: JsAny,
): Promise<JsString> = js("channel.mount(file)")
