package com.xbot.kotogram.shared.notifications

import com.xbot.kotogram.core.resources.MessageDescription
import com.xbot.kotogram.core.resources.MessageTextContext
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.StringResource
import com.xbot.kotogram.core.resources.extensions.contentText
import com.xbot.kotogram.core.resources.extensions.fullName
import com.xbot.kotogram.core.resources.extensions.getString
import com.xbot.kotogram.core.resources.extensions.serviceText
import com.xbot.kotogram.core.resources.notification_lockedpreview
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import com.xbot.kotogram.core.telegram.peers.PeerRepository
import com.xbot.kotogram.shared.extensions.localization
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ChatTypeBasicGroup
import io.xbot.tdlib.api.ChatTypePrivate
import io.xbot.tdlib.api.ChatTypeSecret
import io.xbot.tdlib.api.ChatTypeSupergroup
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageChatAddMembers
import io.xbot.tdlib.api.MessageChatDeleteMember
import io.xbot.tdlib.api.MessageInviteVideoChatParticipants
import io.xbot.tdlib.api.MessageSenderChat
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.Notification
import io.xbot.tdlib.api.NotificationGroup
import io.xbot.tdlib.api.NotificationTypeNewCall
import io.xbot.tdlib.api.NotificationTypeNewMessage
import io.xbot.tdlib.api.TextEntity
import io.xbot.tdlib.api.TextEntityTypeSpoiler
import io.xbot.tdlib.api.User
import kotlinx.coroutines.flow.first

// Adapted from Telegram for macOS's SharedNotificationManager: the chat as the title, a group's sender as the subtitle.
@Inject
@SingleIn(AppScope::class)
class NotificationContents(
    private val localizations: LocalizationRepository,
) {
    suspend fun content(
        peers: PeerRepository,
        myUserId: Long,
        accountName: String?,
        group: NotificationGroup,
        notification: Notification,
    ): NotificationContent? {
        val chat = peers.chat(group.chatId).first { it !is Loadable.Loading }.value
        if (chat == null || notification.type is NotificationTypeNewCall) return null
        val title = listOfNotNull(
            chat.title,
            SILENT.takeIf { notification.isSilent },
            accountName?.let { "$ACCOUNT_ARROW $it" },
        ).joinToString(" ")
        val message = (notification.type as? NotificationTypeNewMessage)
            ?.takeIf { it.showPreview && chat.type !is ChatTypeSecret }
            ?.message
        return if (message == null) {
            NotificationContent(title, subtitle = null, body = lockedPreview())
        } else {
            messageContent(peers, myUserId, chat, title, message)
        }
    }

    private suspend fun messageContent(
        peers: PeerRepository,
        myUserId: Long,
        chat: Chat,
        title: String,
        message: Message,
    ): NotificationContent {
        val sender = senderName(peers, message)
        val service = message.serviceText(
            MessageTextContext(
                sender = StringResource.String(sender.orEmpty()),
                isChannel = (chat.type as? ChatTypeSupergroup)?.isChannel == true,
                isPrivate = chat.type is ChatTypePrivate || chat.type is ChatTypeSecret,
                users = message.mentionedUserIds().mapNotNull {
                    peers.user(it).first { user -> user !is Loadable.Loading }.value
                },
                myUserId = myUserId,
            ),
        )
        val localization = localizations.localization
        return if (service != null) {
            NotificationContent(title, subtitle = null, body = localization.getString(service))
        } else {
            val text = when (val preview = message.contentText(hidesCode = false)) {
                is MessageDescription.Formatted -> preview.text.text.hidingSpoilers(preview.text.entities)
                is MessageDescription.Plain -> preview.text
                is MessageDescription.Resource -> localization.getString(preview.resource)
            }
            NotificationContent(title, subtitle = sender.takeIf { chat.isGroup() }, body = text)
        }
    }

    fun accountName(user: User): String = user.usernames?.activeUsernames?.firstOrNull() ?: user.fullName()

    private suspend fun lockedPreview(): String =
        localizations.localization.getString(StringResource.Text(Res.string.notification_lockedpreview))

    private suspend fun senderName(
        peers: PeerRepository,
        message: Message,
    ): String? = when (val sender = message.senderId) {
        is MessageSenderUser -> peers.user(sender.userId).first { it !is Loadable.Loading }.value?.fullName()
        is MessageSenderChat -> peers.chat(sender.chatId).first { it !is Loadable.Loading }.value?.title
    }

    private companion object {
        const val SILENT = "🔕"
        const val ACCOUNT_ARROW = "→"
    }
}

private fun String.hidingSpoilers(entities: List<TextEntity>): String {
    val characters = toCharArray()
    for (entity in entities) {
        if (entity.type != TextEntityTypeSpoiler) continue
        for (index in entity.offset until minOf(entity.offset + entity.length, characters.size)) {
            if (!characters[index].isWhitespace()) characters[index] = SPOILER
        }
    }
    return characters.concatToString()
}

private fun Chat.isGroup(): Boolean = type is ChatTypeBasicGroup || (type as? ChatTypeSupergroup)?.isChannel == false

private fun Message.mentionedUserIds(): List<Long> = when (val content = content) {
    is MessageChatAddMembers -> content.memberUserIds
    is MessageChatDeleteMember -> [content.userId]
    is MessageInviteVideoChatParticipants -> content.userIds
    else -> []
}

private const val SPOILER = '▒'
