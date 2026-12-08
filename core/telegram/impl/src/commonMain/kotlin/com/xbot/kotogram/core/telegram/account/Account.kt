package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.di.AccountGraph

class Account internal constructor(
    val graph: AccountGraph,
    val userId: Long,
) {
    val id: AccountRecordId get() = graph.id
}
