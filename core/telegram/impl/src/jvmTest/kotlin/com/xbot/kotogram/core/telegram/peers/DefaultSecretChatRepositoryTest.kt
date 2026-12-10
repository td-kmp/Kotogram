package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.account.values
import com.xbot.kotogram.core.telegram.store.chat
import com.xbot.kotogram.core.telegram.store.position
import io.xbot.tdlib.api.ChatListMain
import io.xbot.tdlib.api.ChatTypeSecret
import io.xbot.tdlib.api.CloseSecretChat
import io.xbot.tdlib.api.CreateNewSecretChat
import io.xbot.tdlib.api.SecretChat
import io.xbot.tdlib.api.SecretChatState
import io.xbot.tdlib.api.SecretChatStateClosed
import io.xbot.tdlib.api.SecretChatStateReady
import io.xbot.tdlib.api.UpdateNewChat
import io.xbot.tdlib.api.UpdateSecretChat
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultSecretChatRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-secret-chats").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theMostRecentOpenSecretChatIsTheHighestInTheList() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val repository = account.test.secretChatRepository

        open(client, id = 1, SecretChatStateReady, order = 10)
        open(client, id = 2, SecretChatStateReady, order = 20)
        open(client, id = 3, SecretChatStateClosed, order = 30)

        account.test.peerRepository.chat(chatIdOf(3)).values().first { it != null }

        assertEquals(2, repository.mostRecentSecretChat(PARTNER).first()?.id)
        repository.secretChat(3).first { it?.state == SecretChatStateClosed }
    }

    @Test
    fun creatingAndClosingGoToTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[CreateNewSecretChat(userId = PARTNER)] = secretChatChat(5, order = 0)
        val repository = account.test.secretChatRepository

        assertEquals(chatIdOf(5), repository.createNewSecretChat(PARTNER).getOrNull()?.id)
        repository.closeSecretChat(5)

        assertTrue(CloseSecretChat(secretChatId = 5) in tdLib.requestsOf(client))
    }

    private fun open(
        client: Int,
        id: Int,
        state: SecretChatState,
        order: Long,
    ) {
        tdLib.sendUpdate(client, UpdateSecretChat(SecretChat(id = id, userId = PARTNER, state = state)))
        tdLib.sendUpdate(client, UpdateNewChat(secretChatChat(id, order)))
    }

    private fun secretChatChat(
        id: Int,
        order: Long,
    ) = chat(chatIdOf(id), positions = if (order > 0) [position(ChatListMain, order)] else [])
        .copy(type = ChatTypeSecret(secretChatId = id, userId = PARTNER))

    private fun chatIdOf(secretChatId: Int) = SECRET_CHATS + secretChatId

    private companion object {
        const val PARTNER = 2L
        const val SECRET_CHATS = -2_000_000_000_000L
    }
}
