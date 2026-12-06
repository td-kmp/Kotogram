package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.InputCredentials
import io.xbot.tdlib.api.InputInvoice
import io.xbot.tdlib.api.PaymentForm
import io.xbot.tdlib.api.PaymentReceipt
import io.xbot.tdlib.api.PaymentResult
import io.xbot.tdlib.api.ThemeParameters

interface PaymentRepository {
    suspend fun getPaymentForm(
        inputInvoice: InputInvoice,
        theme: ThemeParameters?,
    ): Either<TelegramError, PaymentForm>

    @Suppress("LongParameterList")
    suspend fun sendPaymentForm(
        inputInvoice: InputInvoice,
        paymentFormId: Long,
        orderInfoId: String,
        shippingOptionId: String,
        credentials: InputCredentials?,
        tipAmount: Long,
    ): Either<TelegramError, PaymentResult>

    suspend fun getPaymentReceipt(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, PaymentReceipt>
}
