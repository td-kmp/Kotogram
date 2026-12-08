package com.xbot.kotogram.core.telegram.account

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

// Adapted from TelegramCore's removeUnusedAccountDirectories.
@Inject
@SingleIn(AppScope::class)
class UnusedAccountDirectories(
    private val directories: AccountDirectories,
) {
    suspend fun remove(records: AccountRecords) {
        val used = records.records.mapTo(HashSet()) { it.id } + listOfNotNull(records.currentAuth?.id)
        (directories.existing() - used).forEach { directories.delete(it) }
    }
}
