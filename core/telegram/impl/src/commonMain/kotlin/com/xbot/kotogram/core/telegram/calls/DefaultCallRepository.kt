package com.xbot.kotogram.core.telegram.calls

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.bufferedEvents
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.AcceptCall
import io.xbot.tdlib.api.Call
import io.xbot.tdlib.api.CallProblem
import io.xbot.tdlib.api.CallProtocol
import io.xbot.tdlib.api.CallStateDiscarded
import io.xbot.tdlib.api.CallStateError
import io.xbot.tdlib.api.CreateCall
import io.xbot.tdlib.api.DiscardCall
import io.xbot.tdlib.api.InputCall
import io.xbot.tdlib.api.InputFile
import io.xbot.tdlib.api.SendCallDebugInformation
import io.xbot.tdlib.api.SendCallLog
import io.xbot.tdlib.api.SendCallRating
import io.xbot.tdlib.api.SendCallSignalingData
import io.xbot.tdlib.api.UpdateNewCallSignalingData
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's CallSessionManager and RateCall.swift, over TDLib's calls: TDLib keeps the state machine.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class, binding = binding<CallRepository>())
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
internal class DefaultCallRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : CallRepository,
    ManagedOperation {
    private val events =
        bufferedEvents<UpdateNewCallSignalingData, CallSignalingData> { CallSignalingData(it.callId, it.data) }

    override val activeCalls: StateFlow<List<Call>> = store.state
        .map { it.calls.calls }
        .distinctUntilChanged { old, new -> old === new }
        .map { calls -> calls.values.filter { it.state !is CallStateDiscarded && it.state !is CallStateError } }
        .stateIn(scope, SharingStarted.Eagerly, [])

    override val callSignalingData: Flow<CallSignalingData> = events.events

    override fun call(callId: Int): Flow<Call?> = store.view { it.calls.calls[callId] }

    override suspend fun createCall(
        userId: Long,
        protocol: CallProtocol,
        isVideo: Boolean,
    ): Either<TelegramError, Int> =
        client.request(CreateCall(userId = userId, protocol = protocol, isVideo = isVideo)).map { it.id }

    override suspend fun acceptCall(
        callId: Int,
        protocol: CallProtocol,
    ): Either<TelegramError, Unit> = client.request(AcceptCall(callId = callId, protocol = protocol)).map { }

    override suspend fun sendCallSignalingData(
        callId: Int,
        data: ByteArray,
    ): Either<TelegramError, Unit> = client.request(SendCallSignalingData(callId = callId, data = data)).map { }

    override suspend fun discardCall(
        callId: Int,
        isDisconnected: Boolean,
        inviteLink: String,
        duration: Int,
        isVideo: Boolean,
        connectionId: Long,
    ): Either<TelegramError, Unit> = client.request(
        DiscardCall(
            callId = callId,
            isDisconnected = isDisconnected,
            inviteLink = inviteLink,
            duration = duration,
            isVideo = isVideo,
            connectionId = connectionId,
        ),
    ).map { }

    override suspend fun sendCallRating(
        callId: InputCall,
        rating: Int,
        comment: String,
        problems: List<CallProblem>,
    ): Either<TelegramError, Unit> = client.request(
        SendCallRating(callId = callId, rating = rating, comment = comment, problems = problems),
    ).map { }

    override suspend fun sendCallDebugInformation(
        callId: InputCall,
        debugInformation: String,
    ): Either<TelegramError, Unit> =
        client.request(SendCallDebugInformation(callId = callId, debugInformation = debugInformation)).map { }

    override suspend fun sendCallLog(
        callId: InputCall,
        logFile: InputFile,
    ): Either<TelegramError, Unit> = client.request(SendCallLog(callId = callId, logFile = logFile)).map { }

    override fun start() = events.follow(store, scope)
}
