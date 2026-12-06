package com.xbot.kotogram.core.telegram.secureid

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.EmailAddressAuthenticationCodeInfo
import io.xbot.tdlib.api.InputPassportElement
import io.xbot.tdlib.api.PassportAuthorizationForm
import io.xbot.tdlib.api.PassportElement
import io.xbot.tdlib.api.PassportElementType
import io.xbot.tdlib.api.PassportElements
import io.xbot.tdlib.api.PassportElementsWithErrors

@Suppress("TooManyFunctions")
interface SecureIdRepository {
    suspend fun getPassportElement(
        type: PassportElementType,
        password: String,
    ): Either<TelegramError, PassportElement>

    suspend fun getAllPassportElements(password: String): Either<TelegramError, PassportElements>

    suspend fun setPassportElement(
        element: InputPassportElement,
        password: String,
    ): Either<TelegramError, PassportElement>

    suspend fun deletePassportElement(type: PassportElementType): Either<TelegramError, Unit>

    suspend fun getPreferredCountryLanguage(countryCode: String): Either<TelegramError, String>

    suspend fun sendEmailAddressVerificationCode(
        emailAddress: String,
    ): Either<TelegramError, EmailAddressAuthenticationCodeInfo>

    suspend fun resendEmailAddressVerificationCode(): Either<TelegramError, EmailAddressAuthenticationCodeInfo>

    suspend fun checkEmailAddressVerificationCode(code: String): Either<TelegramError, Unit>

    suspend fun getPassportAuthorizationForm(
        botUserId: Long,
        scope: String,
        publicKey: String,
        nonce: String,
    ): Either<TelegramError, PassportAuthorizationForm>

    suspend fun getPassportAuthorizationFormAvailableElements(
        authorizationFormId: Int,
        password: String,
    ): Either<TelegramError, PassportElementsWithErrors>

    suspend fun sendPassportAuthorizationForm(
        authorizationFormId: Int,
        types: List<PassportElementType>,
    ): Either<TelegramError, Unit>
}
