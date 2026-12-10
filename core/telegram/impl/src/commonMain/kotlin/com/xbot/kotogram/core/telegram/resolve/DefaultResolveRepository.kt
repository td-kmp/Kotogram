package com.xbot.kotogram.core.telegram.resolve

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.CollectibleItemInfo
import io.xbot.tdlib.api.CollectibleItemType
import io.xbot.tdlib.api.DeepLinkInfo
import io.xbot.tdlib.api.GetApplicationDownloadLink
import io.xbot.tdlib.api.GetCollectibleItemInfo
import io.xbot.tdlib.api.GetDeepLinkInfo
import io.xbot.tdlib.api.GetExternalLink
import io.xbot.tdlib.api.GetExternalLinkInfo
import io.xbot.tdlib.api.GetInternalLink
import io.xbot.tdlib.api.GetInternalLinkType
import io.xbot.tdlib.api.GetLoginUrl
import io.xbot.tdlib.api.GetLoginUrlInfo
import io.xbot.tdlib.api.GetSupportName
import io.xbot.tdlib.api.GetSupportUser
import io.xbot.tdlib.api.GetUserLink
import io.xbot.tdlib.api.HttpUrl
import io.xbot.tdlib.api.InternalLinkType
import io.xbot.tdlib.api.LoginUrlInfo
import io.xbot.tdlib.api.SearchUserByPhoneNumber
import io.xbot.tdlib.api.SearchUserByToken
import io.xbot.tdlib.api.Text
import io.xbot.tdlib.api.User
import io.xbot.tdlib.api.UserLink

// Adapted from TelegramCore's Resolve, supportPeerId, resolvePeerByPhone and URL auth, over TDLib's link requests.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultResolveRepository(
    private val client: AccountClient,
) : ResolveRepository {
    override suspend fun getInternalLinkType(link: String): Either<TelegramError, InternalLinkType> =
        client.request(GetInternalLinkType(link = link))

    override suspend fun getInternalLink(
        type: InternalLinkType,
        isHttp: Boolean,
    ): Either<TelegramError, HttpUrl> = client.request(GetInternalLink(type = type, isHttp = isHttp))

    override suspend fun getDeepLinkInfo(link: String): Either<TelegramError, DeepLinkInfo> =
        client.request(GetDeepLinkInfo(link = link))

    override suspend fun getExternalLinkInfo(link: String): Either<TelegramError, LoginUrlInfo> =
        client.request(GetExternalLinkInfo(link = link))

    override suspend fun getExternalLink(
        link: String,
        allowWriteAccess: Boolean,
    ): Either<TelegramError, HttpUrl> = client.request(
        GetExternalLink(link = link, allowWriteAccess = allowWriteAccess),
    )

    override suspend fun getLoginUrlInfo(
        chatId: Long,
        messageId: Long,
        buttonId: Long,
    ): Either<TelegramError, LoginUrlInfo> = client.request(
        GetLoginUrlInfo(chatId = chatId, messageId = messageId, buttonId = buttonId),
    )

    override suspend fun getLoginUrl(
        chatId: Long,
        messageId: Long,
        buttonId: Long,
        allowWriteAccess: Boolean,
    ): Either<TelegramError, HttpUrl> = client.request(
        GetLoginUrl(chatId = chatId, messageId = messageId, buttonId = buttonId, allowWriteAccess = allowWriteAccess),
    )

    override suspend fun searchUserByPhoneNumber(
        phoneNumber: String,
        onlyLocal: Boolean,
    ): Either<TelegramError, User> = client.request(
        SearchUserByPhoneNumber(phoneNumber = phoneNumber, onlyLocal = onlyLocal),
    )

    override suspend fun getUserLink(
        removeMessagesFee: Boolean,
        returnPermanentLink: Boolean,
        revokePreviousLinks: Boolean,
    ): Either<TelegramError, UserLink> = client.request(
        GetUserLink(
            removeMessagesFee = removeMessagesFee,
            returnPermanentLink = returnPermanentLink,
            revokePreviousLinks = revokePreviousLinks,
        ),
    )

    override suspend fun searchUserByToken(token: String): Either<TelegramError, User> =
        client.request(SearchUserByToken(token = token))

    override suspend fun getSupportUser(): Either<TelegramError, User> = client.request(GetSupportUser)

    override suspend fun getSupportName(): Either<TelegramError, Text> = client.request(GetSupportName)

    override suspend fun getApplicationDownloadLink(): Either<TelegramError, HttpUrl> =
        client.request(GetApplicationDownloadLink)

    override suspend fun getCollectibleItemInfo(type: CollectibleItemType): Either<TelegramError, CollectibleItemInfo> =
        client.request(GetCollectibleItemInfo(type = type))
}
