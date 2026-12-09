package com.xbot.kotogram.feature.auth.impl

import arrow.core.Either
import arrow.core.right
import com.xbot.kotogram.core.telegram.auth.AuthorizationCodeRequestError
import com.xbot.kotogram.core.telegram.auth.UnauthorizedAuthRepository
import io.xbot.tdlib.api.AuthorizationState
import io.xbot.tdlib.api.AuthorizationStateWaitPhoneNumber
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.merge

@Suppress("TooManyFunctions")
internal class FakeUnauthorizedAuthRepository : UnauthorizedAuthRepository {
    val state = MutableStateFlow<AuthorizationState>(AuthorizationStateWaitPhoneNumber)

    private val resent = MutableSharedFlow<AuthorizationState>(extraBufferCapacity = RESENT_CAPACITY)

    override val authorizationState: Flow<AuthorizationState> = merge(state, resent)

    fun resendState() {
        val _ = resent.tryEmit(state.value)
    }

    val phoneNumbers = mutableListOf<String>()

    var phoneNumberResult: Either<AuthorizationCodeRequestError, Unit> = Unit.right()

    override suspend fun setAuthenticationPhoneNumber(
        phoneNumber: String,
    ): Either<AuthorizationCodeRequestError, Unit> {
        phoneNumbers += phoneNumber
        return phoneNumberResult
    }

    override suspend fun resendAuthenticationCode() = Unit.right()

    override suspend fun reportAuthenticationCodeMissing(mobileNetworkCode: String) = Unit.right()

    override suspend fun checkAuthenticationCode(code: String) = Unit.right()

    override suspend fun requestQrCodeAuthentication() = Unit.right()

    override suspend fun setAuthenticationEmailAddress(emailAddress: String) = Unit.right()

    override suspend fun checkAuthenticationEmailCode(code: String) = Unit.right()

    override suspend fun resetAuthenticationEmailAddress() = Unit.right()

    override suspend fun checkAuthenticationPassword(password: String) = Unit.right()

    override suspend fun requestAuthenticationPasswordRecovery() = Unit.right()

    override suspend fun checkAuthenticationPasswordRecoveryCode(recoveryCode: String) = Unit.right()

    override suspend fun recoverAuthenticationPassword(
        recoveryCode: String,
        newPassword: String,
        newHint: String,
    ) = Unit.right()

    override suspend fun deleteAccount(reason: String) = Unit.right()

    override suspend fun registerUser(
        firstName: String,
        lastName: String,
        photo: ByteArray?,
    ) = Unit.right()
}

private const val RESENT_CAPACITY = 8
