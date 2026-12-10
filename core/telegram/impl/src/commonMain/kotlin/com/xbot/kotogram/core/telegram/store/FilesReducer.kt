package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.FileDownload
import io.xbot.tdlib.api.FoundFileDownloads
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateFileAddedToDownloads
import io.xbot.tdlib.api.UpdateFileDownload
import io.xbot.tdlib.api.UpdateFileDownloads
import io.xbot.tdlib.api.UpdateFileRemovedFromDownloads

internal fun AccountState.reduceFiles(update: Update): AccountState {
    val reduced = files.reduce(update)
    return if (reduced === files) this else copy(files = reduced)
}

private fun FilesState.reduce(update: Update): FilesState = when (update) {
    is UpdateFileAddedToDownloads ->
        pausing(update.fileDownload.fileId, update.fileDownload.isPaused).copy(counts = update.counts)

    is UpdateFileDownload -> pausing(update.fileId, update.isPaused).copy(counts = update.counts)

    is UpdateFileRemovedFromDownloads -> pausing(update.fileId, isPaused = false).copy(counts = update.counts)

    is UpdateFileDownloads -> copy(totals = update)

    else -> this
}

// Workaround: tdlib-kmp#18. An answer can land after a newer update, so it only fills the counts TDLib hasn't pushed.
internal fun FilesState.fillingDownloads(found: FoundFileDownloads): FilesState =
    found.files.fold(this) { files, download: FileDownload -> files.pausing(download.fileId, download.isPaused) }
        .let { if (it.counts == null) it.copy(counts = found.totalCounts) else it }

private fun FilesState.pausing(
    fileId: Int,
    isPaused: Boolean,
): FilesState {
    val paused = if (isPaused) pausedFileIds.adding(fileId) else pausedFileIds.removing(fileId)
    return if (paused === pausedFileIds) this else copy(pausedFileIds = paused)
}
