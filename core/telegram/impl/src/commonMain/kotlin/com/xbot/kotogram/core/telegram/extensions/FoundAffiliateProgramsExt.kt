package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.FoundAffiliatePrograms

internal fun FoundAffiliatePrograms.appending(next: FoundAffiliatePrograms): FoundAffiliatePrograms {
    val known = programs.mapTo(HashSet()) { it.botUserId }
    return next.copy(programs = programs + next.programs.filter { it.botUserId !in known })
}
