@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.NestedStyleKey
import androidx.compose.foundation.style.NestedStyleProviderStyleScope
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.StyleState
import androidx.compose.foundation.style.StyleStateKey
import androidx.compose.foundation.style.contentColor
import androidx.compose.foundation.style.contentPadding
import androidx.compose.foundation.style.disabled
import androidx.compose.foundation.style.rememberUpdatedStyleState
import androidx.compose.foundation.style.state
import androidx.compose.foundation.style.styleAppearance
import androidx.compose.foundation.style.styleContentPadding
import androidx.compose.foundation.style.styleGraphicsLayer
import androidx.compose.foundation.style.stylePlacement
import androidx.compose.foundation.style.stylePropertyOf
import androidx.compose.foundation.style.styleResolver
import androidx.compose.foundation.style.toCommonStyle
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.PreviewKotogram
import com.xbot.kotogram.core.designsystem.PreviewKotogramLaptop
import com.xbot.kotogram.core.designsystem.component.ListItemPosition.First
import com.xbot.kotogram.core.designsystem.component.ListItemPosition.Last
import com.xbot.kotogram.core.designsystem.component.ListItemPosition.Middle
import com.xbot.kotogram.core.designsystem.component.ListItemPosition.Single
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.designsystem.style.laptop
import com.xbot.kotogram.core.designsystem.style.mediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.rememberNestedStyleResolver
import com.xbot.kotogram.core.designsystem.style.rememberStyleResolvers
import com.xbot.kotogram.core.designsystem.style.styleResolvers
import com.xbot.kotogram.core.designsystem.style.theme
import com.xbot.kotogram.core.designsystem.style.then

enum class ListItemPosition { Single, First, Middle, Last }

@Composable
fun ListItem(
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    overlineContent: @Composable (() -> Unit)? = null,
    supportingContent: @Composable (() -> Unit)? = null,
    leadingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    position: ListItemPosition? = null,
    style: ListItemStyle = ListItemStyle,
    interactionSource: MutableInteractionSource? = null,
) {
    val twoLine = supportingContent != null || overlineContent != null
    val state = rememberUpdatedStyleState(null) {
        it.isEnabled = enabled
        it[TwoLine] = twoLine
        it[GroupSingle] = position == Single
        it[GroupFirst] = position == First
        it[GroupLast] = position == Last
    }
    val resolvers = rememberStyleResolvers(ListItemStyle.Adaptive, style, ::ListItemStyleScopeImpl, state)
    val resolver = resolvers.properties
    val hasDivider = position == First || position == Middle
    val lineGap = if (mediaQueryInfo().isLaptop) LaptopLineGap else LineGap
    val typography = KotogramTheme.typography
    var rowStart by remember { mutableFloatStateOf(0f) }
    var textStart by remember { mutableFloatStateOf(0f) }
    Row(
        modifier = modifier
            .styleResolvers(resolvers)
            .styleGraphicsLayer(resolver)
            .stylePlacement(resolver)
            .styleAppearance(resolver)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = KotogramTheme.indication,
                        enabled = enabled,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .onPlaced { rowStart = it.positionInRoot().x }
            .drawBehind {
                if (hasDivider) {
                    val y = size.height - DividerThickness.toPx() / 2
                    drawLine(
                        color = resolver.resolve { DividerColor.value },
                        start = Offset(textStart - rowStart, y),
                        end = Offset(size.width, y),
                        strokeWidth = DividerThickness.toPx(),
                    )
                }
            }
            .styleContentPadding(resolver),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingContent != null) {
            Slot(LeadingSlot, state, typography.bodyLarge, Modifier.padding(end = LeadingGap), leadingContent)
        }
        val text = rememberNestedStyleResolver(TextSlot, state)
        Column(
            modifier = Modifier
                .weight(1f)
                .onPlaced { textStart = it.positionInRoot().x }
                .styleResolver(text)
                .styleContentPadding(text),
            verticalArrangement = Arrangement.spacedBy(lineGap),
        ) {
            if (overlineContent != null) Slot(OverlineSlot, state, typography.labelSmall, content = overlineContent)
            Slot(HeadlineSlot, state, typography.bodyLarge, content = headlineContent)
            if (supportingContent != null) {
                Slot(SupportingSlot, state, typography.bodyMedium, content = supportingContent)
            }
        }
        if (trailingContent != null) {
            Slot(TrailingSlot, state, typography.bodyLarge, Modifier.padding(start = TrailingGap), trailingContent)
        }
    }
}

@Composable
private fun Slot(
    key: NestedStyleKey,
    state: StyleState,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val resolver = rememberNestedStyleResolver(key, state)
    Box(modifier.styleResolver(resolver), contentAlignment = Alignment.Center, propagateMinConstraints = true) {
        CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.merge(textStyle), content = content)
    }
}

@PreviewKotogram
@Composable
private fun ListItemPreview() {
    Column(Modifier.padding(KotogramTheme.spacing.large)) {
        ListItem(
            headlineContent = { Text("Notifications") },
            leadingContent = { Icon(KotogramIcons.Bell, contentDescription = null) },
            trailingContent = { Icon(KotogramIcons.ChevronRight, contentDescription = null) },
            onClick = {},
            position = ListItemPosition.First,
        )
        ListItem(
            headlineContent = { Text("Language") },
            supportingContent = { Text("English") },
            leadingContent = { Icon(KotogramIcons.Globe, contentDescription = null) },
            onClick = {},
            position = ListItemPosition.Middle,
        )
        ListItem(
            headlineContent = { Text("Sync contacts") },
            trailingContent = { Switch(checked = true, onCheckedChange = null) },
            position = ListItemPosition.Last,
        )
    }
}

@PreviewKotogramLaptop
@Composable
private fun ListItemLaptopPreview() = ListItemPreview()

@Suppress("MagicNumber")
fun interface ListItemStyle : CustomStyle<ListItemStyleScope> {
    companion object : ListItemStyle {
        override fun ListItemStyleScope.applyStyle() {}

        val Default = ListItemStyle {
            minHeight(52.dp)
            contentPadding(horizontal = 20.dp, vertical = 9.dp)
            background(theme.colors.surface)
            groupShape(RoundedCornerShape(26.dp))
            dividerColor(theme.colors.outlineVariant)
            state(TwoLine) { minHeight(62.dp) }
            textColumn { state(TwoLine) { contentPaddingBottom(2.67.dp) } }
            headline { slotColor(theme.colors.onSurface) }
            overline { slotColor(theme.colors.onSurfaceVariant) }
            supporting { slotColor(theme.colors.onSurfaceVariant) }
            leading { slotColor(theme.colors.onSurfaceVariant) }
            trailing { slotColor(theme.colors.onSurfaceVariant) }
        }

        val Adaptive = Default then ListItemStyle {
            laptop {
                minHeight(44.dp)
                contentPadding(horizontal = 14.dp, vertical = 12.dp)
                state(TwoLine) { minHeight(44.dp) }
                textColumn { state(TwoLine) { contentPaddingBottom(0.dp) } }
                groupShape(theme.shapes.medium)
            }
        }
    }
}

interface ListItemStyleScope :
    StyleScope,
    NestedStyleProviderStyleScope {
    fun groupShape(value: CornerBasedShape) {
        shape(RectangleShape)
        clip()
        state(GroupSingle) { shape(value) }
        state(GroupFirst) { shape(value.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)) }
        state(GroupLast) { shape(value.copy(topStart = ZeroCornerSize, topEnd = ZeroCornerSize)) }
    }

    fun dividerColor(value: Color) = DividerColor.provide(value)

    fun headline(style: Style) = provideNestedStyle(HeadlineSlot, style.toCommonStyle())

    fun overline(style: Style) = provideNestedStyle(OverlineSlot, style.toCommonStyle())

    fun supporting(style: Style) = provideNestedStyle(SupportingSlot, style.toCommonStyle())

    fun leading(style: Style) = provideNestedStyle(LeadingSlot, style.toCommonStyle())

    fun trailing(style: Style) = provideNestedStyle(TrailingSlot, style.toCommonStyle())
}

private class ListItemStyleScopeImpl(
    style: StyleScope,
    nested: NestedStyleProviderStyleScope,
) : StyleScope by style,
    NestedStyleProviderStyleScope by nested,
    ListItemStyleScope

private fun ListItemStyleScope.textColumn(style: Style) = provideNestedStyle(TextSlot, style.toCommonStyle())

private fun StyleScope.slotColor(color: Color) {
    contentColor(color)
    disabled { contentColor(theme.colors.onSurface.copy(alpha = DISABLED_ALPHA)) }
}

private val TwoLine = StyleStateKey(false)
private val GroupSingle = StyleStateKey(false)
private val GroupFirst = StyleStateKey(false)
private val GroupLast = StyleStateKey(false)
private val HeadlineSlot = NestedStyleKey("ListItem.Headline")
private val OverlineSlot = NestedStyleKey("ListItem.Overline")
private val SupportingSlot = NestedStyleKey("ListItem.Supporting")
private val LeadingSlot = NestedStyleKey("ListItem.Leading")
private val TrailingSlot = NestedStyleKey("ListItem.Trailing")
private val TextSlot = NestedStyleKey("ListItem.Text")
private val DividerColor = stylePropertyOf("ListItem.DividerColor", ::lerp) { Color.Unspecified }
private val DividerThickness = 1.dp
private val LeadingGap = 12.dp
private val TrailingGap = 10.dp
private val LineGap = 3.dp
private val LaptopLineGap = 2.dp
private const val DISABLED_ALPHA = 0.38f
