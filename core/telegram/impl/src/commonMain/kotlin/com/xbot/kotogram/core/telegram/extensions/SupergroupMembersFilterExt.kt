package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.ChatMember
import io.xbot.tdlib.api.ChatMemberStatusAdministrator
import io.xbot.tdlib.api.ChatMemberStatusBanned
import io.xbot.tdlib.api.ChatMemberStatusCreator
import io.xbot.tdlib.api.ChatMemberStatusRestricted
import io.xbot.tdlib.api.SupergroupMembersFilter
import io.xbot.tdlib.api.SupergroupMembersFilterAdministrators
import io.xbot.tdlib.api.SupergroupMembersFilterBanned
import io.xbot.tdlib.api.SupergroupMembersFilterBots
import io.xbot.tdlib.api.SupergroupMembersFilterContacts
import io.xbot.tdlib.api.SupergroupMembersFilterMention
import io.xbot.tdlib.api.SupergroupMembersFilterRecent
import io.xbot.tdlib.api.SupergroupMembersFilterRestricted
import io.xbot.tdlib.api.SupergroupMembersFilterSearch
import io.xbot.tdlib.api.User
import io.xbot.tdlib.api.UserTypeBot

// Adapted from Telegram iOS's ChannelMemberCategoryListContext.replayUpdates: which list takes a changed member.
internal fun SupergroupMembersFilter?.takes(
    member: ChatMember,
    user: User?,
): Boolean = when (this) {
    SupergroupMembersFilterAdministrators ->
        member.status is ChatMemberStatusCreator || member.status is ChatMemberStatusAdministrator

    is SupergroupMembersFilterBanned -> member.status is ChatMemberStatusBanned

    is SupergroupMembersFilterRestricted -> member.status is ChatMemberStatusRestricted

    SupergroupMembersFilterBots -> member.status.isChatMember && user?.type is UserTypeBot

    is SupergroupMembersFilterContacts -> member.status.isChatMember && user?.isContact == true

    null, SupergroupMembersFilterRecent, is SupergroupMembersFilterSearch, is SupergroupMembersFilterMention ->
        member.status.isChatMember
}

internal fun SupergroupMembersFilter?.hasQuery(): Boolean = when (this) {
    is SupergroupMembersFilterSearch, is SupergroupMembersFilterMention -> true
    is SupergroupMembersFilterContacts -> query.isNotEmpty()
    is SupergroupMembersFilterBanned -> query.isNotEmpty()
    is SupergroupMembersFilterRestricted -> query.isNotEmpty()
    null, SupergroupMembersFilterRecent, SupergroupMembersFilterAdministrators, SupergroupMembersFilterBots -> false
}
