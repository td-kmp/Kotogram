package com.xbot.kotogram.core.telegram.auth

import arrow.core.Either
import io.xbot.tdlib.api.AuthorizationState
import kotlinx.coroutines.flow.Flow

// Adapted from TelegramCore's TelegramEngineUnauthorized.Auth and the sign-in requests of Authorization.swift.
@Suppress("TooManyFunctions")
interface UnauthorizedAuthRepository {
    val authorizationState: Flow<AuthorizationState>

    suspend fun setAuthenticationPhoneNumber(phoneNumber: String): Either<AuthorizationCodeRequestError, Unit>

    suspend fun resendAuthenticationCode(): Either<AuthorizationCodeRequestError, Unit>

    suspend fun reportAuthenticationCodeMissing(mobileNetworkCode: String): Either<ReportMissingCodeError, Unit>

    suspend fun checkAuthenticationCode(code: String): Either<AuthorizationCodeVerificationError, Unit>

    suspend fun requestQrCodeAuthentication(): Either<ExportAuthTransferTokenError, Unit>

    suspend fun setAuthenticationEmailAddress(emailAddress: String): Either<AuthorizationSendEmailCodeError, Unit>

    suspend fun checkAuthenticationEmailCode(code: String): Either<AuthorizationEmailVerificationError, Unit>

    suspend fun resetAuthenticationEmailAddress(): Either<AuthorizationEmailResetError, Unit>

    suspend fun checkAuthenticationPassword(password: String): Either<AuthorizationPasswordVerificationError, Unit>

    @Suppress("ktlint:standard:max-line-length")
    suspend fun requestAuthenticationPasswordRecovery(): Either<RequestTwoStepVerificationPasswordRecoveryCodeError, Unit>

    suspend fun checkAuthenticationPasswordRecoveryCode(recoveryCode: String): Either<PasswordRecoveryError, Unit>

    suspend fun recoverAuthenticationPassword(
        recoveryCode: String,
        newPassword: String,
        newHint: String,
    ): Either<PasswordRecoveryError, Unit>

    suspend fun deleteAccount(reason: String): Either<AccountResetError, Unit>

    suspend fun registerUser(
        firstName: String,
        lastName: String,
        photo: ByteArray?,
    ): Either<SignUpError, Unit>
}
