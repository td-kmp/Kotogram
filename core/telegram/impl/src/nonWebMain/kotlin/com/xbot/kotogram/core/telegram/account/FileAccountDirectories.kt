package com.xbot.kotogram.core.telegram.account

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.di.TelegramDataDirectory
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.io.IOException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class FileAccountDirectories(
    @TelegramDataDirectory private val root: String,
) : AccountDirectories {
    override fun database(id: AccountRecordId): String = "${directory(id)}/db"

    override fun files(id: AccountRecordId): String = "${directory(id)}/files"

    override fun storage(
        id: AccountRecordId,
        name: String,
    ): String = "${directory(id)}/$name"

    override suspend fun existing(): Set<AccountRecordId> = try {
        val root = Path(root)
        val names = if (SystemFileSystem.exists(root)) SystemFileSystem.list(root).map { it.name } else emptyList()
        names.filter { it.startsWith(PREFIX) }
            .mapNotNullTo(HashSet()) { it.removePrefix(PREFIX).toLongOrNull()?.let(::AccountRecordId) }
    } catch (e: IOException) {
        Logger.w(e) { "The accounts' directories can't be listed" }
        emptySet()
    }

    override suspend fun delete(id: AccountRecordId) {
        try {
            deleteRecursively(Path(directory(id)))
        } catch (e: IOException) {
            Logger.e(e) { "Account ${id.value}'s files weren't deleted" }
        }
    }

    private fun directory(id: AccountRecordId) = "$root/$PREFIX${id.value}"

    private fun deleteRecursively(path: Path) {
        if (!SystemFileSystem.exists(path)) return
        if (SystemFileSystem.metadataOrNull(path)?.isDirectory == true) {
            SystemFileSystem.list(path).forEach(::deleteRecursively)
        }
        SystemFileSystem.delete(path, mustExist = false)
    }

    private companion object {
        // Copied from TelegramCore's accountRecordIdPathName.
        const val PREFIX = "account-"
    }
}
