package com.xbot.kotogram.core.telegram.secureid

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.CheckEmailAddressVerificationCode
import io.xbot.tdlib.api.DeletePassportElement
import io.xbot.tdlib.api.EmailAddressAuthenticationCodeInfo
import io.xbot.tdlib.api.GetAllPassportElements
import io.xbot.tdlib.api.GetPassportAuthorizationForm
import io.xbot.tdlib.api.GetPassportAuthorizationFormAvailableElements
import io.xbot.tdlib.api.GetPassportElement
import io.xbot.tdlib.api.GetPreferredCountryLanguage
import io.xbot.tdlib.api.InputPassportElement
import io.xbot.tdlib.api.PassportAuthorizationForm
import io.xbot.tdlib.api.PassportElement
import io.xbot.tdlib.api.PassportElementType
import io.xbot.tdlib.api.PassportElements
import io.xbot.tdlib.api.PassportElementsWithErrors
import io.xbot.tdlib.api.ResendEmailAddressVerificationCode
import io.xbot.tdlib.api.SendEmailAddressVerificationCode
import io.xbot.tdlib.api.SendPassportAuthorizationForm
import io.xbot.tdlib.api.SetPassportElement

// Adapted from TelegramCore's TelegramEngine.SecureId; TDLib encrypts and decrypts with the password itself.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultSecureIdRepository(
    private val client: AccountClient,
) : SecureIdRepository {
    override suspend fun getPassportElement(
        type: PassportElementType,
        password: String,
    ): Either<TelegramError, PassportElement> = client.request(GetPassportElement(type = type, password = password))

    override suspend fun getAllPassportElements(password: String): Either<TelegramError, PassportElements> =
        client.request(GetAllPassportElements(password = password))

    override suspend fun setPassportElement(
        element: InputPassportElement,
        password: String,
    ): Either<TelegramError, PassportElement> = client.request(
        SetPassportElement(element = element, password = password),
    )

    override suspend fun deletePassportElement(type: PassportElementType): Either<TelegramError, Unit> =
        client.request(DeletePassportElement(type = type)).map { }

    override suspend fun getPreferredCountryLanguage(countryCode: String): Either<TelegramError, String> =
        client.request(GetPreferredCountryLanguage(countryCode = countryCode)).map { it.text }

    override suspend fun sendEmailAddressVerificationCode(
        emailAddress: String,
    ): Either<TelegramError, EmailAddressAuthenticationCodeInfo> =
        client.request(SendEmailAddressVerificationCode(emailAddress = emailAddress))

    override suspend fun resendEmailAddressVerificationCode() = client.request(ResendEmailAddressVerificationCode)

    override suspend fun checkEmailAddressVerificationCode(code: String): Either<TelegramError, Unit> =
        client.request(CheckEmailAddressVerificationCode(code = code)).map { }

    override suspend fun getPassportAuthorizationForm(
        botUserId: Long,
        scope: String,
        publicKey: String,
        nonce: String,
    ): Either<TelegramError, PassportAuthorizationForm> = client.request(
        GetPassportAuthorizationForm(botUserId = botUserId, scope = scope, publicKey = publicKey, nonce = nonce),
    )

    override suspend fun getPassportAuthorizationFormAvailableElements(
        authorizationFormId: Int,
        password: String,
    ): Either<TelegramError, PassportElementsWithErrors> = client.request(
        GetPassportAuthorizationFormAvailableElements(authorizationFormId = authorizationFormId, password = password),
    )

    override suspend fun sendPassportAuthorizationForm(
        authorizationFormId: Int,
        types: List<PassportElementType>,
    ): Either<TelegramError, Unit> = client.request(
        SendPassportAuthorizationForm(authorizationFormId = authorizationFormId, types = types),
    ).map { }
}
