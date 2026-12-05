package com.xbot.kotogram.core.telegram.account

interface ManagedOperation {
    // Workaround: TdClient.updates has no replay, so an operation subscribes before start returns, launched UNDISPATCHED.
    fun start(instance: TdlibInstance)
}
