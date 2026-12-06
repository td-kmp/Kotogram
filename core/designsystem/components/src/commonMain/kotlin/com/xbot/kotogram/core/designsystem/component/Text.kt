@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.style.CommonStyle
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.MutableStyleState
import androidx.compose.foundation.style.StyleResolver
import androidx.compose.foundation.style.contentColor
import androidx.compose.foundation.style.styleResolver
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

// Adapted from Material 3's Text, with its colour from the style of the nearest styled ancestor (M3's StyleLocals, aosp/4348773, in review).
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign = TextAlign.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
) {
    val resolver = rememberContentResolver()
    BasicText(
        text = text,
        modifier = modifier.styleResolver(resolver),
        style = style.merge(textAlign = textAlign),
        onTextLayout = onTextLayout,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        color = rememberContentColor(resolver, color.takeOrElse { style.color }),
    )
}

@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign = TextAlign.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current,
) {
    val resolver = rememberContentResolver()
    BasicText(
        text = text,
        modifier = modifier.styleResolver(resolver),
        style = style.merge(textAlign = textAlign),
        onTextLayout = onTextLayout,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        inlineContent = inlineContent,
        color = rememberContentColor(resolver, color.takeOrElse { style.color }),
    )
}

@Composable
internal fun Text(
    text: String,
    color: ColorProducer,
    modifier: Modifier = Modifier,
    overflow: TextOverflow = TextOverflow.Clip,
    maxLines: Int = Int.MAX_VALUE,
    style: TextStyle = LocalTextStyle.current,
) {
    BasicText(text = text, modifier = modifier, style = style, overflow = overflow, maxLines = maxLines, color = color)
}

@Composable
internal fun rememberContentResolver(): StyleResolver = remember {
    StyleResolver(ContentStyle, MutableStyleState(null))
}

@Composable
internal fun rememberContentColor(
    resolver: StyleResolver,
    color: Color,
): ColorProducer {
    val fixed by rememberUpdatedState(color)
    val fallback by rememberUpdatedState(LocalContentColor.current)
    return remember(resolver) {
        ColorProducer { fixed.takeOrElse { resolver.resolve { contentColor }.takeOrElse { fallback } } }
    }
}

private val ContentStyle = CommonStyle { }
