package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.ConnectedAffiliateProgram
import io.xbot.tdlib.api.ConnectedAffiliatePrograms

internal fun ConnectedAffiliatePrograms.appending(next: ConnectedAffiliatePrograms): ConnectedAffiliatePrograms {
    val known = programs.mapTo(HashSet()) { it.url }
    return next.copy(programs = programs + next.programs.filter { it.url !in known })
}

internal fun ConnectedAffiliatePrograms.connecting(program: ConnectedAffiliateProgram): ConnectedAffiliatePrograms {
    val isKnown = programs.any { it.url == program.url }
    return copy(
        programs = [program] + programs.filter { it.url != program.url },
        totalCount = if (isKnown) totalCount else totalCount + 1,
    )
}

// Adapted from TelegramCore's EngineConnectedStarRefBotsContext.remove: a disconnected program leaves the list.
internal fun ConnectedAffiliatePrograms.disconnecting(url: String): ConnectedAffiliatePrograms {
    val kept = programs.filter { it.url != url }
    return copy(programs = kept, totalCount = maxOf(0, totalCount - (programs.size - kept.size)))
}
