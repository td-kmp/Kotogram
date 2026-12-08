package com.xbot.kotogram.feature.auth.impl.model

import com.xbot.kotogram.feature.auth.impl.model.EnteredPhoneNumber
import com.xbot.kotogram.feature.auth.impl.model.LoginFlow
import com.xbot.kotogram.feature.auth.impl.model.LoginMethod
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow

@Inject
@SingleIn(AppScope::class)
class LoginEntry(
    flow: LoginFlow,
) {
    val method = MutableStateFlow(
        if (flow == QrCodeFirst) LoginMethod.QrCode else LoginMethod.PhoneNumber,
    )

    val pendingPhoneNumber = MutableStateFlow<EnteredPhoneNumber?>(null)
}
