package com.xbot.kotogram.core.telegram.account

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.refreshedView
import com.xbot.kotogram.core.telegram.extensions.removing
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountDataState
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.ListPage
import com.xbot.kotogram.core.telegram.store.PagedListLoader
import io.xbot.tdlib.api.AcceptTermsOfService
import io.xbot.tdlib.api.AuthenticationCodeInfo
import io.xbot.tdlib.api.Birthdate
import io.xbot.tdlib.api.ChatPhoto
import io.xbot.tdlib.api.CheckPhoneNumberCode
import io.xbot.tdlib.api.ClearRecentEmojiStatuses
import io.xbot.tdlib.api.DeleteProfilePhoto
import io.xbot.tdlib.api.EmojiStatus
import io.xbot.tdlib.api.GetDefaultEmojiStatuses
import io.xbot.tdlib.api.GetRecentEmojiStatuses
import io.xbot.tdlib.api.GetThemedEmojiStatuses
import io.xbot.tdlib.api.GetUserProfilePhotos
import io.xbot.tdlib.api.InputChatPhoto
import io.xbot.tdlib.api.PhoneNumberAuthenticationSettings
import io.xbot.tdlib.api.PhoneNumberCodeType
import io.xbot.tdlib.api.ProfileTab
import io.xbot.tdlib.api.ReportPhoneNumberCodeMissing
import io.xbot.tdlib.api.ResendCodeReason
import io.xbot.tdlib.api.ResendPhoneNumberCode
import io.xbot.tdlib.api.SendPhoneNumberCode
import io.xbot.tdlib.api.SendPhoneNumberFirebaseSms
import io.xbot.tdlib.api.SetAccentColor
import io.xbot.tdlib.api.SetBio
import io.xbot.tdlib.api.SetBirthdate
import io.xbot.tdlib.api.SetEmojiStatus
import io.xbot.tdlib.api.SetMainProfileTab
import io.xbot.tdlib.api.SetName
import io.xbot.tdlib.api.SetPersonalChat
import io.xbot.tdlib.api.SetProfileAccentColor
import io.xbot.tdlib.api.SetProfilePhoto
import io.xbot.tdlib.api.ToggleHasSponsoredMessagesEnabled
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's TelegramEngine.AccountData, over TDLib's requests and updates.
@Suppress("TooManyFunctions")
internal class DefaultAccountDataRepository(
    private val store: AccountStore,
    private val instance: TdlibInstance,
    private val client: TdClient,
) : AccountDataRepository {
    private val photos = PagedListLoader(
        store = store,
        lists = { it.peerLists.userProfilePhotos },
        withLists = { state, lists -> state.copy(peerLists = state.peerLists.copy(userProfilePhotos = lists)) },
        id = ChatPhoto::id,
    ) { userId, loaded ->
        client.request(GetUserProfilePhotos(userId = userId, offset = loaded.size, limit = PAGE))
            .map { ListPage(it.photos, it.totalCount) }
    }

    override val accentColors: StateFlow<AccentColors?> =
        view({ it.accountData.accentColors }) { AccentColors(it.colors, it.availableAccentColorIds) }

    override val profileAccentColors: StateFlow<ProfileAccentColors?> =
        view({ it.accountData.profileAccentColors }) { ProfileAccentColors(it.colors, it.availableAccentColorIds) }

    override val termsOfService: StateFlow<TermsOfServiceUpdate?> =
        view({ it.accountData.termsOfService }) { TermsOfServiceUpdate(it.termsOfServiceId, it.termsOfService) }

    override fun userProfilePhotos(userId: Long): Flow<PagedList<ChatPhoto>> = photos.view(userId)

    override suspend fun loadMoreUserProfilePhotos(userId: Long): Either<TelegramError, Boolean> =
        photos.loadMore(userId)

    override fun defaultEmojiStatuses(): Flow<List<Long>> = store.refreshedView({
        it.accountData.defaultEmojiStatusIds
    }) {
        client.request(GetDefaultEmojiStatuses).onRight { found ->
            editData { it.copy(defaultEmojiStatusIds = found.customEmojiIds) }
        }
    }

    override fun themedEmojiStatuses(): Flow<List<Long>> = store.refreshedView({
        it.accountData.themedEmojiStatusIds
    }) {
        client.request(GetThemedEmojiStatuses).onRight { found ->
            editData { it.copy(themedEmojiStatusIds = found.customEmojiIds) }
        }
    }

    override fun recentEmojiStatuses(): Flow<List<EmojiStatus>> =
        store.refreshedView({ it.accountData.recentEmojiStatuses }) {
            client.request(GetRecentEmojiStatuses).onRight { found ->
                editData { it.copy(recentEmojiStatuses = found.emojiStatuses) }
            }
        }

    override suspend fun setName(
        firstName: String,
        lastName: String,
    ): Either<TelegramError, Unit> = client.request(SetName(firstName = firstName, lastName = lastName)).map { }

    override suspend fun setBio(bio: String): Either<TelegramError, Unit> = client.request(SetBio(bio = bio)).map { }

    override suspend fun setBirthdate(birthdate: Birthdate?): Either<TelegramError, Unit> =
        client.request(SetBirthdate(birthdate = birthdate)).map { }

    override suspend fun setPersonalChat(chatId: Long): Either<TelegramError, Unit> =
        client.request(SetPersonalChat(chatId = chatId)).map { }

    override suspend fun setProfilePhoto(
        photo: InputChatPhoto,
        isPublic: Boolean,
    ): Either<TelegramError, Unit> = client.request(SetProfilePhoto(photo = photo, isPublic = isPublic)).map {
        val me = store.state.value.options.myUserId
        photos.refresh { it == me }
    }

    override suspend fun deleteProfilePhoto(profilePhotoId: Long): Either<TelegramError, Unit> =
        client.request(DeleteProfilePhoto(profilePhotoId = profilePhotoId)).map {
            photos.edit { _, list -> list.removing { it.id == profilePhotoId } }
        }

    override suspend fun setEmojiStatus(emojiStatus: EmojiStatus?): Either<TelegramError, Unit> =
        client.request(SetEmojiStatus(emojiStatus = emojiStatus)).map {
            if (emojiStatus != null) {
                editData { data ->
                    val others = data.recentEmojiStatuses.filter { it.type != emojiStatus.type }
                    data.copy(recentEmojiStatuses = listOf(emojiStatus) + others)
                }
            }
        }

    override suspend fun clearRecentEmojiStatuses(): Either<TelegramError, Unit> =
        client.request(ClearRecentEmojiStatuses).map { editData { it.copy(recentEmojiStatuses = []) } }

    override suspend fun setAccentColor(
        accentColorId: Int,
        backgroundCustomEmojiId: Long,
    ): Either<TelegramError, Unit> = client.request(
        SetAccentColor(accentColorId = accentColorId, backgroundCustomEmojiId = backgroundCustomEmojiId),
    ).map { }

    override suspend fun setProfileAccentColor(
        profileAccentColorId: Int,
        profileBackgroundCustomEmojiId: Long,
    ): Either<TelegramError, Unit> = client.request(
        SetProfileAccentColor(
            profileAccentColorId = profileAccentColorId,
            profileBackgroundCustomEmojiId = profileBackgroundCustomEmojiId,
        ),
    ).map { }

    override suspend fun setMainProfileTab(mainProfileTab: ProfileTab): Either<TelegramError, Unit> =
        client.request(SetMainProfileTab(mainProfileTab = mainProfileTab)).map { }

    override suspend fun toggleHasSponsoredMessagesEnabled(
        hasSponsoredMessagesEnabled: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleHasSponsoredMessagesEnabled(hasSponsoredMessagesEnabled = hasSponsoredMessagesEnabled),
    ).map { }

    override suspend fun sendPhoneNumberCode(
        phoneNumber: String,
        settings: PhoneNumberAuthenticationSettings?,
        type: PhoneNumberCodeType,
    ): Either<TelegramError, AuthenticationCodeInfo> = client.request(
        SendPhoneNumberCode(phoneNumber = phoneNumber, settings = settings, type = type),
    )

    override suspend fun resendPhoneNumberCode(
        reason: ResendCodeReason?,
    ): Either<TelegramError, AuthenticationCodeInfo> = client.request(ResendPhoneNumberCode(reason = reason))

    override suspend fun checkPhoneNumberCode(code: String): Either<TelegramError, Unit> =
        client.request(CheckPhoneNumberCode(code = code)).map { }

    override suspend fun reportPhoneNumberCodeMissing(mobileNetworkCode: String): Either<TelegramError, Unit> =
        client.request(ReportPhoneNumberCodeMissing(mobileNetworkCode = mobileNetworkCode)).map { }

    override suspend fun sendPhoneNumberFirebaseSms(token: String): Either<TelegramError, Unit> =
        client.request(SendPhoneNumberFirebaseSms(token = token)).map { }

    override suspend fun acceptTermsOfService(termsOfServiceId: String): Either<TelegramError, Unit> =
        client.request(AcceptTermsOfService(termsOfServiceId = termsOfServiceId)).map {
            editData { data ->
                if (data.termsOfService?.termsOfServiceId ==
                    termsOfServiceId
                ) data.copy(termsOfService = null) else data
            }
        }

    private fun <T : Any, R> view(
        read: (AccountState) -> T?,
        transform: (T) -> R,
    ): StateFlow<R?> = store.state
        .map(read)
        .distinctUntilChanged { old, new -> old === new }
        .map { it?.let(transform) }
        .stateIn(instance.scope, SharingStarted.Eagerly, read(store.state.value)?.let(transform))

    private fun editData(transform: (AccountDataState) -> AccountDataState) =
        store.update { it.copy(accountData = transform(it.accountData)) }

    private companion object {
        const val PAGE = 50
    }
}
