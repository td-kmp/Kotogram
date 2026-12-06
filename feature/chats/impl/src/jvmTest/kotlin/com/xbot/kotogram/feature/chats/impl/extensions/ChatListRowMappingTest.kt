package com.xbot.kotogram.feature.chats.impl.extensions

import com.xbot.kotogram.core.resources.DateArgument
import com.xbot.kotogram.core.resources.MessageDescription
import com.xbot.kotogram.core.resources.NameList
import com.xbot.kotogram.core.resources.StringResource
import com.xbot.kotogram.core.telegram.messages.ChatListEntry
import com.xbot.kotogram.core.telegram.messages.ChatTyping
import com.xbot.kotogram.core.telegram.messages.ForumTopicEntry
import com.xbot.kotogram.core.telegram.messages.SpecialChat
import com.xbot.kotogram.feature.chats.impl.screen.list.AuthorName
import com.xbot.kotogram.feature.chats.impl.screen.list.AvatarBadgeModel
import com.xbot.kotogram.feature.chats.impl.screen.list.ChatListRow
import com.xbot.kotogram.feature.chats.impl.screen.list.ChatPreview
import com.xbot.kotogram.feature.chats.impl.screen.list.RowTitle
import com.xbot.kotogram.feature.chats.impl.screen.list.StoriesModel
import com.xbot.kotogram.feature.chats.impl.screen.list.TopicIconModel
import io.xbot.tdlib.api.ActiveStoryStateUnread
import io.xbot.tdlib.api.CallDiscardReasonHungUp
import io.xbot.tdlib.api.CallDiscardReasonMissed
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ChatActionRecordingVoiceNote
import io.xbot.tdlib.api.ChatActionTyping
import io.xbot.tdlib.api.ChatActiveStories
import io.xbot.tdlib.api.ChatAvailableReactionsAll
import io.xbot.tdlib.api.ChatFolderIcon
import io.xbot.tdlib.api.ChatFolderInfo
import io.xbot.tdlib.api.ChatFolderName
import io.xbot.tdlib.api.ChatListMain
import io.xbot.tdlib.api.ChatMemberStatusMember
import io.xbot.tdlib.api.ChatNotificationSettings
import io.xbot.tdlib.api.ChatPermissions
import io.xbot.tdlib.api.ChatPosition
import io.xbot.tdlib.api.ChatTypeBasicGroup
import io.xbot.tdlib.api.ChatTypePrivate
import io.xbot.tdlib.api.ChatTypeSecret
import io.xbot.tdlib.api.ChatTypeSupergroup
import io.xbot.tdlib.api.Document
import io.xbot.tdlib.api.DraftMessage
import io.xbot.tdlib.api.DraftMessageContentText
import io.xbot.tdlib.api.DraftMessageContentVoiceNote
import io.xbot.tdlib.api.EmojiStatus
import io.xbot.tdlib.api.EmojiStatusTypeCustomEmoji
import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.ForumTopicIcon
import io.xbot.tdlib.api.ForumTopicInfo
import io.xbot.tdlib.api.LocalFile
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageCall
import io.xbot.tdlib.api.MessageChatAddMembers
import io.xbot.tdlib.api.MessageChatChangeTitle
import io.xbot.tdlib.api.MessageContent
import io.xbot.tdlib.api.MessageDocument
import io.xbot.tdlib.api.MessageForwardInfo
import io.xbot.tdlib.api.MessageOriginUser
import io.xbot.tdlib.api.MessagePhoto
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.MessageSendingStatePending
import io.xbot.tdlib.api.MessageSticker
import io.xbot.tdlib.api.MessageSupergroupChatCreate
import io.xbot.tdlib.api.MessageText
import io.xbot.tdlib.api.MessageVoiceNote
import io.xbot.tdlib.api.Photo
import io.xbot.tdlib.api.RemoteFile
import io.xbot.tdlib.api.ScopeNotificationSettings
import io.xbot.tdlib.api.SecretChat
import io.xbot.tdlib.api.SecretChatStatePending
import io.xbot.tdlib.api.SecretChatStateReady
import io.xbot.tdlib.api.Sticker
import io.xbot.tdlib.api.StickerFormatTgs
import io.xbot.tdlib.api.StickerFullTypeRegular
import io.xbot.tdlib.api.StoryInfo
import io.xbot.tdlib.api.Supergroup
import io.xbot.tdlib.api.User
import io.xbot.tdlib.api.UserStatusEmpty
import io.xbot.tdlib.api.UserStatusOnline
import io.xbot.tdlib.api.UserTypeBot
import io.xbot.tdlib.api.UserTypeDeleted
import io.xbot.tdlib.api.UserTypeRegular
import io.xbot.tdlib.api.VerificationStatus
import io.xbot.tdlib.api.VideoChat
import io.xbot.tdlib.api.VoiceNote
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

class ChatListRowMappingTest {
    @Test
    fun rowsAreTheRecordedOnes() {
        val actual = cases().joinToString("\n\n") { "## ${it.first}\n${it.second.toRow().describe()}" } + "\n"
        val recorded = java.io.File("src/jvmTest/resources/chat-list-rows.txt")
        if (System.getenv("RECORD_CHAT_ROWS") != null) {
            recorded.parentFile.mkdirs()
            recorded.writeText(actual)
            return
        }
        if (!recorded.exists()) fail("No recorded rows: run with RECORD_CHAT_ROWS=1 once")
        assertEquals(recorded.readText(), actual)
    }

    @Suppress("LongMethod")
    private fun cases(): List<Pair<String, ChatListEntry>> = [
        "private, incoming text, unread" to entry(chat(lastMessage = message(), unreadCount = 3), user = alice),
        "private, outgoing, read" to entry(
            chat(lastMessage = message(outgoing = true), lastReadOutboxMessageId = 100),
            user = alice,
        ),
        "private, outgoing, sent" to entry(chat(lastMessage = message(outgoing = true)), user = alice),
        "private, outgoing, pending" to entry(
            chat(lastMessage = message(outgoing = true).copy(sendingState = MessageSendingStatePending())),
            user = alice,
        ),
        "saved messages, forwarded" to entry(
            chat(id = ME, title = "Me", lastMessage = message(outgoing = true).copy(forwardInfo = forwarded())),
            senderUser = alice,
            special = SpecialChat.SavedMessages,
        ),
        "group, incoming from a user" to entry(group(lastMessage = message(sender = BOB)), senderUser = bob),
        "group, outgoing" to entry(group(lastMessage = message(outgoing = true)), senderUser = me),
        "channel, created" to entry(
            channel(lastMessage = message(content = MessageSupergroupChatCreate(title = "News"))),
            supergroup = supergroup(isChannel = true),
        ),
        "group, title changed" to entry(
            group(lastMessage = message(sender = BOB, content = MessageChatChangeTitle(title = "Team 2"))),
            senderUser = bob,
        ),
        "group, members added" to entry(
            group(lastMessage = message(sender = BOB, content = MessageChatAddMembers(memberUserIds = [ALICE, ME]))),
            senderUser = bob,
            mentionedUsers = [alice],
        ),
        "secret chat, pending" to entry(
            chat(type = ChatTypeSecret(secretChatId = 1, userId = ALICE)),
            user = alice,
            secretChat = SecretChat(id = 1, userId = ALICE, state = SecretChatStatePending),
        ),
        "secret chat, ready, outbound" to entry(
            chat(type = ChatTypeSecret(secretChatId = 1, userId = ALICE)),
            user = alice,
            secretChat = SecretChat(id = 1, userId = ALICE, state = SecretChatStateReady, isOutbound = true),
        ),
        "draft, text" to entry(
            chat(
                lastMessage = message(),
                draftMessage = DraftMessage(
                    date = 5,
                    content = DraftMessageContentText(text = FormattedText("draft")),
                ),
            ),
            user = alice,
        ),
        "draft, voice" to entry(
            chat(lastMessage = message(), draftMessage = DraftMessage(content = DraftMessageContentVoiceNote())),
            user = alice,
        ),
        "photo without caption" to entry(
            chat(lastMessage = message(content = MessagePhoto(photo = Photo(), caption = FormattedText()))),
            user = alice,
        ),
        "document with a name" to entry(
            chat(
                lastMessage = message(
                    content = MessageDocument(
                        document = Document(fileName = "a.pdf", document = file()),
                        caption = FormattedText(),
                    ),
                ),
            ),
            user = alice,
        ),
        "sticker" to entry(chat(lastMessage = message(content = sticker("😀"))), user = alice),
        "call, missed" to entry(
            chat(lastMessage = message(content = MessageCall(discardReason = CallDiscardReasonMissed))),
            user = alice,
        ),
        "call, outgoing, 65 s" to entry(
            chat(
                lastMessage = message(
                    outgoing = true,
                    content = MessageCall(discardReason = CallDiscardReasonHungUp, duration = 65),
                ),
            ),
            user = alice,
        ),
        "voice note" to entry(
            chat(
                lastMessage = message(
                    content = MessageVoiceNote(voiceNote = VoiceNote(voice = file()), caption = FormattedText()),
                ),
            ),
            user = alice,
        ),
        "verified" to entry(chat(lastMessage = message()), user = alice.copy(verificationStatus = verified())),
        "scam with an emoji status" to entry(
            chat(lastMessage = message(), emojiStatus = emojiStatus()),
            user = alice.copy(verificationStatus = VerificationStatus(isScam = true)),
        ),
        "fake" to
            entry(
                chat(lastMessage = message()),
                user = alice.copy(verificationStatus = VerificationStatus(isFake = true)),
            ),
        "premium with an emoji status" to entry(
            chat(lastMessage = message(), emojiStatus = emojiStatus()),
            user = alice.copy(isPremium = true),
        ),
        "premium" to entry(chat(lastMessage = message()), user = alice.copy(isPremium = true)),
        "online" to
            entry(chat(lastMessage = message()), user = alice.copy(status = UserStatusOnline(expires = Int.MAX_VALUE))),
        "group with a video chat" to entry(
            group(lastMessage = message(sender = BOB), videoChat = VideoChat(groupCallId = 1, hasParticipants = true)),
            senderUser = bob,
        ),
        "auto-delete" to entry(chat(lastMessage = message(), messageAutoDeleteTime = 86_400), user = alice),
        "subscription" to entry(
            channel(lastMessage = message()),
            supergroup = supergroup(isChannel = true).copy(status = ChatMemberStatusMember(memberUntilDate = 1)),
        ),
        "stories, one unseen for close friends" to entry(
            chat(lastMessage = message()),
            user = alice,
            stories = ChatActiveStories(
                maxReadStoryId = 1,
                stories = [StoryInfo(storyId = 1), StoryInfo(storyId = 2, isForCloseFriends = true)],
            ),
        ),
        "stories, live" to entry(
            chat(lastMessage = message()),
            user = alice,
            stories = ChatActiveStories(stories = [StoryInfo(storyId = 1, isLive = true)]),
        ),
        "stories, from the user's state" to entry(
            chat(lastMessage = message()),
            user = alice.copy(activeStoryState = ActiveStoryStateUnread),
        ),
        "typing, private" to entry(
            chat(lastMessage = message()),
            user = alice,
            typing = [ChatTyping(user = alice, chat = null, action = ChatActionTyping)],
        ),
        "typing, two in a group" to entry(
            group(lastMessage = message(sender = BOB)),
            senderUser = bob,
            typing = [
                ChatTyping(user = alice, chat = null, action = ChatActionRecordingVoiceNote),
                ChatTyping(user = bob, chat = null, action = ChatActionTyping),
            ],
        ),
        "forum with topics" to entry(
            group(lastMessage = message(sender = BOB), supergroupId = 7),
            senderUser = bob,
            supergroup = supergroup(isChannel = false).copy(isForum = true),
            topics = [
                ForumTopicEntry(topic(name = "General", isGeneral = true), isUnread = true),
                ForumTopicEntry(topic(name = "Emoji", customEmojiId = 9), isUnread = false),
                ForumTopicEntry(topic(name = "Bubble", color = 0x6FB9F0), isUnread = false),
            ],
        ),
        "tags" to entry(
            chat(lastMessage = message()),
            user = alice,
            tags = [
                ChatFolderInfo(
                    id = 1,
                    name = ChatFolderName(text = FormattedText("Work")),
                    icon = ChatFolderIcon(),
                    colorId = 2,
                ),
            ],
        ),
        "bot with a main web app" to
            entry(chat(lastMessage = message()), user = alice.copy(type = UserTypeBot(hasMainWebApp = true))),
        "service notifications' code" to entry(
            chat(
                id = SERVICE,
                title = "Telegram",
                lastMessage = message(content = MessageText(text = FormattedText("Code: 12345"))),
            ),
            special = SpecialChat.ServiceNotifications,
        ),
        "deleted account" to entry(chat(lastMessage = message()), user = alice.copy(type = UserTypeDeleted)),
        "muted by the scope, pinned, marked unread" to entry(
            chat(
                lastMessage = message(),
                notificationSettings = ChatNotificationSettings(useDefaultMuteFor = true),
                isMarkedAsUnread = true,
            ),
            position = ChatPosition(list = ChatListMain, isPinned = true),
            user = alice,
            scopeSettings = ScopeNotificationSettings(muteFor = 100),
        ),
    ]

    private val alice = user(ALICE, "Alice", "Smith")
    private val bob = user(BOB, "Bob", "")
    private val me = user(ME, "Me", "")

    private fun entry(
        chat: Chat,
        position: ChatPosition? = null,
        senderUser: User? = null,
        user: User? = null,
        supergroup: Supergroup? = null,
        secretChat: SecretChat? = null,
        typing: List<ChatTyping> = [],
        stories: ChatActiveStories? = null,
        scopeSettings: ScopeNotificationSettings? = null,
        topics: List<ForumTopicEntry> = [],
        tags: List<ChatFolderInfo> = [],
        mentionedUsers: List<User> = [],
        special: SpecialChat? = null,
    ) = ChatListEntry(
        chat = chat,
        position = position,
        senderUser = senderUser ?: user,
        senderChat = null,
        user = user,
        supergroup = supergroup,
        secretChat = secretChat,
        typing = typing,
        stories = stories,
        scopeSettings = scopeSettings,
        topForumTopics = topics,
        tags = tags,
        mentionedUsers = mentionedUsers,
        special = special,
        myUserId = ME,
    )

    private fun chat(
        id: Long = ALICE,
        type: io.xbot.tdlib.api.ChatType = ChatTypePrivate(userId = ALICE),
        title: String = "Alice Smith",
        lastMessage: Message? = null,
        unreadCount: Int = 0,
        lastReadOutboxMessageId: Long = 0,
        draftMessage: DraftMessage? = null,
        emojiStatus: EmojiStatus? = null,
        messageAutoDeleteTime: Int = 0,
        videoChat: VideoChat = VideoChat(),
        notificationSettings: ChatNotificationSettings = ChatNotificationSettings(),
        isMarkedAsUnread: Boolean = false,
    ) = Chat(
        id = id,
        type = type,
        title = title,
        permissions = ChatPermissions(),
        notificationSettings = notificationSettings,
        availableReactions = ChatAvailableReactionsAll(),
        videoChat = videoChat,
        lastMessage = lastMessage,
        unreadCount = unreadCount,
        lastReadOutboxMessageId = lastReadOutboxMessageId,
        draftMessage = draftMessage,
        emojiStatus = emojiStatus,
        messageAutoDeleteTime = messageAutoDeleteTime,
        isMarkedAsUnread = isMarkedAsUnread,
    )

    private fun group(
        lastMessage: Message,
        videoChat: VideoChat = VideoChat(),
        supergroupId: Long = 0,
    ) = chat(
        id = GROUP,
        type = if (supergroupId !=
            0L
        ) ChatTypeSupergroup(supergroupId = supergroupId) else ChatTypeBasicGroup(basicGroupId = 1),
        title = "Team",
        lastMessage = lastMessage,
        videoChat = videoChat,
    )

    private fun channel(lastMessage: Message) = chat(
        id = CHANNEL,
        type = ChatTypeSupergroup(supergroupId = 3, isChannel = true),
        title = "News",
        lastMessage = lastMessage,
    )

    private fun supergroup(isChannel: Boolean) =
        Supergroup(id = 3, status = ChatMemberStatusMember(), isChannel = isChannel)

    private fun message(
        outgoing: Boolean = false,
        sender: Long = if (outgoing) ME else ALICE,
        content: MessageContent = MessageText(text = FormattedText("Hello")),
    ) = Message(
        id = 100,
        senderId = MessageSenderUser(userId = sender),
        isOutgoing = outgoing,
        date = 1_700_000_000,
        content = content,
    )

    private fun user(
        id: Long,
        first: String,
        last: String,
    ) = User(id = id, firstName = first, lastName = last, status = UserStatusEmpty, type = UserTypeRegular)

    private fun forwarded() = MessageForwardInfo(origin = MessageOriginUser(senderUserId = ALICE))

    private fun sticker(emoji: String) = MessageSticker(
        sticker = Sticker(
            emoji = emoji,
            format = StickerFormatTgs,
            fullType = StickerFullTypeRegular(),
            sticker = file(),
        ),
    )

    private fun file() = File(local = LocalFile(), remote = RemoteFile())

    private fun verified() = VerificationStatus(isVerified = true)

    private fun emojiStatus() = EmojiStatus(type = EmojiStatusTypeCustomEmoji(customEmojiId = 5))

    private fun topic(
        name: String,
        isGeneral: Boolean = false,
        customEmojiId: Long = 0,
        color: Int = 0,
    ) = ForumTopicInfo(
        name = name,
        icon = ForumTopicIcon(color = color, customEmojiId = customEmojiId),
        creatorId = MessageSenderUser(userId = BOB),
        isGeneral = isGeneral,
    )
}

private fun ChatListRow.describe(): String = buildString {
    appendLine(
        "title=${title.describe()} mark=$mark emojiStatus=$emojiStatusId botVerification=$botVerificationEmojiId",
    )
    appendLine(
        "avatar=letters:${avatar.letters} color:${avatar.colorIndex} icon:${avatar.icon} shape:${avatar.shape} " +
            "stories=${stories?.describe()} badge=${avatarBadge?.describe()}",
    )
    appendLine("secret=$isSecret dm=$isDirectMessages muted=$isMuted pinned=$isPinned date=$date status=$status")
    appendLine(
        "unread=$unreadCount mention=$hasUnreadMention reaction=$hasUnreadReaction pollVotes=$hasUnreadPollVotes " +
            "marked=$isMarkedAsUnread openApp=$hasOpenAppButton",
    )
    appendLine("author=${author?.describe()}")
    appendLine("preview=${preview.describe()}")
    appendLine(
        "typing=${typing?.let { "${it.names} ${it.kind.action()} ${it.kind} private:${it.inPrivateChat}" }} " +
            "topics=${topics.map { "${it.title}/${it.icon?.describe()}/${it.unread}" }} " +
            "tags=${tags.map { "${it.title}/${it.colorId}" }}",
    )
    append("customEmoji=${customEmojiIds.sorted()}")
}

private fun RowTitle.describe(): String = when (this) {
    is RowTitle.Name -> "'$text'"
    else -> toString()
}

private fun StoriesModel.describe(): String = when (this) {
    is StoriesModel.Stories -> "Stories($total, $unseen, closeFriends:$closeFriends)"
    StoriesModel.Live -> "Live"
}

private fun AvatarBadgeModel.describe(): String = when (this) {
    is AvatarBadgeModel.AutoDelete -> "AutoDelete($seconds)"
    else -> toString()
}

private fun AuthorName.describe(): String = when (this) {
    is AuthorName.Name -> "'$text'"
    AuthorName.You -> "You"
}

private fun TopicIconModel.describe(): String = when (this) {
    TopicIconModel.General -> "General"
    is TopicIconModel.Bubble -> "Bubble($color)"
    is TopicIconModel.Emoji -> "Emoji($customEmojiId)"
}

private fun ChatPreview.describe(): String = when (this) {
    ChatPreview.Empty -> "Empty"

    is ChatPreview.Draft -> "Draft(${text.describe()})"

    is ChatPreview.MediaDraft -> "MediaDraft(${label.arg()})"

    is ChatPreview.Message -> "Message(${content.describe()}, icon:$icon, " +
        "thumbnails:${thumbnails.map {
            "${it.type}/${it.spoiler}/${it.image?.let { image -> image::class.simpleName }}"
        }}, " +
        "hideAuthor:$hideAuthor)"
}

private fun MessageDescription.describe(): String = when (this) {
    is MessageDescription.Formatted -> "Formatted(${text.describe()}, hiddenCode:$hiddenCode)"
    is MessageDescription.Plain -> "Plain('$text')"
    is MessageDescription.Resource -> "Resource(${resource.arg()})"
}

private fun FormattedText.describe(): String = "'$text' entities:${entities.size}"

private fun Any?.arg(): String = when (this) {
    null -> "null"
    is StringResource.String -> "'$text'"
    is StringResource.Text -> "${resource.key}(${formatArgs.joinToString { it.arg() }})"
    is StringResource.Plural -> "${resource.key}[$quantity](${formatArgs.joinToString { it.arg() }})"
    is NameList -> "names(${names.joinToString { it.arg() }})"
    is DateArgument -> "date($epochSeconds)"
    is String -> "'$this'"
    else -> toString()
}

private const val ME = 1L
private const val ALICE = 10L
private const val BOB = 11L
private const val GROUP = -100L
private const val CHANNEL = -200L
private const val SERVICE = 777_000L
