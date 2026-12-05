package com.xbot.kotogram.core.telegram.resources

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.store.message
import io.xbot.tdlib.api.CancelDownloadFile
import io.xbot.tdlib.api.DownloadFile
import io.xbot.tdlib.api.DownloadedFileCounts
import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.FileDownload
import io.xbot.tdlib.api.GetFile
import io.xbot.tdlib.api.LocalFile
import io.xbot.tdlib.api.RemoteFile
import io.xbot.tdlib.api.UpdateFile
import io.xbot.tdlib.api.UpdateFileAddedToDownloads
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultFileRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-files").toString()
    private val tdLib = FakeTdLib()
    private val remote = File(
        id = 7,
        size = 100,
        expectedSize = 100,
        local = LocalFile(canBeDownloaded = true),
        remote = RemoteFile(id = "remote", uniqueId = "unique", isUploadingCompleted = true, uploadedSize = 100),
    )

    @Test
    fun aFilesStatusFollowsTdlib() = runTelegram(tdLib, root) {
        tdLib.files[remote.id] = remote
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        coroutineScope {
            val statuses = account.koinScope.get<FileRepository>().status(remote).stateIn(this)
            awaitCondition { tdLib.requestsOf(client).any { it is GetFile } }
            assertEquals(MediaResourceStatus.Remote(progress = 0f), statuses.value)

            tdLib.sendUpdate(client, UpdateFile(downloading(50)))
            statuses.first { it == MediaResourceStatus.Fetching(isActive = true, progress = 0.5f) }

            tdLib.sendUpdate(client, UpdateFile(downloaded()))
            statuses.first { it == MediaResourceStatus.Local }
            coroutineContext.cancelChildren()
        }
    }

    @Test
    fun aStaleFileShowsWhatTdlibHasNow() = runTelegram(tdLib, root) {
        tdLib.files[remote.id] = downloaded()
        val account = signIn(userId = 1)

        account.koinScope.get<FileRepository>().status(remote).first { it == MediaResourceStatus.Local }
    }

    @Test
    fun aPausedDownloadIsPaused() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val statuses = account.koinScope.get<FileRepository>().status(remote)

        tdLib.sendUpdate(
            client,
            UpdateFile(
                downloading(30).let {
                    it.copy(local = it.local.copy(isDownloadingActive = false))
                },
            ),
        )
        tdLib.sendUpdate(
            client,
            UpdateFileAddedToDownloads(
                FileDownload(fileId = remote.id, message = message(1), addDate = 1, completeDate = 0, isPaused = true),
                DownloadedFileCounts(pausedCount = 1),
            ),
        )

        statuses.first { it == MediaResourceStatus.Paused(progress = 0.3f) }
        assertEquals(1, account.koinScope.get<DownloadsRepository>().counts.first { it != null }?.pausedCount)
    }

    @Test
    fun anUploadShowsItsProgress() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val uploading = downloaded().copy(remote = RemoteFile(isUploadingActive = true, uploadedSize = 25))

        tdLib.sendUpdate(clientOf(account.id), UpdateFile(uploading))

        account.koinScope.get<FileRepository>().status(remote)
            .first { it == MediaResourceStatus.Fetching(isActive = true, progress = 0.25f) }
    }

    @Test
    fun aDownloadWaitsForTdlibToFinishIt() = runTelegram(tdLib, root) {
        tdLib.files[remote.id] = remote
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val repository = account.koinScope.get<FileRepository>()
        coroutineScope {
            val download = async { repository.downloadFile(remote, FilePriority.Image) }
            awaitCondition { tdLib.requestsOf(client).any { it is DownloadFile } }

            tdLib.sendUpdate(client, UpdateFile(downloaded()))

            assertEquals(true, download.await().getOrNull()?.local?.isDownloadingCompleted)
        }
    }

    @Test
    fun aDownloadStoppedElsewhereEndsWithAnError() = runTelegram(tdLib, root) {
        tdLib.files[remote.id] = remote
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val repository = account.koinScope.get<FileRepository>()
        coroutineScope {
            val download = async { repository.downloadFile(remote, FilePriority.Image) }
            awaitCondition { tdLib.requestsOf(client).any { it is DownloadFile } }

            repository.cancelDownloadFile(remote)

            assertTrue(download.await().isLeft())
        }
    }

    @Test
    fun theDownloadIsCancelledWhenTheLastOneWaitingLeaves() = runTelegram(tdLib, root) {
        tdLib.files[remote.id] = remote
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val repository = account.koinScope.get<FileRepository>()
        coroutineScope {
            val first = launch { repository.downloadFile(remote, FilePriority.Image) }
            val second = launch { repository.downloadFile(remote, FilePriority.Image) }
            awaitCondition { tdLib.requestsOf(client).count { it is DownloadFile } == 2 }

            first.cancel()
            first.join()
            assertEquals(0, tdLib.requestsOf(client).count { it is CancelDownloadFile })

            second.cancel()
            second.join()
            awaitCondition { tdLib.requestsOf(client).count { it is CancelDownloadFile } == 1 }
        }
    }

    private fun downloading(percent: Int) = remote.copy(
        local = remote.local.copy(isDownloadingActive = true, downloadedSize = percent.toLong()),
    )

    private fun downloaded() = remote.copy(
        local = remote.local.copy(isDownloadingCompleted = true, downloadedSize = 100, path = "/tmp/file"),
    )
}
