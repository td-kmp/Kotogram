package com.xbot.kotogram.shared.notifications

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.localization.LanguageState
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import com.xbot.kotogram.core.telegram.peers.PeerRepository
import io.xbot.tdlib.api.BasicGroup
import io.xbot.tdlib.api.BasicGroupFullInfo
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ChatAvailableReactionsAll
import io.xbot.tdlib.api.ChatNotificationSettings
import io.xbot.tdlib.api.ChatPermissions
import io.xbot.tdlib.api.ChatType
import io.xbot.tdlib.api.ChatTypeBasicGroup
import io.xbot.tdlib.api.ChatTypePrivate
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.LanguagePackInfo
import io.xbot.tdlib.api.LocalizationTargetInfo
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.MessageText
import io.xbot.tdlib.api.Notification
import io.xbot.tdlib.api.NotificationGroup
import io.xbot.tdlib.api.NotificationGroupTypeMessages
import io.xbot.tdlib.api.NotificationTypeNewMessage
import io.xbot.tdlib.api.Supergroup
import io.xbot.tdlib.api.SupergroupFullInfo
import io.xbot.tdlib.api.TextEntity
import io.xbot.tdlib.api.TextEntityTypeSpoiler
import io.xbot.tdlib.api.User
import io.xbot.tdlib.api.UserFullInfo
import io.xbot.tdlib.api.UserStatusEmpty
import io.xbot.tdlib.api.UserTypeRegular
import io.xbot.tdlib.api.VideoChat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NotificationContentsTest {
    private val contents = NotificationContents(BundledLocalizations())
    private val alice =
        User(id = ALICE, firstName = "Alice", lastName = "Smith", status = UserStatusEmpty, type = UserTypeRegular)
    private val peers = FakePeers(
        chats = [chat(GROUP, "Friends", ChatTypeBasicGroup()), chat(ALICE, "Alice Smith", ChatTypePrivate(ALICE))],
        users = [alice],
    )

    @Test
    fun aGroupsMessageNamesItsSender() = runTest {
        val content = contents.content(peers, ME, accountName = null, group(GROUP), notification(text("Hi")))

        assertEquals("Friends", content?.title)
        assertEquals("Alice Smith", content?.subtitle)
        assertEquals("Hi", content?.body)
    }

    @Test
    fun aPrivateChatHasNoSubtitle() = runTest {
        val content = contents.content(peers, ME, accountName = null, group(ALICE), notification(text("Hi")))

        assertEquals("Alice Smith", content?.title)
        assertNull(content?.subtitle)
    }

    @Test
    fun aHiddenPreviewOnlySaysThereIsAMessage() = runTest {
        val content =
            contents.content(peers, ME, accountName = null, group(GROUP), notification(text("Hi"), showPreview = false))

        assertNull(content?.subtitle)
        assertEquals("You have a new message", content?.body)
    }

    @Test
    fun aSpoilerStaysHidden() = runTest {
        val spoiler = FormattedText("a secret", [TextEntity(offset = 2, length = 6, type = TextEntityTypeSpoiler)])

        val content = contents.content(peers, ME, accountName = null, group(ALICE), notification(MessageText(spoiler)))

        assertEquals("a ▒▒▒▒▒▒", content?.body)
    }

    @Test
    fun aSilentMessageToAnotherAccountSaysBoth() = runTest {
        val content =
            contents.content(peers, ME, accountName = "bob", group(ALICE), notification(text("Hi"), isSilent = true))

        assertEquals("Alice Smith 🔕 → bob", content?.title)
    }

    private fun text(value: String) = MessageText(FormattedText(value))

    private fun group(chatId: Long) = NotificationGroup(id = 1, type = NotificationGroupTypeMessages, chatId = chatId)

    private fun notification(
        content: MessageText,
        showPreview: Boolean = true,
        isSilent: Boolean = false,
    ) = Notification(
        id = 1,
        isSilent = isSilent,
        type = NotificationTypeNewMessage(
            message = Message(id = 1, senderId = MessageSenderUser(ALICE), content = content),
            showPreview = showPreview,
        ),
    )

    private fun chat(
        id: Long,
        title: String,
        type: ChatType,
    ) = Chat(
        id = id,
        type = type,
        title = title,
        permissions = ChatPermissions(),
        notificationSettings = ChatNotificationSettings(),
        availableReactions = ChatAvailableReactionsAll(),
        videoChat = VideoChat(),
    )

    private companion object {
        const val ME = 1L
        const val ALICE = 2L
        const val GROUP = -3L
    }
}

private class FakePeers(
    private val chats: List<Chat>,
    private val users: List<User>,
) : PeerRepository {
    override fun chat(chatId: Long): Flow<Loadable<Chat>> = flowOf(loaded(chats.firstOrNull { it.id == chatId }))

    override fun user(userId: Long): Flow<Loadable<User>> = flowOf(loaded(users.firstOrNull { it.id == userId }))

    override fun basicGroup(basicGroupId: Long): Flow<Loadable<BasicGroup>> = flowOf(loaded(null))

    override fun supergroup(supergroupId: Long): Flow<Loadable<Supergroup>> = flowOf(loaded(null))

    override fun userFullInfo(userId: Long): Flow<Loadable<UserFullInfo>> = flowOf(loaded(null))

    override fun basicGroupFullInfo(basicGroupId: Long): Flow<Loadable<BasicGroupFullInfo>> = flowOf(loaded(null))

    override fun supergroupFullInfo(supergroupId: Long): Flow<Loadable<SupergroupFullInfo>> = flowOf(loaded(null))

    private fun <T : Any> loaded(value: T?): Loadable<T> =
        value?.let { Loadable.Loaded(it) } ?: Loadable.Failed(TelegramError.NotFound, null)
}

private class BundledLocalizations : LocalizationRepository {
    override val state: StateFlow<LanguageState> = MutableStateFlow(LanguageState.Bundled)

    override fun synchronizedLocalizationListState(): Flow<LocalizationTargetInfo> = emptyFlow()

    override suspend fun requestLocalizationPreview(languagePackId: String): Either<TelegramError, LanguagePackInfo> =
        Either.Left(TelegramError.NotFound)

    override suspend fun downloadAndApplyLocalization(languagePackId: String): Either<TelegramError, Unit> =
        Either.Left(TelegramError.NotFound)

    override suspend fun removeSavedLocalization(languagePackId: String): Either<TelegramError, Unit> =
        Either.Left(TelegramError.NotFound)
}
