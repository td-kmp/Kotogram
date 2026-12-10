package com.xbot.kotogram.core.telegram.auth

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.extensions.withLoginToken
import io.xbot.tdlib.api.DeleteAccount
import io.xbot.tdlib.api.PhoneNumberAuthenticationSettings
import io.xbot.tdlib.api.RecoverAuthenticationPassword
import io.xbot.tdlib.api.RequestQrCodeAuthentication
import io.xbot.tdlib.api.SetAuthenticationPhoneNumber
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultUnauthorizedAuthRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-auth").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aQrCodeNamesTheAccountsAlreadySignedIn() = runTelegram(tdLib, root) {
        signIn(userId = 1)
        accounts.beginNewAuth()
        val auth = awaitAuth()

        auth.test.unauthorizedAuthRepository.requestQrCodeAuthentication()

        assertTrue(
            tdLib.requestsOf(clientOf(auth.id)).any {
                it is RequestQrCodeAuthentication &&
                    it.otherUserIds == [1L]
            },
        )
    }

    @Test
    fun aForgottenPasswordResetsTheAccountWithoutOne() = runTelegram(tdLib, root) {
        accounts.beginNewAuth()
        val auth = awaitAuth()

        auth.test.unauthorizedAuthRepository.deleteAccount(reason = "Forgot password")

        assertTrue(tdLib.requestsOf(clientOf(auth.id)).any { it is DeleteAccount && it.password.isEmpty() })
    }

    @Test
    fun aRecoveryCanSetANewPassword() = runTelegram(tdLib, root) {
        accounts.beginNewAuth()
        val auth = awaitAuth()

        auth.test.unauthorizedAuthRepository
            .recoverAuthenticationPassword(recoveryCode = "12345", newPassword = "new", newHint = "hint")

        val requests = tdLib.requestsOf(clientOf(auth.id))
        assertTrue(
            requests.any {
                it ==
                    RecoverAuthenticationPassword(recoveryCode = "12345", newPassword = "new", newHint = "hint")
            },
        )
    }

    @Test
    fun aPhoneNumberGoesWithMissedCallsAndTheStoredLoginTokens() = runTelegram(
        tdLib,
        root,
        before = { withLoginToken("older").withLoginToken("newer") },
    ) {
        val auth = awaitAuth()

        auth.test.unauthorizedAuthRepository.setAuthenticationPhoneNumber("+10000000000")

        val request = tdLib.requestsOf(clientOf(auth.id)).filterIsInstance<SetAuthenticationPhoneNumber>().single()
        assertEquals(
            PhoneNumberAuthenticationSettings(allowMissedCall = true, authenticationTokens = ["newer", "older"]),
            request.settings,
        )
    }
}
