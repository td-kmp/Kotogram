package com.xbot.kotogram.core.resources

import io.xbot.tdlib.api.FormattedText

sealed interface MessageDescription {
    class Formatted(
        val text: FormattedText,
        val hiddenCode: Boolean = false,
    ) : MessageDescription

    class Plain(
        val text: String,
    ) : MessageDescription

    class Resource(
        val resource: StringResource,
    ) : MessageDescription
}
