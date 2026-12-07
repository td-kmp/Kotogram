package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.AffiliateProgramParameters
import io.xbot.tdlib.api.AffiliateProgramSortOrder
import io.xbot.tdlib.api.AffiliateType
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ConnectedAffiliateProgram
import io.xbot.tdlib.api.ConnectedAffiliatePrograms
import io.xbot.tdlib.api.FoundAffiliateProgram
import io.xbot.tdlib.api.FoundAffiliatePrograms
import kotlinx.coroutines.flow.Flow

interface AffiliateProgramRepository {
    fun foundAffiliateProgramsContext(
        affiliate: AffiliateType,
        sortOrder: AffiliateProgramSortOrder,
    ): PagedContext<FoundAffiliateProgram, FoundAffiliatePrograms>

    fun connectedAffiliateProgramsContext(
        affiliate: AffiliateType,
    ): PagedContext<ConnectedAffiliateProgram, ConnectedAffiliatePrograms>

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
