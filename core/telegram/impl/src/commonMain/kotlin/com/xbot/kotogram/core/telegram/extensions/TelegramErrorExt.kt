@file:Suppress("TooManyFunctions")

package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.auth.AccountResetError
import com.xbot.kotogram.core.telegram.auth.AuthorizationCodeRequestError
import com.xbot.kotogram.core.telegram.auth.AuthorizationCodeVerificationError
import com.xbot.kotogram.core.telegram.auth.AuthorizationEmailResetError
import com.xbot.kotogram.core.telegram.auth.AuthorizationEmailVerificationError
import com.xbot.kotogram.core.telegram.auth.AuthorizationPasswordVerificationError
import com.xbot.kotogram.core.telegram.auth.AuthorizationSendEmailCodeError
import com.xbot.kotogram.core.telegram.auth.ConfirmTwoStepRecoveryEmailError
import com.xbot.kotogram.core.telegram.auth.ExportAuthTransferTokenError
import com.xbot.kotogram.core.telegram.auth.PasswordRecoveryError
import com.xbot.kotogram.core.telegram.auth.RequestTwoStepPasswordResetError
import com.xbot.kotogram.core.telegram.auth.RequestTwoStepVerificationPasswordRecoveryCodeError
import com.xbot.kotogram.core.telegram.auth.ResendTwoStepRecoveryEmailError
import com.xbot.kotogram.core.telegram.auth.SignUpError
import com.xbot.kotogram.core.telegram.auth.UpdateTwoStepVerificationPasswordError
import kotlin.time.Duration.Companion.seconds

// Adapted from TelegramCore's Authorization.swift and TwoStepVerification.swift: which server error is which case.
internal fun TelegramError.toAuthorizationCodeRequestError(): AuthorizationCodeRequestError = when {
    isFlood -> AuthorizationCodeRequestError.LimitExceeded
    serverError == "PHONE_NUMBER_INVALID" -> AuthorizationCodeRequestError.InvalidPhoneNumber
    serverError == "PHONE_NUMBER_FLOOD" -> AuthorizationCodeRequestError.PhoneLimitExceeded
    serverError == "PHONE_NUMBER_BANNED" -> AuthorizationCodeRequestError.PhoneBanned
    serverError == "UPDATE_APP_TO_LOGIN" -> AuthorizationCodeRequestError.AppOutdated
    else -> AuthorizationCodeRequestError.Generic(this)
}

internal fun TelegramError.toAuthorizationCodeVerificationError(): AuthorizationCodeVerificationError = when {
    isFlood -> AuthorizationCodeVerificationError.LimitExceeded
    serverError in INVALID_CODES -> AuthorizationCodeVerificationError.InvalidCode
    serverError in EXPIRED_CODES -> AuthorizationCodeVerificationError.CodeExpired
    serverError == "EMAIL_TOKEN_INVALID" -> AuthorizationCodeVerificationError.InvalidEmailToken
    serverError == "EMAIL_ADDRESS_INVALID" -> AuthorizationCodeVerificationError.InvalidEmailAddress
    else -> AuthorizationCodeVerificationError.Generic(this)
}

internal fun TelegramError.toExportAuthTransferTokenError(): ExportAuthTransferTokenError = when {
    isFlood -> ExportAuthTransferTokenError.LimitExceeded
    else -> ExportAuthTransferTokenError.Generic(this)
}

internal fun TelegramError.toAuthorizationSendEmailCodeError(): AuthorizationSendEmailCodeError = when {
    isFlood -> AuthorizationSendEmailCodeError.LimitExceeded
    serverError in EXPIRED_CODES -> AuthorizationSendEmailCodeError.CodeExpired
    serverError?.startsWith("EMAIL_INVALID") == true -> AuthorizationSendEmailCodeError.InvalidEmail
    serverError?.startsWith("EMAIL_NOT_ALLOWED") == true -> AuthorizationSendEmailCodeError.EmailNotAllowed
    else -> AuthorizationSendEmailCodeError.Generic(this)
}

internal fun TelegramError.toAuthorizationEmailVerificationError(): AuthorizationEmailVerificationError = when {
    isFlood -> AuthorizationEmailVerificationError.LimitExceeded
    serverError in EXPIRED_EMAIL_CODES -> AuthorizationEmailVerificationError.CodeExpired
    serverError in INVALID_EMAIL_CODES -> AuthorizationEmailVerificationError.InvalidCode
    serverError == "EMAIL_TOKEN_INVALID" -> AuthorizationEmailVerificationError.InvalidEmailToken
    serverError == "EMAIL_NOT_ALLOWED" -> AuthorizationEmailVerificationError.EmailNotAllowed
    else -> AuthorizationEmailVerificationError.Generic(this)
}

internal fun TelegramError.toAuthorizationEmailResetError(): AuthorizationEmailResetError = when {
    isFlood -> AuthorizationEmailResetError.LimitExceeded
    serverError in EXPIRED_CODES -> AuthorizationEmailResetError.CodeExpired
    serverError == "TASK_ALREADY_EXISTS" -> AuthorizationEmailResetError.AlreadyInProgress
    else -> AuthorizationEmailResetError.Generic(this)
}

internal fun TelegramError.toAuthorizationPasswordVerificationError(): AuthorizationPasswordVerificationError = when {
    isFlood -> AuthorizationPasswordVerificationError.LimitExceeded
    serverError == "PASSWORD_HASH_INVALID" -> AuthorizationPasswordVerificationError.InvalidPassword
    else -> AuthorizationPasswordVerificationError.Generic(this)
}

internal fun TelegramError.toRequestTwoStepVerificationPasswordRecoveryCodeError() = when {
    isFlood -> RequestTwoStepVerificationPasswordRecoveryCodeError.LimitExceeded
    else -> RequestTwoStepVerificationPasswordRecoveryCodeError.Generic(this)
}

internal fun TelegramError.toPasswordRecoveryError(): PasswordRecoveryError = when {
    isFlood -> PasswordRecoveryError.LimitExceeded
    serverError?.startsWith("PASSWORD_RECOVERY_EXPIRED") == true -> PasswordRecoveryError.Expired
    this is TelegramError.Request -> PasswordRecoveryError.InvalidCode
    else -> PasswordRecoveryError.Generic(this)
}

internal fun TelegramError.toAccountResetError(): AccountResetError {
    val wait = serverError?.removePrefix(CONFIRM_WAIT)?.takeIf { serverError != it }?.toLongOrNull()
    return when {
        wait != null -> AccountResetError.AwaitingReset(wait.seconds)
        isFlood || serverError == "2FA_RECENT_CONFIRM" -> AccountResetError.LimitExceeded
        else -> AccountResetError.Generic(this)
    }
}

internal fun TelegramError.toSignUpError(): SignUpError = when {
    isFlood -> SignUpError.LimitExceeded
    serverError == "PHONE_CODE_EXPIRED" -> SignUpError.CodeExpired
    serverError == "FIRSTNAME_INVALID" -> SignUpError.InvalidFirstName
    serverError == "LASTNAME_INVALID" -> SignUpError.InvalidLastName
    else -> SignUpError.Generic(this)
}

internal fun TelegramError.toUpdateTwoStepVerificationPasswordError(): UpdateTwoStepVerificationPasswordError = when {
    serverError == "EMAIL_INVALID" -> UpdateTwoStepVerificationPasswordError.InvalidEmail
    else -> UpdateTwoStepVerificationPasswordError.Generic(this)
}

internal fun TelegramError.toConfirmTwoStepRecoveryEmailError(): ConfirmTwoStepRecoveryEmailError = when {
    isFlood -> ConfirmTwoStepRecoveryEmailError.Flood
    serverError == "EMAIL_INVALID" -> ConfirmTwoStepRecoveryEmailError.InvalidEmail
    serverError == "CODE_INVALID" -> ConfirmTwoStepRecoveryEmailError.InvalidCode
    serverError == "EMAIL_HASH_EXPIRED" -> ConfirmTwoStepRecoveryEmailError.Expired
    else -> ConfirmTwoStepRecoveryEmailError.Generic(this)
}

internal fun TelegramError.toResendTwoStepRecoveryEmailError(): ResendTwoStepRecoveryEmailError = when {
    isFlood -> ResendTwoStepRecoveryEmailError.Flood
    else -> ResendTwoStepRecoveryEmailError.Generic(this)
}

internal fun TelegramError.toRequestTwoStepPasswordResetError(): RequestTwoStepPasswordResetError = when (this) {
    is TelegramError.TooManyRequests -> RequestTwoStepPasswordResetError.LimitExceeded(retryAfter)
    else -> RequestTwoStepPasswordResetError.Generic(this)
}

private val TelegramError.serverError: String?
    get() = (this as? TelegramError.Request)?.message

private val TelegramError.isFlood: Boolean
    get() = this is TelegramError.TooManyRequests || serverError?.startsWith("FLOOD_WAIT") == true

private val INVALID_CODES: Set<String> = ["PHONE_CODE_INVALID", "PHONE_CODE_EMPTY", "EMAIL_CODE_INVALID"]
private val EXPIRED_CODES: Set<String> = ["CODE_HASH_EXPIRED", "PHONE_CODE_EXPIRED"]
private val INVALID_EMAIL_CODES: Set<String> = [
    "PHONE_CODE_INVALID",
    "PHONE_CODE_EMPTY",
    "EMAIL_CODE_INVALID",
    "CODE_INVALID",
]
private val EXPIRED_EMAIL_CODES: Set<String> = ["CODE_HASH_EXPIRED", "PHONE_CODE_EXPIRED", "EMAIL_VERIFY_EXPIRED"]
private const val CONFIRM_WAIT = "2FA_CONFIRM_WAIT_"
