package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.ChatMemberStatus
import io.xbot.tdlib.api.ChatMemberStatusAdministrator
import io.xbot.tdlib.api.ChatMemberStatusBanned
import io.xbot.tdlib.api.ChatMemberStatusCreator
import io.xbot.tdlib.api.ChatMemberStatusLeft
import io.xbot.tdlib.api.ChatMemberStatusMember
import io.xbot.tdlib.api.ChatMemberStatusRestricted

internal val ChatMemberStatus.isChatMember: Boolean
    get() = when (this) {
        is ChatMemberStatusCreator -> isMember
        is ChatMemberStatusAdministrator, is ChatMemberStatusMember -> true
        is ChatMemberStatusRestricted -> isMember
        ChatMemberStatusLeft, is ChatMemberStatusBanned -> false
    }
