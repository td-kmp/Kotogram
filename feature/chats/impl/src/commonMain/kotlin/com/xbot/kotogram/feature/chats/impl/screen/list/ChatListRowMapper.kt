package com.xbot.kotogram.feature.chats.impl.screen.list

import com.xbot.kotogram.feature.chats.domain.model.ChatListEntry
import com.xbot.kotogram.feature.chats.impl.component.MemoizingRowMapper
import com.xbot.kotogram.feature.chats.impl.component.RowMapper
import com.xbot.kotogram.feature.chats.impl.extensions.hasEqualItemsAs
import com.xbot.kotogram.feature.chats.impl.extensions.hasSameItemsAs
import com.xbot.kotogram.feature.chats.impl.extensions.toRow

internal class ChatListRowMapper :
    RowMapper<ChatListEntry, ChatListRow> by MemoizingRowMapper<ChatListEntry, Long, ChatListRow>(
        key = { it.chat.id },
        hasSameInputs = ::hasSameInputs,
        toRow = ChatListEntry::toRow,
    )

@Suppress("CyclomaticComplexMethod")
private fun hasSameInputs(
    old: ChatListEntry,
    new: ChatListEntry,
): Boolean = old.chat === new.chat &&
    old.position === new.position &&
    old.senderUser === new.senderUser &&
    old.senderChat === new.senderChat &&
    old.user === new.user &&
    old.supergroup === new.supergroup &&
    old.secretChat === new.secretChat &&
    old.special == new.special &&
    old.myUserId == new.myUserId &&
    old.stories === new.stories &&
    old.scopeSettings === new.scopeSettings &&
    old.tags.hasSameItemsAs(new.tags) &&
    old.mentionedUsers.hasSameItemsAs(new.mentionedUsers) &&
    old.typing.hasSameItemsAs(new.typing) { it.action } &&
    old.typing.hasSameItemsAs(new.typing) { it.user } &&
    old.topics.hasSameItemsAs(new.topics) { it.info } &&
    old.topics.hasEqualItemsAs(new.topics) { it.isUnread }
