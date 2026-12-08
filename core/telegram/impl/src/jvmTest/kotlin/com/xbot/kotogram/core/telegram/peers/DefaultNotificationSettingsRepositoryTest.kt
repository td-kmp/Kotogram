package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.ChatNotificationSettings
import io.xbot.tdlib.api.NotificationSettingsScopePrivateChats
import io.xbot.tdlib.api.ReactionNotificationSettings
import io.xbot.tdlib.api.ReactionNotificationSourceAll
import io.xbot.tdlib.api.ReactionNotificationSourceContacts
import io.xbot.tdlib.api.ReactionNotificationSourceNone
import io.xbot.tdlib.api.ScopeNotificationSettings
import io.xbot.tdlib.api.SetChatNotificationSettings
import io.xbot.tdlib.api.UpdateReactionNotificationSettings
import io.xbot.tdlib.api.UpdateSavedNotificationSounds
import io.xbot.tdlib.api.UpdateScopeNotificationSettings
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertTrue

class DefaultNotificationSettingsRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-notification-settings").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theSettingsFollowTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val repository = account.test.notificationSettingsRepository
        val muted = ScopeNotificationSettings(muteFor = MUTE_FOREVER)
        val reactions = ReactionNotificationSettings(
            messageReactionSource = ReactionNotificationSourceAll,
            storyReactionSource = ReactionNotificationSourceContacts,
            pollVoteSource = ReactionNotificationSourceNone,
        )

        tdLib.sendUpdate(client, UpdateScopeNotificationSettings(NotificationSettingsScopePrivateChats, muted))
        tdLib.sendUpdate(client, UpdateReactionNotificationSettings(reactions))
        tdLib.sendUpdate(client, UpdateSavedNotificationSounds(notificationSoundIds = [5, 6]))

        repository.scopeNotificationSettings.first { it[NotificationSettingsScopePrivateChats] == muted }
        repository.reactionNotificationSettings.first { it == reactions }
        repository.savedNotificationSoundIds.first { it == listOf(5L, 6L) }
    }

    @Test
    fun aChatsSettingsGoToTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val settings = ChatNotificationSettings(useDefaultMuteFor = false, muteFor = MUTE_FOREVER)

        account.test.notificationSettingsRepository.setChatNotificationSettings(chatId = 42, settings)

        val request = SetChatNotificationSettings(chatId = 42, notificationSettings = settings)
        assertTrue(request in tdLib.requestsOf(clientOf(account.id)))
    }

    private companion object {
        const val MUTE_FOREVER = Int.MAX_VALUE
    }
}
