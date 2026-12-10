package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.DownloadedFileCounts
import io.xbot.tdlib.api.UpdateFileDownloads
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentSetOf

internal data class FilesState(
    val pausedFileIds: PersistentSet<Int> = persistentSetOf(),
    val counts: DownloadedFileCounts? = null,
    val totals: UpdateFileDownloads? = null,
) : StoreState()
