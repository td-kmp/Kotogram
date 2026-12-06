package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.Currencies
import io.xbot.tdlib.api.OnRampPaymentAvailability
import io.xbot.tdlib.api.OnRampPaymentLimits
import io.xbot.tdlib.api.OnRampPaymentQuote
import io.xbot.tdlib.api.OnRampPaymentSession
import io.xbot.tdlib.api.OnRampProviders

interface OnRampRepository {
    suspend fun getOnRampProviders(cryptocurrency: String): Either<TelegramError, OnRampProviders>

    suspend fun getOnRampProviderBaseCurrencies(
        providerId: String,
        cryptocurrency: String,
    ): Either<TelegramError, Currencies>

    suspend fun getOnRampPaymentAvailability(
        providerId: String,
        cryptocurrency: String,
        baseCurrency: String,
    ): Either<TelegramError, OnRampPaymentAvailability>

    suspend fun getOnRampPaymentLimits(
        providerId: String,
        cryptocurrency: String,
        baseCurrency: String,
        paymentMethodName: String,
    ): Either<TelegramError, OnRampPaymentLimits>

    @Suppress("LongParameterList")
    suspend fun getOnRampPaymentQuote(
        providerId: String,
        cryptocurrency: String,
        baseCurrency: String,
        cryptocurrencyAmount: String,
        baseCurrencyAmount: String,
        paymentMethodName: String,
    ): Either<TelegramError, OnRampPaymentQuote>

    @Suppress("LongParameterList")
    suspend fun createOnRampPaymentSession(
        providerId: String,
        cryptocurrency: String,
        address: String,
        paymentMethodName: String,
        baseCurrency: String,
        cryptocurrencyAmount: String,
        baseCurrencyAmount: String,
        memo: String,
        theme: String,
        successReturnUrl: String,
        failReturnUrl: String,
    ): Either<TelegramError, OnRampPaymentSession>
}
