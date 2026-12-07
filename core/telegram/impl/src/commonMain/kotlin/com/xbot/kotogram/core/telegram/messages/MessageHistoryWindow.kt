package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import arrow.core.raise.either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.applying
import com.xbot.kotogram.core.telegram.extensions.changedMessageKey
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateNewMessage

// Adapted from Postbox's MessageHistoryView: TDLib's pages around an anchor, kept current from the updates.
internal class MessageHistoryWindow(
    private val source: MessageHistorySource,
    private val count: Int,
) {
    private var messages: List<Message> = []
    private var anchorMessageId: Long? = null
    private var hasEarlier = true
    private var hasLater = true

    // Adapted from Postbox's MutableMessageHistoryView: half the window later than the anchor, the rest at it and earlier.
    suspend fun load(
        anchor: MessageHistoryAnchor,
        lastReadWhenUnread: Long?,
        lastMessageId: Long?,
    ): Either<TelegramError, Unit> = either {
        val around = when (anchor) {
            MessageHistoryAnchor.UpperBound -> null
            MessageHistoryAnchor.Unread -> lastReadWhenUnread
            is MessageHistoryAnchor.Message -> anchor.messageId
        }
        anchorMessageId = around
        if (around == null) {
            messages = merged(source.latest(count).bind())
            hasLater = false
        } else {
            messages = merged(source.around(around, later = count / 2, limit = count).bind())
            loadLater(around, want = count / 2).bind()
            if (lastMessageId != null && messages.any { it.id >= lastMessageId }) hasLater = false
        }
        loadEarlier().bind()
    }

    fun applying(update: Update): Boolean = when (update) {
        is UpdateNewMessage -> receiving(update.message)
        is UpdateDeleteMessages -> update.chatId == source.chatId && removing(update.messageIds)
        else -> patching(update)
    }

    fun toView(
        read: MessageReadState,
        isLoading: Boolean,
    ) = MessageHistoryView(
        messages = messages,
        anchorMessageId = anchorMessageId,
        hasEarlier = hasEarlier,
        hasLater = hasLater,
        isLoading = isLoading,
        lastReadInboxMessageId = read.lastReadInboxMessageId,
        lastReadOutboxMessageId = read.lastReadOutboxMessageId,
    )

    private suspend fun loadLater(
        anchor: Long,
        want: Int,
    ): Either<TelegramError, Unit> = either {
        var pages = 0
        while (hasLater && laterThan(anchor) < want && pages++ < MAX_PAGES) {
            val newest = messages.firstOrNull()?.id ?: anchor
            val newer = source.laterThan(newest, limit = want - laterThan(anchor)).bind()
            if (newer.isEmpty()) hasLater = false else messages = merged(newer)
        }
    }

    private suspend fun loadEarlier(): Either<TelegramError, Unit> = either {
        var pages = 0
        while (hasEarlier && messages.size < count && pages++ < MAX_PAGES) {
            val oldest = messages.lastOrNull()?.id
            val older = if (oldest == null) [] else source.earlierThan(oldest, limit = count - messages.size).bind()
            if (older.isEmpty()) hasEarlier = false else messages = merged(older)
        }
    }

    private fun laterThan(messageId: Long): Int = messages.count { it.id > messageId }

    private fun receiving(message: Message): Boolean = when {
        !source.contains(message) -> false

        messages.any { it.id == message.id } -> {
            messages = messages.map { if (it.id == message.id) message else it }
            true
        }

        hasLater -> false

        else -> {
            val longer = merged([message])
            messages = if (longer.size > count + count / 2) longer.take(count) else longer
            hasEarlier = hasEarlier || messages.size < longer.size
            true
        }
    }

    private fun removing(messageIds: List<Long>): Boolean {
        val kept = messages.filter { it.id !in messageIds }
        val changed = kept.size != messages.size
        messages = kept
        return changed
    }

    private fun patching(update: Update): Boolean {
        val key = update.changedMessageKey()
        val changes = key != null && key.chatId == source.chatId && messages.any { it.id == key.messageId }
        if (changes) messages = messages.map { it.applying(update) }.sortedByDescending { it.id }
        return changes
    }

    private fun merged(more: List<Message>): List<Message> =
        (more + messages).distinctBy { it.id }.sortedByDescending { it.id }

    private companion object {
        const val MAX_PAGES = 8
    }
}
