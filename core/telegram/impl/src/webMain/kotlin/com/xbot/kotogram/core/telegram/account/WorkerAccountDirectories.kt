@file:OptIn(ExperimentalWasmJsInterop::class)

package com.xbot.kotogram.core.telegram.account

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.di.TelegramDataDirectory
import com.xbot.kotogram.core.telegram.extensions.awaitJs
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.JsArray
import kotlin.js.JsException
import kotlin.js.JsString
import kotlin.js.Promise
import kotlin.js.js

// Workaround: TDLib's Web Worker owns these files, so the page only names them; destroy and logOut delete them.
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class WorkerAccountDirectories(
    @TelegramDataDirectory private val root: String,
) : AccountDirectories {
    // Workaround: DataStore keeps a web storage as a file in the OPFS root, whose names can't hold a slash.
    private val storagePrefix = "kotogram-${root.substringAfterLast('/')}-account-"

    override fun database(id: AccountRecordId): String = "$root/account-${id.value}/db"

    // Workaround: the worker keeps only /tdlib in IndexedDB, so TDLib's files stay in memory, as in tdweb.
    override fun files(id: AccountRecordId): String = "/files/${root.substringAfterLast('/')}/account-${id.value}"

    override fun storage(
        id: AccountRecordId,
        name: String,
    ): String = "$storagePrefix${id.value}-$name"

    override suspend fun existing(): Set<AccountRecordId> = storageFiles()
        .mapNotNull { it.removePrefix(storagePrefix).substringBefore('-').toLongOrNull() }
        .mapTo(HashSet(), ::AccountRecordId)

    override suspend fun delete(id: AccountRecordId) {
        for (name in storageFiles().filter { it.startsWith("$storagePrefix${id.value}-") }) {
            try {
                removeOpfsFile(name).awaitJs()
            } catch (e: JsException) {
                Logger.e(e) { "An account's storage wasn't deleted" }
            }
        }
    }

    private suspend fun storageFiles(): List<String> = try {
        val names = opfsFileNames().awaitJs()
        (0 until names.length).mapNotNull { names[it]?.toString() }.filter { it.startsWith(storagePrefix) }
    } catch (e: JsException) {
        Logger.w(e) { "The OPFS can't be listed" }
        emptyList()
    }
}

private fun opfsFileNames(): Promise<JsArray<JsString>> = js(
    """(async () => {
        const root = await navigator.storage.getDirectory();
        const names = [];
        for await (const name of root.keys()) names.push(name);
        return names;
    })()""",
)

@Suppress("UnusedParameter")
private fun removeOpfsFile(name: String): Promise<JsAny?> =
    js("navigator.storage.getDirectory().then((root) => root.removeEntry(name))")
