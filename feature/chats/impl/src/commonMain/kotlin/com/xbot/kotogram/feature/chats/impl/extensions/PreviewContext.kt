package com.xbot.kotogram.feature.chats.impl.extensions

import com.xbot.kotogram.core.resources.StringResource
import io.xbot.tdlib.api.User

internal class PreviewContext(
    val sender: StringResource,
    val isChannel: Boolean,
    val isPrivate: Boolean,
    val showMedia: Boolean,
    val hidesCode: Boolean,
    val users: List<User>,
    val myUserId: Long,
)
