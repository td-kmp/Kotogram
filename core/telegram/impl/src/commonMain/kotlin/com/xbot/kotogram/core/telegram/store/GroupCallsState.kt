package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.calls.GroupCallPaidReaction
import com.xbot.kotogram.core.telegram.calls.GroupCallVerificationState
import io.xbot.tdlib.api.GroupCall
import io.xbot.tdlib.api.GroupCallMessage
import io.xbot.tdlib.api.GroupCallMessageLevel
import io.xbot.tdlib.api.GroupCallParticipant
import io.xbot.tdlib.api.LiveStoryDonors
import io.xbot.tdlib.api.MessageSender
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

internal data class GroupCallsState(
    val calls: PersistentMap<Int, GroupCall> = persistentMapOf(),
    val participants: PersistentMap<Int, PersistentMap<MessageSender, GroupCallParticipant>> = persistentMapOf(),
    val participantUserIds: PersistentMap<Int, List<Long>> = persistentMapOf(),
    val verificationStates: PersistentMap<Int, GroupCallVerificationState> = persistentMapOf(),
    val messages: PersistentMap<Int, List<GroupCallMessage>> = persistentMapOf(),
    val messageLevels: List<GroupCallMessageLevel> = [],
    val topDonors: PersistentMap<Int, LiveStoryDonors> = persistentMapOf(),
    val paidReactions: PersistentList<GroupCallPaidReaction> = persistentListOf(),
) : StoreState()
