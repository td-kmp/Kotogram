package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.GetPaymentForm
import io.xbot.tdlib.api.GetPaymentReceipt
import io.xbot.tdlib.api.InputCredentials
import io.xbot.tdlib.api.InputInvoice
import io.xbot.tdlib.api.PaymentForm
import io.xbot.tdlib.api.PaymentReceipt
import io.xbot.tdlib.api.PaymentResult
import io.xbot.tdlib.api.SendPaymentForm
import io.xbot.tdlib.api.ThemeParameters

// Adapted from TelegramCore's BotPaymentForm: an invoice's form and its payment, in Stars without credentials.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultPaymentRepository(
    private val client: AccountClient,
) : PaymentRepository {
    override suspend fun getPaymentForm(
        inputInvoice: InputInvoice,
        theme: ThemeParameters?,
    ): Either<TelegramError, PaymentForm> = client.request(GetPaymentForm(inputInvoice = inputInvoice, theme = theme))

    override suspend fun sendPaymentForm(
        inputInvoice: InputInvoice,
        paymentFormId: Long,
        orderInfoId: String,
        shippingOptionId: String,
        credentials: InputCredentials?,
        tipAmount: Long,
    ): Either<TelegramError, PaymentResult> = client.request(
        SendPaymentForm(
            inputInvoice = inputInvoice,
            paymentFormId = paymentFormId,
            orderInfoId = orderInfoId,
            shippingOptionId = shippingOptionId,
            credentials = credentials,
            tipAmount = tipAmount,
        ),
    )

    override suspend fun getPaymentReceipt(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, PaymentReceipt> = client.request(GetPaymentReceipt(chatId = chatId, messageId = messageId))
}
