package com.xbot.kotogram.core.telegram.account

interface ManagedOperation {
    // Workaround: TDLib's updates and the store's changes have no replay, so an operation subscribes before start returns.
    fun start(instance: TdlibInstance)
}
