package com.xbot.kotogram.core.resources

import io.xbot.tdlib.api.User

class MessageTextContext(
    val sender: StringResource,
    val isChannel: Boolean,
    val isPrivate: Boolean,
    val users: List<User>,
    val myUserId: Long,
) {
    companion object {
        val You: StringResource = StringResource.Text(Res.string.chatlist_you)
    }
}
