package com.xbot.kotogram.core.telegram.account

// Adapted from TelegramCore's removeUnusedAccountDirectories.
internal class UnusedAccountDirectories(
    private val directories: AccountDirectories,
) {
    suspend fun remove(records: AccountRecords) {
        val used = records.records.mapTo(HashSet()) { it.id } + listOfNotNull(records.currentAuth?.id)
        (directories.existing() - used).forEach { directories.delete(it) }
    }
}
