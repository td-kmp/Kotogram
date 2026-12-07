package com.xbot.kotogram.core.telegram.account

import io.xbot.tdlib.api.AccentColor
import io.xbot.tdlib.api.AcceptTermsOfService
import io.xbot.tdlib.api.ChatPhoto
import io.xbot.tdlib.api.ChatPhotos
import io.xbot.tdlib.api.EmojiStatus
import io.xbot.tdlib.api.EmojiStatusTypeCustomEmoji
import io.xbot.tdlib.api.EmojiStatuses
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GetRecentEmojiStatuses
import io.xbot.tdlib.api.GetUserProfilePhotos
import io.xbot.tdlib.api.TermsOfService
import io.xbot.tdlib.api.UpdateAccentColors
import io.xbot.tdlib.api.UpdateTermsOfService
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultAccountDataRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-account-data").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun palettesAndTermsFollowTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = ME)
        val client = clientOf(account.id)
        val data = account.koinScope.get<AccountDataRepository>()

        tdLib.sendUpdate(client, UpdateAccentColors(colors = [AccentColor(id = 7)], availableAccentColorIds = [7]))
        tdLib.sendUpdate(client, UpdateTermsOfService("terms", TermsOfService(text = FormattedText(text = "Be nice"))))
        data.accentColors.first { it?.availableAccentColorIds == listOf(7) }
        data.termsOfService.first { it?.termsOfServiceId == "terms" }
        data.acceptTermsOfService("terms")

        data.termsOfService.first { it == null }
        assertTrue(AcceptTermsOfService("terms") in tdLib.requestsOf(client))
    }

    @Test
    fun aSetStatusGoesOnTopOfTheRecentOnes() = runTelegram(tdLib, root) {
        val account = signIn(userId = ME)
        tdLib.results[GetRecentEmojiStatuses] = EmojiStatuses(emojiStatuses = [status(1), status(2)])
        val data = account.koinScope.get<AccountDataRepository>()

        watching(data.recentEmojiStatuses()) { recent ->
            recent.first { it?.size == 2 }
            data.setEmojiStatus(status(2))
            recent.first { it == listOf(status(2), status(1)) }
            data.clearRecentEmojiStatuses()

            recent.first { it?.isEmpty() == true }
        }
    }

    @Test
    fun aDeletedPhotoLeavesTheProfilesPhotos() = runTelegram(tdLib, root) {
        val account = signIn(userId = ME)
        tdLib.results[GetUserProfilePhotos(userId = ME, limit = 50)] =
            ChatPhotos(totalCount = 2, photos = [ChatPhoto(id = 10), ChatPhoto(id = 11)])
        val data = account.koinScope.get<AccountDataRepository>()

        val photos = data.userProfilePhotosContext(ME)
        photos.state.first { it.items.size == 2 }
        data.deleteProfilePhoto(10)

        photos.state.first { state -> state.items.map { it.id } == [11L] }
        assertEquals(1, photos.totalCount.value)
        photos.close()
    }

    private fun status(customEmojiId: Long) =
        EmojiStatus(type = EmojiStatusTypeCustomEmoji(customEmojiId = customEmojiId))

    private companion object {
        const val ME = 1L
    }
}
