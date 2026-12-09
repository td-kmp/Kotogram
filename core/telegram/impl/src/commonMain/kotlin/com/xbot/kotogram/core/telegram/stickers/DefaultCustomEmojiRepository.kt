package com.xbot.kotogram.core.telegram.stickers

import arrow.core.Either
import arrow.core.raise.either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.GetCustomEmojiStickers
import io.xbot.tdlib.api.Sticker
import io.xbot.tdlib.api.StickerFullTypeCustomEmoji
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Adapted from TelegramCore's resolveInlineStickers: the stickers of custom emoji, asked once each.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultCustomEmojiRepository(
    private val client: AccountClient,
) : CustomEmojiRepository {
    private val mutex = Mutex()
    private val known = HashMap<Long, Sticker>()

    override suspend fun stickers(customEmojiIds: Set<Long>): Either<TelegramError, Map<Long, Sticker>> = either {
        val missing = mutex.withLock { customEmojiIds - known.keys }
        for (ids in missing.chunked(MAX_IDS_PER_REQUEST)) {
            val found = client.request(GetCustomEmojiStickers(customEmojiIds = ids)).bind()
            mutex.withLock {
                for (sticker in found.stickers) {
                    val type = sticker.fullType as? StickerFullTypeCustomEmoji ?: continue
                    known[type.customEmojiId] = sticker
                }
            }
        }
        mutex.withLock { customEmojiIds.mapNotNull { id -> known[id]?.let { id to it } }.toMap() }
    }

    private companion object {
        const val MAX_IDS_PER_REQUEST = 200
    }
}
