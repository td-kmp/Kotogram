package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.LinkPreview
import io.xbot.tdlib.api.LinkPreviewOptions
import io.xbot.tdlib.api.WebPageInstantView

interface WebPageRepository {
    suspend fun getLinkPreview(
        text: FormattedText,
        linkPreviewOptions: LinkPreviewOptions?,
    ): Either<TelegramError, LinkPreview>

    suspend fun getWebPageInstantView(
        url: String,
        onlyLocal: Boolean,
    ): Either<TelegramError, WebPageInstantView>
}
