package com.xbot.kotogram.core.telegram.auth

import androidx.datastore.core.DataStore
import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.AccountRecords
import com.xbot.kotogram.core.telegram.account.AccountRepository
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.toAccountResetError
import com.xbot.kotogram.core.telegram.extensions.toAuthorizationCodeRequestError
import com.xbot.kotogram.core.telegram.extensions.toAuthorizationCodeVerificationError
import com.xbot.kotogram.core.telegram.extensions.toAuthorizationEmailResetError
import com.xbot.kotogram.core.telegram.extensions.toAuthorizationEmailVerificationError
import com.xbot.kotogram.core.telegram.extensions.toAuthorizationPasswordVerificationError
import com.xbot.kotogram.core.telegram.extensions.toAuthorizationSendEmailCodeError
import com.xbot.kotogram.core.telegram.extensions.toExportAuthTransferTokenError
import com.xbot.kotogram.core.telegram.extensions.toPasswordRecoveryError
import com.xbot.kotogram.core.telegram.extensions.toRequestTwoStepVerificationPasswordRecoveryCodeError
import com.xbot.kotogram.core.telegram.extensions.toSignUpError
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AuthorizationState
import io.xbot.tdlib.api.AuthorizationStateReady
import io.xbot.tdlib.api.CheckAuthenticationCode
import io.xbot.tdlib.api.CheckAuthenticationEmailCode
import io.xbot.tdlib.api.CheckAuthenticationPassword
import io.xbot.tdlib.api.CheckAuthenticationPasswordRecoveryCode
import io.xbot.tdlib.api.DeleteAccount
import io.xbot.tdlib.api.EmailAddressAuthenticationCode
import io.xbot.tdlib.api.InputChatPhotoStatic
import io.xbot.tdlib.api.PhoneNumberAuthenticationSettings
import io.xbot.tdlib.api.RecoverAuthenticationPassword
import io.xbot.tdlib.api.RegisterUser
import io.xbot.tdlib.api.ReportAuthenticationCodeMissing
import io.xbot.tdlib.api.RequestAuthenticationPasswordRecovery
import io.xbot.tdlib.api.RequestQrCodeAuthentication
import io.xbot.tdlib.api.ResendAuthenticationCode
import io.xbot.tdlib.api.ResendCodeReasonUserRequest
import io.xbot.tdlib.api.ResetAuthenticationEmailAddress
import io.xbot.tdlib.api.SetAuthenticationEmailAddress
import io.xbot.tdlib.api.SetAuthenticationPhoneNumber
import io.xbot.tdlib.api.SetProfilePhoto
import io.xbot.tdlib.api.TdFunction
import io.xbot.tdlib.api.TdObject
import io.xbot.tdlib.api.UpdateAuthorizationState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.launch

// Adapted from TelegramCore's TelegramEngineUnauthorized.Auth and Authorization.swift, over TDLib's sign-in requests.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultUnauthorizedAuthRepository(
    private val client: AccountClient,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val accounts: AccountRepository,
    private val registry: DataStore<AccountRecords>,
    private val photos: GeneratedPhotos,
) : UnauthorizedAuthRepository {
    // Adapted from Telegram X's MainActivity: every updateAuthorizationState counts, an unchanged one too.
    override val authorizationState: Flow<AuthorizationState> = client.updates
        .onSubscription { client.authorizationState.value?.let { emit(UpdateAuthorizationState(it)) } }
        .filterIsInstance<UpdateAuthorizationState>()
        .map { it.authorizationState }

    // Adapted from Telegram X's Tdlib.phoneNumberAuthenticationSettings: missed calls and the stored login tokens.
    override suspend fun setAuthenticationPhoneNumber(phoneNumber: String) = call(
        SetAuthenticationPhoneNumber(
            phoneNumber = phoneNumber,
            settings = PhoneNumberAuthenticationSettings(
                allowMissedCall = true,
                authenticationTokens = registry.data.first().storedLoginTokens,
            ),
        ),
        TelegramError::toAuthorizationCodeRequestError,
    )

    override suspend fun resendAuthenticationCode() = call(
        ResendAuthenticationCode(reason = ResendCodeReasonUserRequest),
        TelegramError::toAuthorizationCodeRequestError,
    )

    override suspend fun reportAuthenticationCodeMissing(mobileNetworkCode: String) =
        call(ReportAuthenticationCodeMissing(mobileNetworkCode = mobileNetworkCode), ReportMissingCodeError::Generic)

    override suspend fun checkAuthenticationCode(code: String) =
        call(CheckAuthenticationCode(code = code), TelegramError::toAuthorizationCodeVerificationError)

    override suspend fun requestQrCodeAuthentication(): Either<ExportAuthTransferTokenError, Unit> {
        val otherUserIds = accounts.activeAccounts.value.accounts.map { it.userId }
        return call(
            RequestQrCodeAuthentication(otherUserIds = otherUserIds),
            TelegramError::toExportAuthTransferTokenError,
        )
    }

    override suspend fun setAuthenticationEmailAddress(emailAddress: String) = call(
        SetAuthenticationEmailAddress(emailAddress = emailAddress),
        TelegramError::toAuthorizationSendEmailCodeError,
    )

    override suspend fun checkAuthenticationEmailCode(code: String) = call(
        CheckAuthenticationEmailCode(code = EmailAddressAuthenticationCode(code = code)),
        TelegramError::toAuthorizationEmailVerificationError,
    )

    override suspend fun resetAuthenticationEmailAddress() =
        call(ResetAuthenticationEmailAddress, TelegramError::toAuthorizationEmailResetError)

    override suspend fun checkAuthenticationPassword(password: String) =
        call(CheckAuthenticationPassword(password = password), TelegramError::toAuthorizationPasswordVerificationError)

    override suspend fun requestAuthenticationPasswordRecovery() = call(
        RequestAuthenticationPasswordRecovery,
        TelegramError::toRequestTwoStepVerificationPasswordRecoveryCodeError,
    )

    override suspend fun checkAuthenticationPasswordRecoveryCode(recoveryCode: String) = call(
        CheckAuthenticationPasswordRecoveryCode(recoveryCode = recoveryCode),
        TelegramError::toPasswordRecoveryError,
    )

    override suspend fun recoverAuthenticationPassword(
        recoveryCode: String,
        newPassword: String,
        newHint: String,
    ) = call(
        RecoverAuthenticationPassword(recoveryCode = recoveryCode, newPassword = newPassword, newHint = newHint),
        TelegramError::toPasswordRecoveryError,
    )

    // Adapted from TelegramCore's performAccountReset: TDLib takes deleteAccount while it waits for the password.
    override suspend fun deleteAccount(reason: String) =
        call(DeleteAccount(reason = reason, password = ""), TelegramError::toAccountResetError)

    // Adapted from TelegramCore's signUpWithName: the photo is set once the new account is ready.
    override suspend fun registerUser(
        firstName: String,
        lastName: String,
        photo: ByteArray?,
    ) = call(RegisterUser(firstName = firstName, lastName = lastName), TelegramError::toSignUpError).onRight {
        if (photo != null) setPhotoWhenReady(photo)
    }

    private fun setPhotoWhenReady(photo: ByteArray) {
        scope.launch {
            client.authorizationState.first { it is AuthorizationStateReady }
            client.request(SetProfilePhoto(photo = InputChatPhotoStatic(photos.add(photo)), isPublic = false))
        }
    }

    private suspend fun <E> call(
        function: TdFunction<TdObject>,
        error: (TelegramError) -> E,
    ): Either<E, Unit> = client.request(function).mapLeft(error).map { }
}
