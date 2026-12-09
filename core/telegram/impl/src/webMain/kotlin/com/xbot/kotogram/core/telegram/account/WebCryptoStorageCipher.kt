@file:OptIn(ExperimentalWasmJsInterop::class, ExperimentalEncodingApi::class)

package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.extensions.awaitJs
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.JsException
import kotlin.js.JsString
import kotlin.js.Promise
import kotlin.js.js

// Adapted from the WebCrypto API's guide: an AES-GCM key the page can't read, kept by IndexedDB.
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class WebCryptoStorageCipher : StorageCipher {
    private val mutex = Mutex()
    private var key: JsAny? = null

    override suspend fun isAvailable(): Boolean = hasWebCrypto()

    override suspend fun encrypt(plaintext: ByteArray): ByteArray {
        val key = key()
        return try {
            Base64.decode(encryptBase64(key, Base64.encode(plaintext)).awaitJs().toString())
        } catch (e: JsException) {
            throw StorageCipherException("A storage can't be encrypted", e)
        }
    }

    override suspend fun decrypt(ciphertext: ByteArray): ByteArray {
        val key = key()
        return try {
            Base64.decode(decryptBase64(key, Base64.encode(ciphertext)).awaitJs().toString())
        } catch (e: JsException) {
            throw StorageCipherException("A storage doesn't open with its key", e, isDataLost = true)
        }
    }

    private suspend fun key(): JsAny = mutex.withLock { key ?: loaded().also { key = it } }

    private suspend fun loaded(): JsAny = try {
        loadKey().awaitJs()
    } catch (e: JsException) {
        throw StorageCipherException("The storage key can't be loaded", e)
    }
}

private fun hasWebCrypto(): Boolean =
    js("typeof indexedDB !== 'undefined' && !!(globalThis.crypto && globalThis.crypto.subtle)")

private fun loadKey(): Promise<JsAny> = js(
    """(async () => {
        const request = (target) => new Promise((resolve, reject) => {
            target.onsuccess = () => resolve(target.result);
            target.onerror = () => reject(target.error);
        });
        const opening = indexedDB.open('kotogram-secrets', 1);
        opening.onupgradeneeded = () => opening.result.createObjectStore('keys');
        const database = await request(opening);
        let key = await request(database.transaction('keys').objectStore('keys').get('bot-storage'));
        if (!key) {
            key = await crypto.subtle.generateKey({ name: 'AES-GCM', length: 256 }, false, ['encrypt', 'decrypt']);
            await request(database.transaction('keys', 'readwrite').objectStore('keys').put(key, 'bot-storage'));
        }
        database.close();
        return key;
    })()""",
)

@Suppress("UnusedParameter")
private fun encryptBase64(
    key: JsAny,
    data: String,
): Promise<JsString> = js(
    """(async () => {
        const plaintext = Uint8Array.from(atob(data), (c) => c.charCodeAt(0));
        const iv = crypto.getRandomValues(new Uint8Array(12));
        const sealed = new Uint8Array(await crypto.subtle.encrypt({ name: 'AES-GCM', iv }, key, plaintext));
        const result = new Uint8Array(iv.length + sealed.length);
        result.set(iv);
        result.set(sealed, iv.length);
        let text = '';
        for (let i = 0; i < result.length; i++) text += String.fromCharCode(result[i]);
        return btoa(text);
    })()""",
)

@Suppress("UnusedParameter")
private fun decryptBase64(
    key: JsAny,
    data: String,
): Promise<JsString> = js(
    """(async () => {
        const sealed = Uint8Array.from(atob(data), (c) => c.charCodeAt(0));
        const iv = sealed.subarray(0, 12);
        const plaintext = new Uint8Array(await crypto.subtle.decrypt({ name: 'AES-GCM', iv }, key, sealed.subarray(12)));
        let text = '';
        for (let i = 0; i < plaintext.length; i++) text += String.fromCharCode(plaintext[i]);
        return btoa(text);
    })()""",
)
