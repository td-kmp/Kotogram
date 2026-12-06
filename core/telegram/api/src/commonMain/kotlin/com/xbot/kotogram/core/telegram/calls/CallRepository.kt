package com.xbot.kotogram.core.telegram.calls

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.Call
import io.xbot.tdlib.api.CallProblem
import io.xbot.tdlib.api.CallProtocol
import io.xbot.tdlib.api.InputCall
import io.xbot.tdlib.api.InputFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface CallRepository {
    val activeCalls: StateFlow<List<Call>>

    val callSignalingData: Flow<CallSignalingData>

    fun call(callId: Int): Flow<Call?>

    suspend fun createCall(
        userId: Long,
        protocol: CallProtocol,
        isVideo: Boolean,
    ): Either<TelegramError, Int>

    suspend fun acceptCall(
        callId: Int,
        protocol: CallProtocol,
    ): Either<TelegramError, Unit>

    suspend fun sendCallSignalingData(
        callId: Int,
        data: ByteArray,
    ): Either<TelegramError, Unit>

    @Suppress("LongParameterList")
    suspend fun discardCall(
        callId: Int,
        isDisconnected: Boolean,
        inviteLink: String,
        duration: Int,
        isVideo: Boolean,
        connectionId: Long,
    ): Either<TelegramError, Unit>

    suspend fun sendCallRating(
        callId: InputCall,
        rating: Int,
        comment: String,
        problems: List<CallProblem>,
    ): Either<TelegramError, Unit>

    suspend fun sendCallDebugInformation(
        callId: InputCall,
        debugInformation: String,
    ): Either<TelegramError, Unit>

    suspend fun sendCallLog(
        callId: InputCall,
        logFile: InputFile,
    ): Either<TelegramError, Unit>
}
