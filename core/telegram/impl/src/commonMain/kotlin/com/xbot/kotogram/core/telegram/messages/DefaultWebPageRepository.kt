package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GetLinkPreview
import io.xbot.tdlib.api.GetWebPageInstantView
import io.xbot.tdlib.api.LinkPreview
import io.xbot.tdlib.api.LinkPreviewOptions
import io.xbot.tdlib.api.WebPageInstantView
import io.xbot.tdlib.client.TdClient

// Adapted from TelegramCore's webpage previews and instant pages, over TDLib's requests.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultWebPageRepository(
    private val client: TdClient,
) : WebPageRepository {
    override suspend fun getLinkPreview(
        text: FormattedText,
        linkPreviewOptions: LinkPreviewOptions?,
    ): Either<TelegramError, LinkPreview> = client.request(
        GetLinkPreview(text = text, linkPreviewOptions = linkPreviewOptions),
    )

    override suspend fun getWebPageInstantView(
        url: String,
        onlyLocal: Boolean,
    ): Either<TelegramError, WebPageInstantView> = client.request(
        GetWebPageInstantView(url = url, onlyLocal = onlyLocal),
    )
}
