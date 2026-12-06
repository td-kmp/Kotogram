package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ChatTypeBasicGroup
import io.xbot.tdlib.api.ChatTypePrivate
import io.xbot.tdlib.api.ChatTypeSecret
import io.xbot.tdlib.api.ChatTypeSupergroup
import io.xbot.tdlib.api.NotificationSettingsScope
import io.xbot.tdlib.api.NotificationSettingsScopeChannelChats
import io.xbot.tdlib.api.NotificationSettingsScopeGroupChats
import io.xbot.tdlib.api.NotificationSettingsScopePrivateChats

internal fun Chat.notificationSettingsScope(): NotificationSettingsScope = when (val type = type) {
    is ChatTypePrivate, is ChatTypeSecret -> NotificationSettingsScopePrivateChats

    is ChatTypeBasicGroup -> NotificationSettingsScopeGroupChats

    is ChatTypeSupergroup -> if (type.isChannel) {
        NotificationSettingsScopeChannelChats
    } else {
        NotificationSettingsScopeGroupChats
    }
}
