package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.CreateOnRampPaymentSession
import io.xbot.tdlib.api.Currencies
import io.xbot.tdlib.api.GetOnRampPaymentAvailability
import io.xbot.tdlib.api.GetOnRampPaymentLimits
import io.xbot.tdlib.api.GetOnRampPaymentQuote
import io.xbot.tdlib.api.GetOnRampProviderBaseCurrencies
import io.xbot.tdlib.api.GetOnRampProviders
import io.xbot.tdlib.api.OnRampPaymentAvailability
import io.xbot.tdlib.api.OnRampPaymentLimits
import io.xbot.tdlib.api.OnRampPaymentQuote
import io.xbot.tdlib.api.OnRampPaymentSession
import io.xbot.tdlib.api.OnRampProviders

// Adapted from TelegramCore's Onramp.swift, over TDLib's on-ramp payments.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultOnRampRepository(
    private val client: AccountClient,
) : OnRampRepository {
    override suspend fun getOnRampProviders(cryptocurrency: String): Either<TelegramError, OnRampProviders> =
        client.request(GetOnRampProviders(cryptocurrency = cryptocurrency))

    override suspend fun getOnRampProviderBaseCurrencies(
        providerId: String,
        cryptocurrency: String,
    ): Either<TelegramError, Currencies> = client.request(
        GetOnRampProviderBaseCurrencies(providerId = providerId, cryptocurrency = cryptocurrency),
    )

    override suspend fun getOnRampPaymentAvailability(
        providerId: String,
        cryptocurrency: String,
        baseCurrency: String,
    ): Either<TelegramError, OnRampPaymentAvailability> = client.request(
        GetOnRampPaymentAvailability(
            providerId = providerId,
            cryptocurrency = cryptocurrency,
            baseCurrency = baseCurrency,
        ),
    )

    override suspend fun getOnRampPaymentLimits(
        providerId: String,
        cryptocurrency: String,
        baseCurrency: String,
        paymentMethodName: String,
    ): Either<TelegramError, OnRampPaymentLimits> = client.request(
        GetOnRampPaymentLimits(
            providerId = providerId,
            cryptocurrency = cryptocurrency,
            baseCurrency = baseCurrency,
            paymentMethodName = paymentMethodName,
        ),
    )

    override suspend fun getOnRampPaymentQuote(
        providerId: String,
        cryptocurrency: String,
        baseCurrency: String,
        cryptocurrencyAmount: String,
        baseCurrencyAmount: String,
        paymentMethodName: String,
    ): Either<TelegramError, OnRampPaymentQuote> = client.request(
        GetOnRampPaymentQuote(
            providerId = providerId,
            cryptocurrency = cryptocurrency,
            baseCurrency = baseCurrency,
            cryptocurrencyAmount = cryptocurrencyAmount,
            baseCurrencyAmount = baseCurrencyAmount,
            paymentMethodName = paymentMethodName,
        ),
    )

    override suspend fun createOnRampPaymentSession(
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
    ): Either<TelegramError, OnRampPaymentSession> = client.request(
        CreateOnRampPaymentSession(
            providerId = providerId,
            cryptocurrency = cryptocurrency,
            address = address,
            paymentMethodName = paymentMethodName,
            baseCurrency = baseCurrency,
            cryptocurrencyAmount = cryptocurrencyAmount,
            baseCurrencyAmount = baseCurrencyAmount,
            memo = memo,
            theme = theme,
            successReturnUrl = successReturnUrl,
            failReturnUrl = failReturnUrl,
        ),
    )
}
