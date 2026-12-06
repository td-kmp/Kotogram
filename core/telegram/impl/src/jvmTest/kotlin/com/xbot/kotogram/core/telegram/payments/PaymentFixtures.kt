package com.xbot.kotogram.core.telegram.payments

import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.Gift
import io.xbot.tdlib.api.LocalFile
import io.xbot.tdlib.api.ReceivedGift
import io.xbot.tdlib.api.RemoteFile
import io.xbot.tdlib.api.SentGiftRegular
import io.xbot.tdlib.api.Sticker
import io.xbot.tdlib.api.StickerFormatWebp
import io.xbot.tdlib.api.StickerFullTypeRegular

internal fun gift(id: Long) = Gift(
    id = id,
    sticker = Sticker(
        id = id,
        format = StickerFormatWebp,
        fullType = StickerFullTypeRegular(),
        sticker = File(id = id.toInt(), local = LocalFile(), remote = RemoteFile()),
    ),
)

internal fun receivedGift(
    receivedGiftId: String,
    isSaved: Boolean = true,
) = ReceivedGift(
    receivedGiftId = receivedGiftId,
    text = FormattedText(),
    gift = SentGiftRegular(gift = gift(1)),
    isSaved = isSaved,
)
