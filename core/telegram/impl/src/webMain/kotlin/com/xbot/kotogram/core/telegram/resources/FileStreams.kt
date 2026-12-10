@file:OptIn(ExperimentalWasmJsInterop::class, ExperimentalEncodingApi::class)

package com.xbot.kotogram.core.telegram.resources

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.extensions.awaitJs
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.File
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.JsException
import kotlin.js.JsString
import kotlin.js.Promise
import kotlin.js.js

// Adapted from Telegram Web A's progressive streaming: a service worker asks the page that runs TDLib for parts.
@Inject
@SingleIn(AppScope::class)
internal class FileStreams {
    private val scope = MainScope()
    private val sources = HashMap<Long, StreamSource>()
    private var registration: Deferred<String?>? = null

    suspend fun url(
        account: AccountRecordId,
        file: File,
        mimeType: String,
        source: StreamSource,
    ): Either<TelegramError, String> {
        sources[account.value] = source
        val base = (registration ?: scope.async { register() }.also { registration = it }).await()
            ?: return TelegramError.Unavailable("The browser runs no service worker here").left()
        val size = file.size.takeIf { it > 0 } ?: file.expectedSize
        return "${base}kotogram-stream/${account.value}/${file.id}?size=$size&mime=${encodeUriComponent(mimeType)}"
            .right()
    }

    fun remove(account: AccountRecordId) {
        sources.remove(account.value)
    }

    private suspend fun register(): String? = try {
        registerStreamWorker(::answer).awaitJs()?.toString()
            .also { if (it == null) Logger.w { "The stream worker doesn't control the page" } }
    } catch (e: JsException) {
        Logger.w(e) { "The stream worker wasn't registered" }
        null
    }

    private fun answer(
        account: String,
        fileId: Int,
        start: Double,
        end: Double,
        port: JsAny,
    ) {
        val source = account.toLongOrNull()?.let(sources::get)
        if (source == null) {
            postStreamError(port, "The account isn't open")
            return
        }
        scope.launch {
            source.part(fileId, start.toLong(), end.toLong()).fold(
                ifLeft = { postStreamError(port, it.toString()) },
                ifRight = {
                    postStreamPart(
                        port,
                        Base64.encode(it.data),
                        it.start.toDouble(),
                        it.end.toDouble(),
                        it.size.toDouble(),
                    )
                },
            )
        }
    }
}

// Adapted from Web A's setupServiceWorker: a page left uncontrolled, as by a hard reload, asks the worker to claim it.
@Suppress("UnusedParameter")
private fun registerStreamWorker(onPart: (String, Int, Double, Double, JsAny) -> Unit): Promise<JsString?> = js(
    """(async () => {
        navigator.serviceWorker.addEventListener('message', (event) => {
            const request = event.data && event.data.kotogramStreamPart;
            if (!request || !event.ports[0]) return;
            onPart(String(request.account), request.fileId, request.start, request.end, event.ports[0]);
        });
        const registration = await navigator.serviceWorker.register(
            new URL('kotogram-stream-worker/sw.js', import.meta.url),
        );
        const ready = await navigator.serviceWorker.ready;
        if (!navigator.serviceWorker.controller && ready.active) {
            await new Promise((resolve) => {
                const finish = () => {
                    clearTimeout(timeout);
                    navigator.serviceWorker.removeEventListener('controllerchange', finish);
                    resolve();
                };
                const timeout = setTimeout(finish, 3000);
                navigator.serviceWorker.addEventListener('controllerchange', finish);
                ready.active.postMessage({ type: 'claimClient' });
            });
        }
        return navigator.serviceWorker.controller ? registration.scope : null;
    })()""",
)

@Suppress("UnusedParameter")
private fun postStreamPart(
    port: JsAny,
    data: String,
    start: Double,
    end: Double,
    size: Double,
): Unit = js(
    """{
        const binary = atob(data);
        const bytes = new Uint8Array(binary.length);
        for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
        port.postMessage({ data: bytes.buffer, start, end, size }, [bytes.buffer]);
    }""",
)

@Suppress("UnusedParameter")
private fun postStreamError(
    port: JsAny,
    message: String,
): Unit = js("port.postMessage({ error: message })")

@Suppress("UnusedParameter")
private fun encodeUriComponent(value: String): String = js("encodeURIComponent(value)")
