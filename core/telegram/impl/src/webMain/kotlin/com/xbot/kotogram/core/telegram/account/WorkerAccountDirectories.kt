package com.xbot.kotogram.core.telegram.account

import kotlinx.browser.localStorage

// Workaround: TDLib's Web Worker owns these files, so the page only names them; destroy and logOut delete them.
internal class WorkerAccountDirectories(
    private val root: String,
) : AccountDirectories {
    private val storagePrefix = "kotogram/${root.substringAfterLast('/')}/account-"

    override fun database(id: AccountRecordId): String = "$root/account-${id.value}/db"

    override fun files(id: AccountRecordId): String = "$root/account-${id.value}/files"

    override fun storage(
        id: AccountRecordId,
        name: String,
    ): String = "$storagePrefix${id.value}/$name"

    override suspend fun existing(): Set<AccountRecordId> = storageKeys()
        .mapNotNull { it.removePrefix(storagePrefix).substringBefore('/').toLongOrNull() }
        .mapTo(HashSet(), ::AccountRecordId)

    override suspend fun delete(id: AccountRecordId) {
        storageKeys().filter { it.startsWith("$storagePrefix${id.value}/") }.forEach(localStorage::removeItem)
    }

    private fun storageKeys(): List<String> =
        (0 until localStorage.length).mapNotNull { localStorage.key(it) }.filter { it.startsWith(storagePrefix) }
}
