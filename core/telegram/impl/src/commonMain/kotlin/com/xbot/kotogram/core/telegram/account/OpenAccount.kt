package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.di.AccountGraph
import kotlinx.coroutines.Job

internal class OpenAccount(
    val graph: AccountGraph,
) {
    var account: Account? = null
    var isClosed: Boolean = false
    lateinit var follower: Job
}
