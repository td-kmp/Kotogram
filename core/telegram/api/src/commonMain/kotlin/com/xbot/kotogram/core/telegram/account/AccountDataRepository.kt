package com.xbot.kotogram.core.telegram.account

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.AuthenticationCodeInfo
import io.xbot.tdlib.api.Birthdate
import io.xbot.tdlib.api.ChatPhoto
import io.xbot.tdlib.api.ChatPhotos
import io.xbot.tdlib.api.EmojiStatus
import io.xbot.tdlib.api.InputChatPhoto
import io.xbot.tdlib.api.PhoneNumberAuthenticationSettings
import io.xbot.tdlib.api.PhoneNumberCodeType
import io.xbot.tdlib.api.ProfileTab
import io.xbot.tdlib.api.ResendCodeReason
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

@Suppress("TooManyFunctions")
interface AccountDataRepository {
    val accentColors: StateFlow<AccentColors?>

    val profileAccentColors: StateFlow<ProfileAccentColors?>

    val termsOfService: StateFlow<TermsOfServiceUpdate?>

    fun userProfilePhotosContext(userId: Long): PagedContext<ChatPhoto, ChatPhotos>

    fun defaultEmojiStatuses(): Flow<Loadable<List<Long>>>

    fun themedEmojiStatuses(): Flow<Loadable<List<Long>>>

    fun recentEmojiStatuses(): Flow<Loadable<List<EmojiStatus>>>

    suspend fun setName(
        firstName: String,
        lastName: String,
    ): Either<TelegramError, Unit>

    suspend fun setBio(bio: String): Either<TelegramError, Unit>

    suspend fun setBirthdate(birthdate: Birthdate?): Either<TelegramError, Unit>

    suspend fun setPersonalChat(chatId: Long): Either<TelegramError, Unit>

    suspend fun setProfilePhoto(
        photo: InputChatPhoto,
        isPublic: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun deleteProfilePhoto(profilePhotoId: Long): Either<TelegramError, Unit>

    suspend fun setEmojiStatus(emojiStatus: EmojiStatus?): Either<TelegramError, Unit>

    suspend fun clearRecentEmojiStatuses(): Either<TelegramError, Unit>

    suspend fun setAccentColor(
        accentColorId: Int,
        backgroundCustomEmojiId: Long,
    ): Either<TelegramError, Unit>

    suspend fun setProfileAccentColor(
        profileAccentColorId: Int,
        profileBackgroundCustomEmojiId: Long,
    ): Either<TelegramError, Unit>

    suspend fun setMainProfileTab(mainProfileTab: ProfileTab): Either<TelegramError, Unit>

    suspend fun toggleHasSponsoredMessagesEnabled(hasSponsoredMessagesEnabled: Boolean): Either<TelegramError, Unit>

    suspend fun sendPhoneNumberCode(
        phoneNumber: String,
        settings: PhoneNumberAuthenticationSettings?,
        type: PhoneNumberCodeType,
    ): Either<TelegramError, AuthenticationCodeInfo>

    suspend fun resendPhoneNumberCode(reason: ResendCodeReason?): Either<TelegramError, AuthenticationCodeInfo>

    suspend fun checkPhoneNumberCode(code: String): Either<TelegramError, Unit>

    suspend fun reportPhoneNumberCodeMissing(mobileNetworkCode: String): Either<TelegramError, Unit>

    suspend fun sendPhoneNumberFirebaseSms(token: String): Either<TelegramError, Unit>

    suspend fun acceptTermsOfService(termsOfServiceId: String): Either<TelegramError, Unit>
}
