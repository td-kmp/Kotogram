package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.GroupCall
import io.xbot.tdlib.api.LiveStoryDonors

internal sealed interface GroupCallsAction : AccountAction {
    data class CallLoaded(
        val groupCallId: Int,
        val call: GroupCall,
    ) : GroupCallsAction

    data class TopDonorsLoaded(
        val groupCallId: Int,
        val donors: LiveStoryDonors,
    ) : GroupCallsAction
}
