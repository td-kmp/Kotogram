package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.store.message
import io.xbot.tdlib.api.ConnectionStateConnecting
import io.xbot.tdlib.api.DeleteMessages
import io.xbot.tdlib.api.DownloadedFileCounts
import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.FileDownload
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.LocalFile
import io.xbot.tdlib.api.MessagePhoto
import io.xbot.tdlib.api.MessageSendingStatePending
import io.xbot.tdlib.api.NetworkTypeWiFi
import io.xbot.tdlib.api.Photo
import io.xbot.tdlib.api.PhotoSize
import io.xbot.tdlib.api.RemoteFile
import io.xbot.tdlib.api.SetNetworkType
import io.xbot.tdlib.api.ToggleAllDownloadsArePaused
import io.xbot.tdlib.api.UpdateFile
import io.xbot.tdlib.api.UpdateFileAddedToDownloads
import io.xbot.tdlib.api.UpdateFileDownloads
import io.xbot.tdlib.api.UpdateMessageSendSucceeded
import io.xbot.tdlib.api.UpdateNewMessage
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertTrue

class BackgroundWorkTest {
    private val root = Files.createTempDirectory("kotogram-background").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aMediaMessageBeingSentIsATransferWithItsProgress() = runTelegram(tdLib, root) {
        val client = clientOf(signIn(userId = 1).id)
        val work = koin.get<SharedWakeupManager>().backgroundWork

        tdLib.sendUpdate(client, UpdateNewMessage(photoBeingSent(uploaded = 0)))
        work.first { it == BackgroundWork.Transfers(uploadCount = 1, downloadCount = 0, progress = 0f) }

        tdLib.sendUpdate(client, UpdateFile(photoFile(uploaded = 50)))
        work.first { it == BackgroundWork.Transfers(uploadCount = 1, downloadCount = 0, progress = 0.5f) }

        tdLib.sendUpdate(
            client,
            UpdateMessageSendSucceeded(message = message(SENT, chatId = CHAT), oldMessageId = PENDING),
        )
        work.first { it == BackgroundWork.None }
    }

    @Test
    fun aMessageBeingSentNeedsBackgroundTimeOnlyOnceTheAppHasLeft() = runTelegram(tdLib, root) {
        val client = clientOf(signIn(userId = 1).id)
        val manager = koin.get<DefaultSharedWakeupManager>()
        val pending = message(
            PENDING,
            chatId = CHAT,
            isOutgoing = true,
        ).copy(sendingState = MessageSendingStatePending())

        tdLib.sendUpdate(client, UpdateNewMessage(pending))
        awaitCondition { manager.inForeground.value }
        foreground.value = false
        manager.backgroundWork.first { it == BackgroundWork.Messages(count = 1) }

        foreground.value = true
        manager.backgroundWork.first { it == BackgroundWork.None }
    }

    @Test
    fun aCancelDeletesTheMessagesStillUploadingAndPausesTheDownloads() = runTelegram(tdLib, root) {
        val client = clientOf(signIn(userId = 1).id)
        val manager = koin.get<SharedWakeupManager>()
        tdLib.sendUpdate(client, UpdateNewMessage(photoBeingSent(uploaded = 10)))
        tdLib.sendUpdate(client, UpdateFileDownloads(totalSize = 100, totalCount = 1, downloadedSize = 20))
        tdLib.sendUpdate(
            client,
            UpdateFileAddedToDownloads(
                FileDownload(fileId = 9, message = message(1), addDate = 1, completeDate = 0, isPaused = false),
                DownloadedFileCounts(activeCount = 1),
            ),
        )
        manager.backgroundWork.first { it is BackgroundWork.Transfers && it.uploadCount == 1 && it.downloadCount == 1 }

        manager.cancelTransfers()

        val requests = tdLib.requestsOf(client)
        assertTrue(
            requests.any {
                it is DeleteMessages && it.chatId == CHAT && it.messageIds == [PENDING] && !it.revoke
            },
        )
        assertTrue(requests.any { it is ToggleAllDownloadsArePaused && it.arePaused })
    }

    @Test
    fun backgroundTimeWakesTheNetworkOfAnInstanceThatIsNotReady() = runTelegram(tdLib, root) {
        val client = clientOf(signIn(userId = 1).id)
        tdLib.setConnectionState(client, ConnectionStateConnecting)
        awaitCondition { types(client) > 0 }
        val sent = types(client)

        koin.get<SharedWakeupManager>().backgroundTimeBegan()

        awaitCondition { types(client) > sent }
    }

    private fun types(client: Int) = tdLib.requestsOf(client).count {
        it is SetNetworkType && it.type == NetworkTypeWiFi
    }

    private fun photoBeingSent(uploaded: Long) = message(PENDING, chatId = CHAT, isOutgoing = true).copy(
        sendingState = MessageSendingStatePending(),
        content = MessagePhoto(
            photo = Photo(sizes = [PhotoSize(type = "y", photo = photoFile(uploaded), width = 1280, height = 960)]),
            caption = FormattedText(text = ""),
        ),
    )

    private fun photoFile(uploaded: Long) = File(
        id = PHOTO_FILE,
        size = 100,
        expectedSize = 100,
        local = LocalFile(path = "/tmp/photo.jpg", isDownloadingCompleted = true, downloadedSize = 100),
        remote = RemoteFile(isUploadingActive = true, uploadedSize = uploaded),
    )

    private companion object {
        const val CHAT = 42L
        const val PENDING = 5L
        const val SENT = 6L
        const val PHOTO_FILE = 11
    }
}
