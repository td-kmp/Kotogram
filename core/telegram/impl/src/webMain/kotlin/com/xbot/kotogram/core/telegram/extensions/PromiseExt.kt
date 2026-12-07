@file:OptIn(ExperimentalWasmJsInterop::class)

package com.xbot.kotogram.core.telegram.extensions

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.JsException
import kotlin.js.JsPromiseError
import kotlin.js.Promise
import kotlin.js.js

// Workaround: kotlinx-coroutines' await makes a rejection a plain Exception; rethrown from JS it is a JsException.
internal suspend fun <T : JsAny?> Promise<T>.awaitJs(): T = suspendCancellableCoroutine { continuation ->
    then(
        onFulfilled = { value ->
            continuation.resume(value)
            null
        },
        onRejected = { error ->
            continuation.resumeWithException(thrown(error))
            null
        },
    )
}

private fun thrown(error: JsPromiseError): Throwable = try {
    rethrow(error)
    IllegalStateException("A rejected promise threw nothing")
} catch (e: JsException) {
    e
}

@Suppress("UnusedParameter")
private fun rethrow(error: JsPromiseError): Unit = js("{ throw error; }")
