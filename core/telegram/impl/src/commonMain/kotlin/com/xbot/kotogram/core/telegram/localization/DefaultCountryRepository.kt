package com.xbot.kotogram.core.telegram.localization

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.orTestNumber
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.CountryInfo
import io.xbot.tdlib.api.GetCountries
import io.xbot.tdlib.api.GetCountryCode
import io.xbot.tdlib.api.GetPhoneNumberInfo
import io.xbot.tdlib.api.PhoneNumberInfo

// Adapted from TelegramCore's getCountriesList; TDLib keeps the list in memory for the process.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultCountryRepository(
    private val client: AccountClient,
) : CountryRepository {
    override suspend fun getCountriesList(): Either<TelegramError, List<CountryInfo>> =
        client.request(GetCountries).map { it.countries }

    override suspend fun getCountryCode(): Either<TelegramError, String> =
        client.request(GetCountryCode).map { it.text }

    override suspend fun getPhoneNumberInfo(phoneNumberPrefix: String): Either<TelegramError, PhoneNumberInfo> =
        client.request(GetPhoneNumberInfo(phoneNumberPrefix = phoneNumberPrefix)).map {
            it.orTestNumber(phoneNumberPrefix)
        }
}
