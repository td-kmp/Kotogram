package com.xbot.kotogram.core.telegram.resolve

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.CollectibleItemInfo
import io.xbot.tdlib.api.CollectibleItemType
import io.xbot.tdlib.api.DeepLinkInfo
import io.xbot.tdlib.api.HttpUrl
import io.xbot.tdlib.api.InternalLinkType
import io.xbot.tdlib.api.LoginUrlInfo
import io.xbot.tdlib.api.Text
import io.xbot.tdlib.api.User
import io.xbot.tdlib.api.UserLink

@Suppress("TooManyFunctions")
interface ResolveRepository {
    suspend fun getInternalLinkType(link: String): Either<TelegramError, InternalLinkType>

    suspend fun getInternalLink(
        type: InternalLinkType,
        isHttp: Boolean,
    ): Either<TelegramError, HttpUrl>

    suspend fun getDeepLinkInfo(link: String): Either<TelegramError, DeepLinkInfo>

    suspend fun getExternalLinkInfo(link: String): Either<TelegramError, LoginUrlInfo>

    suspend fun getExternalLink(
        link: String,
        allowWriteAccess: Boolean,
    ): Either<TelegramError, HttpUrl>

    suspend fun getLoginUrlInfo(
        chatId: Long,
        messageId: Long,
        buttonId: Long,
    ): Either<TelegramError, LoginUrlInfo>

    suspend fun getLoginUrl(
        chatId: Long,
        messageId: Long,
        buttonId: Long,
        allowWriteAccess: Boolean,
    ): Either<TelegramError, HttpUrl>

    suspend fun searchUserByPhoneNumber(
        phoneNumber: String,
        onlyLocal: Boolean,
    ): Either<TelegramError, User>

    suspend fun getUserLink(
        removeMessagesFee: Boolean,
        returnPermanentLink: Boolean,
        revokePreviousLinks: Boolean,
    ): Either<TelegramError, UserLink>

    suspend fun searchUserByToken(token: String): Either<TelegramError, User>

    suspend fun getSupportUser(): Either<TelegramError, User>

    suspend fun getSupportName(): Either<TelegramError, Text>

    suspend fun getApplicationDownloadLink(): Either<TelegramError, HttpUrl>

    suspend fun getCollectibleItemInfo(type: CollectibleItemType): Either<TelegramError, CollectibleItemInfo>
}
