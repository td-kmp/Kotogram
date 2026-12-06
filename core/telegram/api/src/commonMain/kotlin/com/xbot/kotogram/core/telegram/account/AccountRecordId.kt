package com.xbot.kotogram.core.telegram.account

import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline

@Serializable
@JvmInline
value class AccountRecordId(
    val value: Long,
)
