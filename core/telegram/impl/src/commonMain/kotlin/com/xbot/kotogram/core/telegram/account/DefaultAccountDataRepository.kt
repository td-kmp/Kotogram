package com.xbot.kotogram.core.telegram.account

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.cached
import com.xbot.kotogram.core.telegram.extensions.listContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.acceptingTermsOfService
import com.xbot.kotogram.core.telegram.store.clearingRecentEmojiStatuses
import com.xbot.kotogram.core.telegram.store.reloadingProfilePhotos
import com.xbot.kotogram.core.telegram.store.settingEmojiStatus
import com.xbot.kotogram.core.telegram.store.withDefaultEmojiStatuses
import com.xbot.kotogram.core.telegram.store.withRecentEmojiStatuses
import com.xbot.kotogram.core.telegram.store.withThemedEmojiStatuses
import com.xbot.kotogram.core.telegram.store.withoutProfilePhoto
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AcceptTermsOfService
import io.xbot.tdlib.api.AuthenticationCodeInfo
import io.xbot.tdlib.api.Birthdate
import io.xbot.tdlib.api.ChatPhoto
import io.xbot.tdlib.api.ChatPhotos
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's TelegramEngine.AccountData, over TDLib's requests and updates.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultAccountDataRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : AccountDataRepository {
    override val accentColors: StateFlow<AccentColors?> =
        view({ it.accountData.accentColors }) { AccentColors(it.colors, it.availableAccentColorIds) }

    override val profileAccentColors: StateFlow<ProfileAccentColors?> =
        view({ it.accountData.profileAccentColors }) { ProfileAccentColors(it.colors, it.availableAccentColorIds) }

    override val termsOfService: StateFlow<TermsOfServiceUpdate?> =
        view({ it.accountData.termsOfService }) { TermsOfServiceUpdate(it.termsOfServiceId, it.termsOfService) }

    override fun userProfilePhotosContext(userId: Long): PagedContext<ChatPhoto, ChatPhotos> = store.listContext(
        key = userId,
        slots = { it.accountData.profilePhotos },
        setSlots = { copy(accountData = accountData.copy(profilePhotos = it)) },
        load = { client.request(GetUserProfilePhotos(userId = userId, offset = it.list.items.size, limit = PAGE)) },
        items = ChatPhotos::photos,
        identity = ChatPhoto::id,
        totalCount = ChatPhotos::totalCount,
    )

    override fun defaultEmojiStatuses(): Flow<Loadable<List<Long>>> = store.cached({
        it.accountData.defaultEmojiStatusIds
    }, asksAgain = true) {
        client.request(GetDefaultEmojiStatuses).onRight { found ->
            store.update { state ->
                state.copy(accountData = state.accountData.withDefaultEmojiStatuses(found.customEmojiIds))
            }
        }
    }

    override fun themedEmojiStatuses(): Flow<Loadable<List<Long>>> = store.cached({
        it.accountData.themedEmojiStatusIds
    }, asksAgain = true) {
        client.request(GetThemedEmojiStatuses).onRight { found ->
            store.update { state ->
                state.copy(accountData = state.accountData.withThemedEmojiStatuses(found.customEmojiIds))
            }
        }
    }

    override fun recentEmojiStatuses(): Flow<Loadable<List<EmojiStatus>>> =
        store.cached({ it.accountData.recentEmojiStatuses }, asksAgain = true) {
            client.request(GetRecentEmojiStatuses).onRight { found ->
                store.update { state ->
                    state.copy(accountData = state.accountData.withRecentEmojiStatuses(found.emojiStatuses))
                }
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
        store.update { it.copy(accountData = it.accountData.reloadingProfilePhotos(it.options.myUserId)) }
    }

    override suspend fun deleteProfilePhoto(profilePhotoId: Long): Either<TelegramError, Unit> =
        client.request(DeleteProfilePhoto(profilePhotoId = profilePhotoId)).map {
            store.update {
                it.copy(accountData = it.accountData.withoutProfilePhoto(it.options.myUserId, profilePhotoId))
            }
        }

    override suspend fun setEmojiStatus(emojiStatus: EmojiStatus?): Either<TelegramError, Unit> =
        client.request(SetEmojiStatus(emojiStatus = emojiStatus)).map {
            if (emojiStatus !=
                null
            ) store.update { state ->
                state.copy(accountData = state.accountData.settingEmojiStatus(emojiStatus))
            }
        }

    override suspend fun clearRecentEmojiStatuses(): Either<TelegramError, Unit> =
        client.request(ClearRecentEmojiStatuses).map {
            store.update { state -> state.copy(accountData = state.accountData.clearingRecentEmojiStatuses()) }
        }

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
            store.update { state ->
                state.copy(accountData = state.accountData.acceptingTermsOfService(termsOfServiceId))
            }
        }

    private fun <T : Any, R> view(
        read: (AccountState) -> T?,
        transform: (T) -> R,
    ): StateFlow<R?> = store.state
        .map(read)
        .distinctUntilChanged { old, new -> old === new }
        .map { it?.let(transform) }
        .stateIn(scope, SharingStarted.Eagerly, read(store.state.value)?.let(transform))

    private companion object {
        const val PAGE = 50
    }
}
