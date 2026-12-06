package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.AffiliateProgramParameters
import io.xbot.tdlib.api.AffiliateProgramSortOrder
import io.xbot.tdlib.api.AffiliateType
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ConnectedAffiliateProgram
import io.xbot.tdlib.api.ConnectedAffiliatePrograms
import io.xbot.tdlib.api.FoundAffiliatePrograms
import kotlinx.coroutines.flow.Flow

interface AffiliateProgramRepository {
    fun foundAffiliatePrograms(
        affiliate: AffiliateType,
        sortOrder: AffiliateProgramSortOrder,
    ): Flow<FoundAffiliatePrograms?>

    suspend fun loadMoreFoundAffiliatePrograms(
        affiliate: AffiliateType,
        sortOrder: AffiliateProgramSortOrder,
    ): Either<TelegramError, Boolean>

    fun connectedAffiliatePrograms(affiliate: AffiliateType): Flow<ConnectedAffiliatePrograms?>

    suspend fun loadMoreConnectedAffiliatePrograms(affiliate: AffiliateType): Either<TelegramError, Boolean>

    suspend fun connectAffiliateProgram(
        affiliate: AffiliateType,
        botUserId: Long,
    ): Either<TelegramError, ConnectedAffiliateProgram>

    suspend fun disconnectAffiliateProgram(
        affiliate: AffiliateType,
        url: String,
    ): Either<TelegramError, ConnectedAffiliateProgram>

    suspend fun getConnectedAffiliateProgram(
        affiliate: AffiliateType,
        botUserId: Long,
    ): Either<TelegramError, ConnectedAffiliateProgram>

    suspend fun searchChatAffiliateProgram(
        username: String,
        referrer: String,
    ): Either<TelegramError, Chat>

    suspend fun setChatAffiliateProgram(
        chatId: Long,
        parameters: AffiliateProgramParameters?,
    ): Either<TelegramError, Unit>
}
