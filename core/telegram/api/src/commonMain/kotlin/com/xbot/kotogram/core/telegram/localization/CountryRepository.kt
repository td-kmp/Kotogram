package com.xbot.kotogram.core.telegram.localization

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.CountryInfo
import io.xbot.tdlib.api.PhoneNumberInfo

interface CountryRepository {
    suspend fun getCountriesList(): Either<TelegramError, List<CountryInfo>>

    suspend fun getCountryCode(): Either<TelegramError, String>

    suspend fun getPhoneNumberInfo(phoneNumberPrefix: String): Either<TelegramError, PhoneNumberInfo>
}
