package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.AddMessageReaction
import io.xbot.tdlib.api.PaidReactionTypeAnonymous
import io.xbot.tdlib.api.ReactionTypeEmoji
import io.xbot.tdlib.api.UpdateActiveEmojiReactions
import io.xbot.tdlib.api.UpdateAvailableMessageEffects
import io.xbot.tdlib.api.UpdateDefaultPaidReactionType
import io.xbot.tdlib.api.UpdateDefaultReactionType
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertTrue

class DefaultReactionRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-reactions").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun reactionsFollowTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val reactions = account.test.reactionRepository

        tdLib.sendUpdate(client, UpdateActiveEmojiReactions(emojis = ["👍", "🔥"]))
        tdLib.sendUpdate(client, UpdateDefaultReactionType(ReactionTypeEmoji(emoji = "🔥")))
        tdLib.sendUpdate(client, UpdateAvailableMessageEffects(reactionEffectIds = [1], stickerEffectIds = [2]))

        reactions.activeEmojiReactions.first { it == listOf("👍", "🔥") }
        reactions.defaultReactionType.first { it == ReactionTypeEmoji(emoji = "🔥") }
        reactions.availableMessageEffects.first { it == AvailableMessageEffects([1], [2]) }
    }

    @Test
    fun theDefaultPaidReactionFollowsTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val reactions = account.test.reactionRepository

        tdLib.sendUpdate(clientOf(account.id), UpdateDefaultPaidReactionType(PaidReactionTypeAnonymous))

        reactions.defaultPaidReactionType.first { it == PaidReactionTypeAnonymous }
    }

    @Test
    fun aReactionGoesToTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val reactions = account.test.reactionRepository

        reactions.addMessageReaction(CHAT, 10, ReactionTypeEmoji("🔥"), isBig = true, updateRecentReactions = true)

        val sent = AddMessageReaction(CHAT, 10, ReactionTypeEmoji("🔥"), isBig = true, updateRecentReactions = true)
        assertTrue(sent in tdLib.requestsOf(clientOf(account.id)))
    }

    private companion object {
        const val CHAT = 5L
    }
}
