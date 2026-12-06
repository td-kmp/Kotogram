package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.auth.AccountResetError
import com.xbot.kotogram.core.telegram.auth.AuthorizationCodeRequestError
import com.xbot.kotogram.core.telegram.auth.AuthorizationCodeVerificationError
import com.xbot.kotogram.core.telegram.auth.AuthorizationEmailVerificationError
import com.xbot.kotogram.core.telegram.auth.PasswordRecoveryError
import com.xbot.kotogram.core.telegram.auth.SignUpError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

class TelegramErrorExtTest {
    @Test
    fun aCodeRequestTellsABannedNumberFromALimit() {
        assertEquals(
            AuthorizationCodeRequestError.PhoneBanned,
            server("PHONE_NUMBER_BANNED").toAuthorizationCodeRequestError(),
        )
        assertEquals(
            AuthorizationCodeRequestError.PhoneLimitExceeded,
            server("PHONE_NUMBER_FLOOD").toAuthorizationCodeRequestError(),
        )
        assertEquals(
            AuthorizationCodeRequestError.LimitExceeded,
            TelegramError.TooManyRequests(30.seconds).toAuthorizationCodeRequestError(),
        )
        assertEquals(
            AuthorizationCodeRequestError.AppOutdated,
            server("UPDATE_APP_TO_LOGIN").toAuthorizationCodeRequestError(),
        )
    }

    @Test
    fun anExpiredCodeIsExpiredForPhonesAndEmails() {
        assertEquals(
            AuthorizationCodeVerificationError.CodeExpired,
            server("PHONE_CODE_EXPIRED").toAuthorizationCodeVerificationError(),
        )
        assertEquals(
            AuthorizationEmailVerificationError.CodeExpired,
            server("EMAIL_VERIFY_EXPIRED").toAuthorizationEmailVerificationError(),
        )
        assertEquals(
            AuthorizationEmailVerificationError.InvalidCode,
            server("CODE_INVALID").toAuthorizationEmailVerificationError(),
        )
    }

    @Test
    fun anAccountResetWaitsAsTheServerSays() {
        assertEquals(AccountResetError.AwaitingReset(7.days), server("2FA_CONFIRM_WAIT_604800").toAccountResetError())
        assertEquals(AccountResetError.LimitExceeded, server("2FA_RECENT_CONFIRM").toAccountResetError())
    }

    @Test
    fun aRecoveryCodeIsInvalidUnlessItExpired() {
        assertEquals(PasswordRecoveryError.Expired, server("PASSWORD_RECOVERY_EXPIRED").toPasswordRecoveryError())
        assertEquals(PasswordRecoveryError.InvalidCode, server("CODE_INVALID").toPasswordRecoveryError())
        val unavailable = TelegramError.Unavailable("closed")
        assertEquals(PasswordRecoveryError.Generic(unavailable), unavailable.toPasswordRecoveryError())
    }

    @Test
    fun aSignUpNamesTheFieldTheServerRefused() {
        assertEquals(SignUpError.InvalidLastName, server("LASTNAME_INVALID").toSignUpError())
        assertEquals(SignUpError.InvalidFirstName, server("FIRSTNAME_INVALID").toSignUpError())
    }

    private fun server(message: String) = TelegramError.Request(code = 400, message = message)
}
