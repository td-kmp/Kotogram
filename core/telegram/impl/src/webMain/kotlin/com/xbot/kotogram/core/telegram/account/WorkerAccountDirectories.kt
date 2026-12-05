package com.xbot.kotogram.core.telegram.account

// Workaround: TDLib's Web Worker owns these files, so the page only names them; destroy and logOut delete them.
internal class WorkerAccountDirectories(
    private val root: String,
) : AccountDirectories {
    override fun database(id: AccountRecordId): String = "$root/account-${id.value}/db"

    override fun files(id: AccountRecordId): String = "$root/account-${id.value}/files"

    override suspend fun existing(): Set<AccountRecordId> = emptySet()

    override suspend fun delete(id: AccountRecordId) = Unit
}
