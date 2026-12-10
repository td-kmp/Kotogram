package com.xbot.kotogram.core.telegram.auth

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.toAuthorizationEmailVerificationError
import com.xbot.kotogram.core.telegram.extensions.toAuthorizationPasswordVerificationError
import com.xbot.kotogram.core.telegram.extensions.toAuthorizationSendEmailCodeError
import com.xbot.kotogram.core.telegram.extensions.toConfirmTwoStepRecoveryEmailError
import com.xbot.kotogram.core.telegram.extensions.toPasswordRecoveryError
import com.xbot.kotogram.core.telegram.extensions.toRequestTwoStepPasswordResetError
import com.xbot.kotogram.core.telegram.extensions.toRequestTwoStepVerificationPasswordRecoveryCodeError
import com.xbot.kotogram.core.telegram.extensions.toResendTwoStepRecoveryEmailError
import com.xbot.kotogram.core.telegram.extensions.toUpdateTwoStepVerificationPasswordError
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.CancelPasswordReset
import io.xbot.tdlib.api.CancelRecoveryEmailAddressVerification
import io.xbot.tdlib.api.CheckLoginEmailAddressCode
import io.xbot.tdlib.api.CheckPasswordRecoveryCode
import io.xbot.tdlib.api.CheckRecoveryEmailAddressCode
import io.xbot.tdlib.api.CreateTemporaryPassword
import io.xbot.tdlib.api.DeleteAccount
import io.xbot.tdlib.api.EmailAddressAuthenticationCode
import io.xbot.tdlib.api.GetPasswordState
import io.xbot.tdlib.api.GetRecoveryEmailAddress
import io.xbot.tdlib.api.GetTemporaryPasswordState
import io.xbot.tdlib.api.RecoverPassword
import io.xbot.tdlib.api.RequestPasswordRecovery
import io.xbot.tdlib.api.ResendLoginEmailAddressCode
import io.xbot.tdlib.api.ResendRecoveryEmailAddressCode
import io.xbot.tdlib.api.ResetPassword
import io.xbot.tdlib.api.SetLoginEmailAddress
import io.xbot.tdlib.api.SetPassword
import io.xbot.tdlib.api.SetRecoveryEmailAddress

// Adapted from TelegramCore's TelegramEngine.Auth, over TDLib's two-step verification and login email requests.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultAuthRepository(
    private val client: AccountClient,
) : AuthRepository {
    override suspend fun getPasswordState() = client.request(GetPasswordState)

    override suspend fun setPassword(
        oldPassword: String,
        newPassword: String,
        newHint: String,
        setRecoveryEmailAddress: Boolean,
        newRecoveryEmailAddress: String,
    ) = client.request(
        SetPassword(
            oldPassword = oldPassword,
            newPassword = newPassword,
            newHint = newHint,
            setRecoveryEmailAddress = setRecoveryEmailAddress,
            newRecoveryEmailAddress = newRecoveryEmailAddress,
        ),
    ).mapLeft(TelegramError::toUpdateTwoStepVerificationPasswordError)

    override suspend fun getRecoveryEmailAddress(password: String) =
        client.request(GetRecoveryEmailAddress(password = password))
            .mapLeft(TelegramError::toAuthorizationPasswordVerificationError)

    override suspend fun setRecoveryEmailAddress(
        password: String,
        newRecoveryEmailAddress: String,
    ) = client.request(SetRecoveryEmailAddress(password = password, newRecoveryEmailAddress = newRecoveryEmailAddress))
        .mapLeft(TelegramError::toUpdateTwoStepVerificationPasswordError)

    override suspend fun checkRecoveryEmailAddressCode(code: String) =
        client.request(CheckRecoveryEmailAddressCode(code = code))
            .mapLeft(TelegramError::toConfirmTwoStepRecoveryEmailError)

    override suspend fun resendRecoveryEmailAddressCode() = client.request(ResendRecoveryEmailAddressCode)
        .mapLeft(TelegramError::toResendTwoStepRecoveryEmailError)

    override suspend fun cancelRecoveryEmailAddressVerification() =
        client.request(CancelRecoveryEmailAddressVerification)
            .mapLeft(CancelTwoStepRecoveryEmailError::Generic)

    override suspend fun requestPasswordRecovery() = client.request(RequestPasswordRecovery)
        .mapLeft(TelegramError::toRequestTwoStepVerificationPasswordRecoveryCodeError)

    override suspend fun checkPasswordRecoveryCode(recoveryCode: String) =
        client.request(CheckPasswordRecoveryCode(recoveryCode = recoveryCode))
            .mapLeft(TelegramError::toPasswordRecoveryError)
            .map { }

    override suspend fun recoverPassword(
        recoveryCode: String,
        newPassword: String,
        newHint: String,
    ) = client.request(RecoverPassword(recoveryCode = recoveryCode, newPassword = newPassword, newHint = newHint))
        .mapLeft(TelegramError::toPasswordRecoveryError)

    override suspend fun resetPassword() =
        client.request(ResetPassword).mapLeft(TelegramError::toRequestTwoStepPasswordResetError)

    override suspend fun cancelPasswordReset(): Either<TelegramError, Unit> =
        client.request(CancelPasswordReset).map { }

    override suspend fun createTemporaryPassword(
        password: String,
        validFor: Int,
    ) = client.request(CreateTemporaryPassword(password = password, validFor = validFor))
        .mapLeft(TelegramError::toAuthorizationPasswordVerificationError)

    override suspend fun getTemporaryPasswordState() = client.request(GetTemporaryPasswordState)

    override suspend fun setLoginEmailAddress(newLoginEmailAddress: String) =
        client.request(SetLoginEmailAddress(newLoginEmailAddress = newLoginEmailAddress))
            .mapLeft(TelegramError::toAuthorizationSendEmailCodeError)

    override suspend fun resendLoginEmailAddressCode() =
        client.request(ResendLoginEmailAddressCode).mapLeft(TelegramError::toAuthorizationSendEmailCodeError)

    override suspend fun checkLoginEmailAddressCode(code: String) =
        client.request(CheckLoginEmailAddressCode(code = EmailAddressAuthenticationCode(code = code)))
            .mapLeft(TelegramError::toAuthorizationEmailVerificationError)
            .map { }

    override suspend fun deleteAccount(
        reason: String,
        password: String,
    ) = client.request(DeleteAccount(reason = reason, password = password)).mapLeft(DeleteAccountError::Generic).map { }
}
