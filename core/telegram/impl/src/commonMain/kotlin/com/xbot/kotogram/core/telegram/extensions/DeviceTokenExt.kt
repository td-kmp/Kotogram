package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.DeviceToken
import io.xbot.tdlib.api.DeviceTokenApplePush
import io.xbot.tdlib.api.DeviceTokenApplePushVoIP
import io.xbot.tdlib.api.DeviceTokenBlackBerryPush
import io.xbot.tdlib.api.DeviceTokenFirebaseCloudMessaging
import io.xbot.tdlib.api.DeviceTokenHuaweiPush
import io.xbot.tdlib.api.DeviceTokenMicrosoftPush
import io.xbot.tdlib.api.DeviceTokenMicrosoftPushVoIP
import io.xbot.tdlib.api.DeviceTokenSimplePush
import io.xbot.tdlib.api.DeviceTokenTizenPush
import io.xbot.tdlib.api.DeviceTokenUbuntuPush
import io.xbot.tdlib.api.DeviceTokenWebPush
import io.xbot.tdlib.api.DeviceTokenWindowsPush

internal fun DeviceToken.withoutToken(): DeviceToken = when (this) {
    is DeviceTokenFirebaseCloudMessaging -> copy(token = "")
    is DeviceTokenApplePush -> copy(deviceToken = "")
    is DeviceTokenApplePushVoIP -> copy(deviceToken = "")
    is DeviceTokenWindowsPush -> copy(accessToken = "")
    is DeviceTokenMicrosoftPush -> copy(channelUri = "")
    is DeviceTokenMicrosoftPushVoIP -> copy(channelUri = "")
    is DeviceTokenWebPush -> copy(endpoint = "")
    is DeviceTokenSimplePush -> copy(endpoint = "")
    is DeviceTokenUbuntuPush -> copy(token = "")
    is DeviceTokenBlackBerryPush -> copy(token = "")
    is DeviceTokenTizenPush -> copy(regId = "")
    is DeviceTokenHuaweiPush -> copy(token = "")
}
