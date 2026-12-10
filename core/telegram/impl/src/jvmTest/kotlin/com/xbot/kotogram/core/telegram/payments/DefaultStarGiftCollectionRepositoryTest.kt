package com.xbot.kotogram.core.telegram.payments

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.CreateGiftCollection
import io.xbot.tdlib.api.GetGiftCollections
import io.xbot.tdlib.api.GiftCollection
import io.xbot.tdlib.api.GiftCollections
import io.xbot.tdlib.api.MessageSenderChat
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test

class DefaultStarGiftCollectionRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-gift-collections").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun collectionsTakeThisAccountsChanges() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetGiftCollections(ownerId = OWNER)] = GiftCollections(collections = [GiftCollection(id = 1)])
        tdLib.results[CreateGiftCollection(ownerId = OWNER, name = "two")] = GiftCollection(id = 2, name = "two")
        val collections = account.test.starGiftCollectionRepository

        watching(collections.giftCollections(OWNER)) { list ->
            list.first { all -> all?.map { it.id } == listOf(1) }
            collections.createGiftCollection(OWNER, "two", receivedGiftIds = [])
            list.first { all -> all?.map { it.id } == listOf(1, 2) }
            collections.deleteGiftCollection(OWNER, collectionId = 1)

            list.first { all -> all?.map { it.id } == listOf(2) }
        }
    }

    private companion object {
        val OWNER = MessageSenderChat(chatId = -100)
    }
}
