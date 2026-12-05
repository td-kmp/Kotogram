package com.xbot.kotogram.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontFamily
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.resources.FormattedTextStyles
import com.xbot.kotogram.core.resources.extensions.toAnnotatedString
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.TextEntity

@Composable
fun RichText(
    text: FormattedText,
    modifier: Modifier = Modifier,
    onEntityClick: ((TextEntity) -> Unit)? = null,
) {
    val colors = KotogramTheme.colors
    val styles = remember(colors) {
        FormattedTextStyles(
            code = SpanStyle(fontFamily = FontFamily.Monospace, background = colors.surfaceContainerHighest),
            spoiler = SpanStyle(background = colors.surfaceContainerHighest),
            link = TextLinkStyles(style = SpanStyle(color = colors.primary)),
        )
    }
    val annotated = remember(text, styles, onEntityClick) { text.toAnnotatedString(styles, onEntityClick) }
    Text(text = annotated, modifier = modifier)
}
