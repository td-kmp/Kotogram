@file:OptIn(ExperimentalWasmJsInterop::class, ExperimentalEncodingApi::class)

package com.xbot.kotogram.core.telegram.resources

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.account.AccountDirectories
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.extensions.awaitJs
import dev.zacsweers.metro.Inject
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.JsBoolean
import kotlin.js.JsException
import kotlin.js.JsString
import kotlin.js.Promise
import kotlin.js.js

// Adapted from tdweb's InboundFileSystem: a finished download's data, kept in OPFS under its remote id.
@Inject
internal class WebFileCache(
    private val accountId: AccountRecordId,
    private val directories: AccountDirectories,
) {
    suspend fun contains(uniqueId: String): Boolean = try {
        hasOpfsFile(name(uniqueId)).awaitJs().toBoolean()
    } catch (e: JsException) {
        Logger.w(e) { "A cached file can't be checked" }
        false
    }

    suspend fun read(uniqueId: String): ByteArray? = try {
        readOpfsFile(name(uniqueId)).awaitJs()?.let { Base64.decode(it.toString()) }
    } catch (e: JsException) {
        Logger.w(e) { "A cached file can't be read" }
        null
    } catch (e: IllegalArgumentException) {
        Logger.w(e) { "A cached file is damaged" }
        null
    }

    suspend fun write(
        uniqueId: String,
        data: ByteArray,
    ): Boolean = try {
        writeOpfsFile(name(uniqueId), Base64.encode(data)).awaitJs()
        true
    } catch (e: JsException) {
        Logger.w(e) { "A file can't be cached" }
        false
    }

    private fun name(uniqueId: String): String = directories.storage(accountId, "file-$uniqueId")
}

@Suppress("UnusedParameter")
private fun hasOpfsFile(name: String): Promise<JsBoolean> = js(
    """navigator.storage.getDirectory()
        .then((root) => root.getFileHandle(name))
        .then((handle) => handle.getFile())
        .then((file) => file.size > 0, (e) => { if (e.name === 'NotFoundError') return false; throw e; })""",
)

@Suppress("UnusedParameter")
private fun readOpfsFile(name: String): Promise<JsString?> = js(
    """navigator.storage.getDirectory()
        .then((root) => root.getFileHandle(name))
        .then((handle) => handle.getFile())
        .then((file) => file.size === 0 ? null : new Promise((resolve, reject) => {
            const reader = new FileReader();
            reader.onload = () => resolve(reader.result.slice(reader.result.indexOf(',') + 1));
            reader.onerror = () => reject(reader.error);
            reader.readAsDataURL(file);
        }), (e) => { if (e.name === 'NotFoundError') return null; throw e; })""",
)

// Workaround: OPFS creates the entry before its data is written, so a failed write must not leave it empty.
@Suppress("UnusedParameter")
private fun writeOpfsFile(
    name: String,
    data: String,
): Promise<JsAny?> = js(
    """navigator.storage.getDirectory().then(async (root) => {
        const handle = await root.getFileHandle(name, { create: true });
        try {
            const binary = atob(data);
            const bytes = new Uint8Array(binary.length);
            for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
            const writable = await handle.createWritable();
            await writable.write(bytes);
            await writable.close();
        } catch (e) {
            await root.removeEntry(name).catch(() => {});
            throw e;
        }
    })""",
)
