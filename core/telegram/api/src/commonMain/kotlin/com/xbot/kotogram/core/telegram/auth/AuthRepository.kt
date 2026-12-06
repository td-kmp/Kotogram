package com.xbot.kotogram.core.telegram.auth

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.EmailAddressAuthenticationCodeInfo
import io.xbot.tdlib.api.PasswordState
import io.xbot.tdlib.api.RecoveryEmailAddress
import io.xbot.tdlib.api.ResetPasswordResult
import io.xbot.tdlib.api.TemporaryPasswordState

// Adapted from TelegramCore's TelegramEngine.Auth: two-step verification, the login email and the account's deletion.
@Suppress("TooManyFunctions")
interface AuthRepository {
    suspend fun getPasswordState(): Either<TelegramError, PasswordState>

    @Suppress("LongParameterList")
    suspend fun setPassword(
        oldPassword: String,
        newPassword: String,
        newHint: String,
        setRecoveryEmailAddress: Boolean,
        newRecoveryEmailAddress: String,
    ): Either<UpdateTwoStepVerificationPasswordError, PasswordState>

    suspend fun getRecoveryEmailAddress(
        password: String,
    ): Either<AuthorizationPasswordVerificationError, RecoveryEmailAddress>

    suspend fun setRecoveryEmailAddress(
        password: String,
        newRecoveryEmailAddress: String,
    ): Either<UpdateTwoStepVerificationPasswordError, PasswordState>

    suspend fun checkRecoveryEmailAddressCode(code: String): Either<ConfirmTwoStepRecoveryEmailError, PasswordState>

    suspend fun resendRecoveryEmailAddressCode(): Either<ResendTwoStepRecoveryEmailError, PasswordState>

    suspend fun cancelRecoveryEmailAddressVerification(): Either<CancelTwoStepRecoveryEmailError, PasswordState>

    @Suppress("ktlint:standard:max-line-length")
    suspend fun requestPasswordRecovery():
        Either<RequestTwoStepVerificationPasswordRecoveryCodeError, EmailAddressAuthenticationCodeInfo>

    suspend fun checkPasswordRecoveryCode(recoveryCode: String): Either<PasswordRecoveryError, Unit>

    suspend fun recoverPassword(
        recoveryCode: String,
        newPassword: String,
        newHint: String,
    ): Either<PasswordRecoveryError, PasswordState>

    suspend fun resetPassword(): Either<RequestTwoStepPasswordResetError, ResetPasswordResult>

    suspend fun cancelPasswordReset(): Either<TelegramError, Unit>

    suspend fun createTemporaryPassword(
        password: String,
        validFor: Int,
    ): Either<AuthorizationPasswordVerificationError, TemporaryPasswordState>

    suspend fun getTemporaryPasswordState(): Either<TelegramError, TemporaryPasswordState>

    suspend fun setLoginEmailAddress(
        newLoginEmailAddress: String,
    ): Either<AuthorizationSendEmailCodeError, EmailAddressAuthenticationCodeInfo>

    @Suppress("ktlint:standard:max-line-length")
    suspend fun resendLoginEmailAddressCode(): Either<AuthorizationSendEmailCodeError, EmailAddressAuthenticationCodeInfo>

    suspend fun checkLoginEmailAddressCode(code: String): Either<AuthorizationEmailVerificationError, Unit>

    suspend fun deleteAccount(
        reason: String,
        password: String,
    ): Either<DeleteAccountError, Unit>
}
