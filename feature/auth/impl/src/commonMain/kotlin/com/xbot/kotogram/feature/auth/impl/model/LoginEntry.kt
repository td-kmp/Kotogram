package com.xbot.kotogram.feature.auth.impl.model

import com.xbot.kotogram.feature.auth.impl.model.EnteredPhoneNumber
import com.xbot.kotogram.feature.auth.impl.model.LoginFlow
import com.xbot.kotogram.feature.auth.impl.model.LoginMethod
import kotlinx.coroutines.flow.MutableStateFlow

class LoginEntry(
    flow: LoginFlow,
) {
    val method = MutableStateFlow(
        if (flow == QrCodeFirst) LoginMethod.QrCode else LoginMethod.PhoneNumber,
    )

    val pendingPhoneNumber = MutableStateFlow<EnteredPhoneNumber?>(null)
}
