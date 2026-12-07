package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.BlockList
import io.xbot.tdlib.api.MessageSender

internal data class BlockListChanged(
    val sender: MessageSender,
    val blockList: BlockList?,
) : AccountAction
