package com.xbot.kotogram.core.telegram.store

internal data class StarSubscriptionEdited(
    val subscriptionId: String,
    val isCanceled: Boolean,
) : AccountAction
