package com.xbot.kotogram.core.telegram.payments

data class ReceivedGiftsFilter(
    val collectionId: Int = 0,
    val excludeUnsaved: Boolean = false,
    val excludeSaved: Boolean = false,
    val excludeUnlimited: Boolean = false,
    val excludeUpgradable: Boolean = false,
    val excludeNonUpgradable: Boolean = false,
    val excludeUpgraded: Boolean = false,
    val excludeWithoutColors: Boolean = false,
    val excludeHosted: Boolean = false,
    val sortByPrice: Boolean = false,
)
