package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.MessageSource
import io.xbot.tdlib.api.MessageSourceChatHistory
import io.xbot.tdlib.api.MessageSourceDirectMessagesChatTopicHistory
import io.xbot.tdlib.api.MessageSourceForumTopicHistory
import io.xbot.tdlib.api.MessageSourceMessageThreadHistory
import io.xbot.tdlib.api.MessageTopic
import io.xbot.tdlib.api.MessageTopicDirectMessages
import io.xbot.tdlib.api.MessageTopicForum
import io.xbot.tdlib.api.MessageTopicSavedMessages
import io.xbot.tdlib.api.MessageTopicThread

internal val MessageTopic?.viewSource: MessageSource
    get() = when (this) {
        null, is MessageTopicSavedMessages -> MessageSourceChatHistory
        is MessageTopicForum -> MessageSourceForumTopicHistory
        is MessageTopicThread -> MessageSourceMessageThreadHistory
        is MessageTopicDirectMessages -> MessageSourceDirectMessagesChatTopicHistory
    }
