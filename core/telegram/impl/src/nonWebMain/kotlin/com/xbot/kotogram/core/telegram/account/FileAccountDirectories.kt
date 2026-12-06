package com.xbot.kotogram.core.telegram.account

import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

internal class FileAccountDirectories(
    private val root: String,
) : AccountDirectories {
    override fun database(id: AccountRecordId): String = "${directory(id)}/db"

    override fun files(id: AccountRecordId): String = "${directory(id)}/files"

    override fun storage(
        id: AccountRecordId,
        name: String,
    ): String = "${directory(id)}/$name"

    override suspend fun existing(): Set<AccountRecordId> {
        val root = Path(root)
        if (!SystemFileSystem.exists(root)) return emptySet()
        return SystemFileSystem.list(root).mapNotNullTo(HashSet()) { path ->
            if (path.name.startsWith(
                    PREFIX,
                )
            ) path.name.removePrefix(PREFIX).toLongOrNull()?.let(::AccountRecordId) else null
        }
    }

    override suspend fun delete(id: AccountRecordId) = deleteRecursively(Path(directory(id)))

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
