package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatMember
import io.xbot.tdlib.api.User

internal data class ChatMemberChanged(
    val supergroupId: Long,
    val member: ChatMember,
    val user: User?,
    val indexTokens: List<String>,
) : AccountAction
