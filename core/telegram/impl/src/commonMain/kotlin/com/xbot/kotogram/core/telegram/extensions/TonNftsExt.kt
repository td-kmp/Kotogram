package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.TonNfts

internal fun TonNfts.appending(next: TonNfts): TonNfts {
    val known = nfts.mapTo(HashSet()) { it.address }
    return next.copy(nfts = nfts + next.nfts.filter { it.address !in known })
}
