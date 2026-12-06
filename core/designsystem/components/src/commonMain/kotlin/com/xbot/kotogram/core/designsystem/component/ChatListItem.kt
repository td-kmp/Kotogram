@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.NestedStyleKey
import androidx.compose.foundation.style.NestedStyleProviderStyleScope
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.StyleProperty
import androidx.compose.foundation.style.StyleResolver
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.StyleState
import androidx.compose.foundation.style.StyleStateKey
import androidx.compose.foundation.style.animate
import androidx.compose.foundation.style.border
import androidx.compose.foundation.style.contentColor
import androidx.compose.foundation.style.rememberUpdatedStyleState
import androidx.compose.foundation.style.selected
import androidx.compose.foundation.style.state
import androidx.compose.foundation.style.stylePropertyOf
import androidx.compose.foundation.style.styleResolver
import androidx.compose.foundation.style.toCommonStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.style.laptop
import com.xbot.kotogram.core.designsystem.style.mediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.rememberNestedStyleResolver
import com.xbot.kotogram.core.designsystem.style.rememberStyleResolvers
import com.xbot.kotogram.core.designsystem.style.styleResolvers
import com.xbot.kotogram.core.designsystem.style.theme
import com.xbot.kotogram.core.designsystem.style.then
import kotlin.math.roundToInt

enum class MessageStatus { Sending, Sent, Read, Failed }

enum class ChatListItemSeparator { Inset, FullWidth }

@Immutable
sealed interface TitleMark {
    data object Verified : TitleMark

    data object Premium : TitleMark

    @Immutable
    data class Warning(
        val label: String,
    ) : TitleMark
}

@Stable
class ChatListItemScope internal constructor(
    internal val texts: ChatListItemTexts,
    internal val sizes: ChatListItemSizes,
    private val style: StyleResolver,
) {
    internal val containerColor = color(ContainerColor)
    internal val iconColor = color(IconColor)
    internal val checkColor = color(CheckColor)
    internal val pendingColor = color(PendingColor)
    internal val failedColor = color(FailedColor)
    internal val failedContentColor = color(FailedContentColor)
    internal val verifiedColor = color(VerifiedColor)
    internal val verifiedContentColor = color(VerifiedContentColor)
    internal val badgeColor = color(BadgeColor)
    internal val mutedBadgeColor = color(MutedBadgeColor)
    internal val reactionBadgeColor = color(ReactionBadgeColor)
    internal val onlineColor = color(OnlineColor)
    internal val voiceChatBarColor = color(VoiceChatBarColor)
    internal val autoDeleteContentColor = color(AutoDeleteContentColor)
    internal val subscriptionColor = color(SubscriptionColor)
    internal val secretColor = color(SecretColor)
    internal val premiumColor = color(PremiumColor)
    internal val generalTopicColor = color(GeneralTopicColor)
    internal val topicHighlightColor = color(TopicHighlightColor)
    internal val topicArrowColor = color(TopicArrowColor)
    internal val tagOverflowColor = color(TagOverflowColor)

    internal fun tagColor(index: Int) = ColorProducer {
        style.resolve { TagColors.value.getOrNull(index) ?: TagOverflowColor.value }
    }

    internal fun storyColors(
        live: Boolean,
        closeFriends: Boolean,
    ): List<Color> = style.resolve {
        when {
            live -> [StoryLiveTop.value, StoryLiveBottom.value]
            closeFriends -> [StoryCloseFriendsTop.value, StoryCloseFriendsBottom.value]
            else -> [StoryUnseenTop.value, StoryUnseenBottom.value]
        }
    }

    internal fun storySeenColor(): Color = style.resolve { StorySeenColor.value }

    private fun color(property: StyleProperty<Color>) = ColorProducer { style.resolve { property.value } }
}

@Composable
fun ChatListItem(
    onClick: () -> Unit,
    avatar: @Composable ChatListItemScope.() -> Unit,
    title: @Composable ChatListItemScope.() -> Unit,
    text: @Composable ChatListItemScope.() -> Unit,
    modifier: Modifier = Modifier,
    date: @Composable (ChatListItemScope.() -> Unit)? = null,
    badges: @Composable (ChatListItemScope.() -> Unit)? = null,
    pinned: Boolean = false,
    separator: ChatListItemSeparator = ChatListItemSeparator.Inset,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    style: ChatListItemStyle = ChatListItemStyle,
    interactionSource: MutableInteractionSource? = null,
) {
    ChatListItemLayout(
        selected = false,
        onClick = onClick,
        avatar = avatar,
        title = title,
        text = text,
        modifier = modifier,
        date = date,
        badges = badges,
        pinned = pinned,
        separator = separator,
        onLongClick = onLongClick,
        onLongClickLabel = onLongClickLabel,
        style = style,
        interactionSource = interactionSource,
        semantics = {},
    )
}

@Composable
fun ChatListItem(
    selected: Boolean,
    onClick: () -> Unit,
    avatar: @Composable ChatListItemScope.() -> Unit,
    title: @Composable ChatListItemScope.() -> Unit,
    text: @Composable ChatListItemScope.() -> Unit,
    modifier: Modifier = Modifier,
    date: @Composable (ChatListItemScope.() -> Unit)? = null,
    badges: @Composable (ChatListItemScope.() -> Unit)? = null,
    pinned: Boolean = false,
    separator: ChatListItemSeparator = ChatListItemSeparator.Inset,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    style: ChatListItemStyle = ChatListItemStyle,
    interactionSource: MutableInteractionSource? = null,
) {
    ChatListItemLayout(
        selected = selected,
        onClick = onClick,
        avatar = avatar,
        title = title,
        text = text,
        modifier = modifier,
        date = date,
        badges = badges,
        pinned = pinned,
        separator = separator,
        onLongClick = onLongClick,
        onLongClickLabel = onLongClickLabel,
        style = style,
        interactionSource = interactionSource,
        semantics = { this.selected = selected },
    )
}

@Suppress("LongParameterList")
@Composable
private fun ChatListItemLayout(
    selected: Boolean,
    onClick: () -> Unit,
    avatar: @Composable ChatListItemScope.() -> Unit,
    title: @Composable ChatListItemScope.() -> Unit,
    text: @Composable ChatListItemScope.() -> Unit,
    date: @Composable (ChatListItemScope.() -> Unit)?,
    badges: @Composable (ChatListItemScope.() -> Unit)?,
    pinned: Boolean,
    separator: ChatListItemSeparator,
    onLongClick: (() -> Unit)?,
    onLongClickLabel: String?,
    style: ChatListItemStyle,
    interactionSource: MutableInteractionSource?,
    semantics: SemanticsPropertyReceiver.() -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = rememberUpdatedStyleState(null) {
        it.isSelected = selected
        it[Pinned] = pinned
    }
    val resolvers = rememberStyleResolvers(ChatListItemStyle.Adaptive, style, ::ChatListItemStyleScopeImpl, state)
    val properties = resolvers.properties
    val sizes = if (mediaQueryInfo().isLaptop) LaptopSizes else TouchSizes
    val texts = rememberChatListItemTexts(sizes)
    val scope = remember(texts, sizes, properties) { ChatListItemScope(texts, sizes, properties) }
    Layout(
        modifier = modifier
            .semantics(mergeDescendants = true, properties = semantics)
            .styleResolvers(resolvers)
            .drawBehind { drawRect(scope.containerColor()) }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = KotogramTheme.indication,
                onLongClick = onLongClick,
                onLongClickLabel = onLongClickLabel,
                onClick = onClick,
            )
            .drawBehind {
                val inset = separator == Inset
                val avatarStart = properties.resolve { AvatarStart.value }
                val start = if (inset) (avatarStart + sizes.avatarSize + AvatarGap).toPx() else 0f
                val end = if (inset) properties.resolve { SeparatorEnd.value }.toPx() else 0f
                val color = properties.resolve { SeparatorColor.value }
                drawRect(color, Offset(start, size.height - 1f), Size(size.width - start - end, 1f))
            },
        content = {
            Box(Modifier.layoutId(Slot.Avatar), contentAlignment = Alignment.Center) { scope.avatar() }
            TextSlot(TitleSlot, state, texts.title, Modifier.layoutId(Slot.Title)) { scope.title() }
            if (date != null) TextSlot(DateSlot, state, texts.date, Modifier.layoutId(Slot.Date)) { scope.date() }
            TextSlot(TextLineSlot, state, texts.text, Modifier.layoutId(Slot.Text)) { scope.text() }
            if (badges != null) Box(Modifier.layoutId(Slot.Badges)) { scope.badges() }
        },
        measurePolicy = remember(properties, sizes) { ChatListItemMeasurePolicy(properties, sizes) },
    )
}

@Composable
private fun TextSlot(
    key: NestedStyleKey,
    state: StyleState,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val resolver = rememberNestedStyleResolver(key, state)
    Box(modifier.styleResolver(resolver)) { ProvideTextStyle(textStyle, content) }
}

private class ChatListItemMeasurePolicy(
    private val style: StyleResolver,
    private val sizes: ChatListItemSizes,
) : MeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        fun slot(slot: Slot) = measurables.firstOrNull { it.layoutId == slot }
        val avatarStart = style.resolve { AvatarStart.value }
        val contentEnd = style.resolve { ContentEnd.value }
        val dateEnd = style.resolve { DateEnd.value }
        val titleDateGap = style.resolve { TitleDateGap.value }
        val badgeBottom = style.resolve { BadgeBottom.value }
        val titleBaselinePx = style.resolve { TitleBaseline.value }.roundToPx()
        val textBaselinePx = style.resolve { TextBaseline.value }.toPx()
        val bottomPadding = style.resolve { BottomPadding.value }.toPx()
        val width = constraints.maxWidth
        val contentLeft = (avatarStart + sizes.avatarSize + AvatarGap).roundToPx()
        val contentRight = width - contentEnd.roundToPx()
        val contentWidth = (contentRight - contentLeft).coerceAtLeast(0)
        val date = slot(Slot.Date)?.measure(Constraints())
        val badges = slot(Slot.Badges)?.measure(Constraints())
        val dateReserve = date?.let { it.width + titleDateGap.roundToPx() } ?: 0
        val title = slot(Slot.Title)!!.measure(Constraints(maxWidth = (contentWidth - dateReserve).coerceAtLeast(0)))
        val badgeReserve = badges?.let { it.width + BadgeTextGap.roundToPx() } ?: 0
        val text = slot(Slot.Text)!!.measure(Constraints(maxWidth = (contentWidth - badgeReserve).coerceAtLeast(0)))
        val avatarPx = sizes.avatarSize.roundToPx()
        val avatar = slot(Slot.Avatar)!!.measure(Constraints.fixed(avatarPx, avatarPx))
        val height = (textBaselinePx + sizes.textLineHeight.toPx() + bottomPadding).roundToInt()
        return layout(width, height) {
            avatar.place(avatarStart.roundToPx(), (height - avatar.height) / 2)
            title.place(contentLeft, titleBaselinePx - title.baseline())
            date?.place(width - dateEnd.roundToPx() - date.width, titleBaselinePx - date.baseline())
            text.place(contentLeft, textBaselinePx.roundToInt() - text.baseline())
            badges?.place(contentRight - badges.width, height - badgeBottom.roundToPx() - badges.height)
        }
    }

    private fun Placeable.baseline(): Int = get(FirstBaseline).takeIf { it != AlignmentLine.Unspecified } ?: 0
}

@Immutable
internal class ChatListItemTexts(
    val title: TextStyle,
    val date: TextStyle,
    val author: TextStyle,
    val draft: TextStyle,
    val text: TextStyle,
    val badge: TextStyle,
    val smallLabel: TextStyle,
    val openApp: TextStyle,
    val ellipsisWidth: Float,
    val textInk: Float,
    val textEllipsis: Float,
)

@Immutable
internal class ChatListItemSizes(
    val avatarSize: Dp,
    val textLineHeight: TextUnit,
    val emojiStatusSize: Dp,
    val verifiedSize: Dp,
    val mutedIconSize: Dp,
    val statusIconSize: Dp,
    val badgeGap: Dp,
    val thumbnailSize: Dp,
)

@Composable
private fun rememberChatListItemTexts(sizes: ChatListItemSizes): ChatListItemTexts {
    val measurer = rememberTextMeasurer()
    val typography = KotogramTheme.typography
    val colors = KotogramTheme.colors
    return remember(typography, colors, sizes) {
        val lines = TextStyle(
            lineHeight = sizes.textLineHeight,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Top, LineHeightStyle.Trim.None),
        )
        ChatListItemTexts(
            title = typography.titleMedium,
            date = typography.labelMedium,
            author = typography.bodyMedium.merge(color = colors.onSurface).merge(lines),
            draft = typography.bodyMedium.merge(color = colors.error).merge(lines),
            text = typography.bodyMedium.merge(lines),
            badge = typography.labelSmallEmphasized.merge(fontFeatureSettings = "tnum"),
            smallLabel = typography.labelSmallEmphasized,
            openApp = typography.titleSmall,
            ellipsisWidth = measurer.measure("…", typography.titleMedium).size.width.toFloat(),
            textInk = measurer.measure(" ", typography.bodyMedium).size.height.toFloat(),
            textEllipsis = measurer.measure("…", typography.bodyMedium).size.width.toFloat(),
        )
    }
}

private enum class Slot { Avatar, Title, Date, Text, Badges }

@Suppress("MagicNumber")
fun interface ChatListItemStyle : CustomStyle<ChatListItemStyleScope> {
    companion object : ChatListItemStyle {
        override fun ChatListItemStyleScope.applyStyle() {}

        val Default = ChatListItemStyle {
            val colors = theme.colors
            avatarStart(16.dp)
            contentEnd(16.dp)
            dateEnd(16.667.dp)
            titleBaseline(23.333.sp)
            textBaseline(43.333.sp)
            bottomPadding(12.667.sp)
            titleDateGap(10.dp)
            badgeBottom(17.dp)
            separatorEnd(16.dp)
            animate(tween(PIN_MILLIS, easing = EaseInOut)) {
                containerColor(colors.surface)
                state(Pinned) { containerColor(colors.surfaceContainerHigh) }
                selected { containerColor(colors.secondaryContainer) }
            }
            separatorColor(colors.outlineVariant)
            iconColor(colors.outline)
            checkColor(colors.primary)
            pendingColor(colors.onSurfaceVariant)
            failedColor(colors.error)
            failedContentColor(colors.onError)
            verifiedColor(colors.primary)
            verifiedContentColor(colors.onPrimary)
            badgeColor(colors.primary)
            mutedBadgeColor(colors.outline)
            reactionBadgeColor(colors.error)
            onlineColor(colors.tertiary)
            storyUnseenColors(colors.tertiary, colors.primary)
            storyCloseFriendsColors(
                lerp(colors.tertiary, Color.White, LIGHTER),
                lerp(colors.tertiary, Color.Black, DARKER),
            )
            storyLiveColors(colors.error, colors.error)
            storySeenColor(colors.outline.copy(alpha = SEEN_ALPHA).compositeOver(colors.surface))
            voiceChatBarColor(colors.onTertiary)
            autoDeleteContentColor(Color.White)
            subscriptionColor(Color(0xFFFFB10D))
            secretColor(colors.tertiary)
            premiumColor(colors.primary)
            tagColors(
                [
                    Color(0xFFCC5049),
                    Color(0xFFD67722),
                    Color(0xFF955CDB),
                    Color(0xFF40A920),
                    Color(0xFF309EBA),
                    Color(0xFF368AD1),
                    Color(0xFFC7508B),
                ],
            )
            tagOverflowColor(colors.onSurfaceVariant)
            generalTopicColor(colors.outline)
            topicHighlightColor(lerp(colors.surfaceContainerHigh, colors.outline, HIGHLIGHT_MIX))
            topicArrowColor(colors.outline.copy(alpha = TOPIC_ARROW_ALPHA))
            title { contentColor(colors.onSurface) }
            date { contentColor(colors.onSurfaceVariant) }
            text { contentColor(colors.onSurfaceVariant) }
            countBadge {
                shape(CircleShape)
                background(colors.primary)
                contentColor(colors.onPrimary)
                state(MutedCountBadge) {
                    background(colors.outline)
                    contentColor(colors.surface)
                }
            }
            openApp {
                shape(RoundedCornerShape(percent = 50))
                clip()
                background(colors.primary)
                contentColor(colors.onPrimary)
            }
            label {
                val label = colors.onSurface.copy(alpha = LABEL_ALPHA)
                shape(RoundedCornerShape(4.dp))
                background(label.copy(alpha = label.alpha * LABEL_BACKGROUND))
                contentColor(label)
            }
            warning {
                shape(RoundedCornerShape(2.dp))
                border(1.dp, colors.error)
                contentColor(colors.error)
            }
            liveBadge {
                shape(RoundedCornerShape(percent = 50))
                background(colors.error)
                contentColor(colors.onError)
            }
        }

        val Adaptive = Default then ChatListItemStyle {
            laptop {
                avatarStart(10.dp)
                contentEnd(9.dp)
                dateEnd(9.dp)
                titleBaseline(21.333.sp)
                textBaseline(40.sp)
                bottomPadding(14.sp)
                titleDateGap(9.dp)
                badgeBottom(10.dp)
                separatorEnd(0.dp)
            }
        }
    }
}

@Suppress("TooManyFunctions")
interface ChatListItemStyleScope :
    StyleScope,
    NestedStyleProviderStyleScope {
    fun avatarStart(value: Dp) = AvatarStart.provide(value)

    fun contentEnd(value: Dp) = ContentEnd.provide(value)

    fun dateEnd(value: Dp) = DateEnd.provide(value)

    fun titleBaseline(value: TextUnit) = TitleBaseline.provide(value)

    fun textBaseline(value: TextUnit) = TextBaseline.provide(value)

    fun bottomPadding(value: TextUnit) = BottomPadding.provide(value)

    fun titleDateGap(value: Dp) = TitleDateGap.provide(value)

    fun badgeBottom(value: Dp) = BadgeBottom.provide(value)

    fun separatorEnd(value: Dp) = SeparatorEnd.provide(value)

    fun containerColor(value: Color) = ContainerColor.provide(value)

    fun separatorColor(value: Color) = SeparatorColor.provide(value)

    fun iconColor(value: Color) = IconColor.provide(value)

    fun checkColor(value: Color) = CheckColor.provide(value)

    fun pendingColor(value: Color) = PendingColor.provide(value)

    fun failedColor(value: Color) = FailedColor.provide(value)

    fun failedContentColor(value: Color) = FailedContentColor.provide(value)

    fun verifiedColor(value: Color) = VerifiedColor.provide(value)

    fun verifiedContentColor(value: Color) = VerifiedContentColor.provide(value)

    fun badgeColor(value: Color) = BadgeColor.provide(value)

    fun mutedBadgeColor(value: Color) = MutedBadgeColor.provide(value)

    fun reactionBadgeColor(value: Color) = ReactionBadgeColor.provide(value)

    fun onlineColor(value: Color) = OnlineColor.provide(value)

    fun storyUnseenColors(
        top: Color,
        bottom: Color,
    ) {
        StoryUnseenTop.provide(top)
        StoryUnseenBottom.provide(bottom)
    }

    fun storyCloseFriendsColors(
        top: Color,
        bottom: Color,
    ) {
        StoryCloseFriendsTop.provide(top)
        StoryCloseFriendsBottom.provide(bottom)
    }

    fun storyLiveColors(
        top: Color,
        bottom: Color,
    ) {
        StoryLiveTop.provide(top)
        StoryLiveBottom.provide(bottom)
    }

    fun storySeenColor(value: Color) = StorySeenColor.provide(value)

    fun voiceChatBarColor(value: Color) = VoiceChatBarColor.provide(value)

    fun autoDeleteContentColor(value: Color) = AutoDeleteContentColor.provide(value)

    fun subscriptionColor(value: Color) = SubscriptionColor.provide(value)

    fun secretColor(value: Color) = SecretColor.provide(value)

    fun premiumColor(value: Color) = PremiumColor.provide(value)

    fun tagColors(value: List<Color>) = TagColors.provide(value)

    fun tagOverflowColor(value: Color) = TagOverflowColor.provide(value)

    fun generalTopicColor(value: Color) = GeneralTopicColor.provide(value)

    fun topicHighlightColor(value: Color) = TopicHighlightColor.provide(value)

    fun topicArrowColor(value: Color) = TopicArrowColor.provide(value)

    fun title(style: Style) = provideNestedStyle(TitleSlot, style.toCommonStyle())

    fun date(style: Style) = provideNestedStyle(DateSlot, style.toCommonStyle())

    fun text(style: Style) = provideNestedStyle(TextLineSlot, style.toCommonStyle())

    fun countBadge(style: Style) = provideNestedStyle(CountBadgeKey, style.toCommonStyle())

    fun openApp(style: Style) = provideNestedStyle(OpenAppKey, style.toCommonStyle())

    fun label(style: Style) = provideNestedStyle(LabelKey, style.toCommonStyle())

    fun warning(style: Style) = provideNestedStyle(WarningKey, style.toCommonStyle())

    fun liveBadge(style: Style) = provideNestedStyle(LiveBadgeKey, style.toCommonStyle())
}

private class ChatListItemStyleScopeImpl(
    style: StyleScope,
    nested: NestedStyleProviderStyleScope,
) : StyleScope by style,
    NestedStyleProviderStyleScope by nested,
    ChatListItemStyleScope

internal val MutedCountBadge = StyleStateKey(false)
internal val CountBadgeKey = NestedStyleKey("ChatListItem.CountBadge")
internal val OpenAppKey = NestedStyleKey("ChatListItem.OpenApp")
internal val LabelKey = NestedStyleKey("ChatListItem.Label")
internal val WarningKey = NestedStyleKey("ChatListItem.Warning")
internal val LiveBadgeKey = NestedStyleKey("ChatListItem.LiveBadge")
private val Pinned = StyleStateKey(false)
private val TitleSlot = NestedStyleKey("ChatListItem.Title")
private val DateSlot = NestedStyleKey("ChatListItem.Date")
private val TextLineSlot = NestedStyleKey("ChatListItem.Text")
private val AvatarStart = stylePropertyOf("ChatListItem.AvatarStart", ::lerp) { 0.dp }
private val ContentEnd = stylePropertyOf("ChatListItem.ContentEnd", ::lerp) { 0.dp }
private val DateEnd = stylePropertyOf("ChatListItem.DateEnd", ::lerp) { 0.dp }
private val TitleBaseline = stylePropertyOf("ChatListItem.TitleBaseline", ::lerp) { 0.sp }
private val TextBaseline = stylePropertyOf("ChatListItem.TextBaseline", ::lerp) { 0.sp }
private val BottomPadding = stylePropertyOf("ChatListItem.BottomPadding", ::lerp) { 0.sp }
private val TitleDateGap = stylePropertyOf("ChatListItem.TitleDateGap", ::lerp) { 0.dp }
private val BadgeBottom = stylePropertyOf("ChatListItem.BadgeBottom", ::lerp) { 0.dp }
private val SeparatorEnd = stylePropertyOf("ChatListItem.SeparatorEnd", ::lerp) { 0.dp }
private val ContainerColor = colorKey("ContainerColor")
private val SeparatorColor = colorKey("SeparatorColor")
private val IconColor = colorKey("IconColor")
private val CheckColor = colorKey("CheckColor")
private val PendingColor = colorKey("PendingColor")
private val FailedColor = colorKey("FailedColor")
private val FailedContentColor = colorKey("FailedContentColor")
private val VerifiedColor = colorKey("VerifiedColor")
private val VerifiedContentColor = colorKey("VerifiedContentColor")
private val BadgeColor = colorKey("BadgeColor")
private val MutedBadgeColor = colorKey("MutedBadgeColor")
private val ReactionBadgeColor = colorKey("ReactionBadgeColor")
private val OnlineColor = colorKey("OnlineColor")
private val StoryUnseenTop = colorKey("StoryUnseenTop")
private val StoryUnseenBottom = colorKey("StoryUnseenBottom")
private val StoryCloseFriendsTop = colorKey("StoryCloseFriendsTop")
private val StoryCloseFriendsBottom = colorKey("StoryCloseFriendsBottom")
private val StoryLiveTop = colorKey("StoryLiveTop")
private val StoryLiveBottom = colorKey("StoryLiveBottom")
private val StorySeenColor = colorKey("StorySeenColor")
private val VoiceChatBarColor = colorKey("VoiceChatBarColor")
private val AutoDeleteContentColor = colorKey("AutoDeleteContentColor")
private val SubscriptionColor = colorKey("SubscriptionColor")
private val SecretColor = colorKey("SecretColor")
private val PremiumColor = colorKey("PremiumColor")
private val TagColors = stylePropertyOf<List<Color>>("ChatListItem.TagColors") { [] }
private val TagOverflowColor = colorKey("TagOverflowColor")
private val GeneralTopicColor = colorKey("GeneralTopicColor")
private val TopicHighlightColor = colorKey("TopicHighlightColor")
private val TopicArrowColor = colorKey("TopicArrowColor")

private fun colorKey(name: String) = stylePropertyOf("ChatListItem.$name", ::lerp) { Color.Unspecified }

private val TouchSizes = ChatListItemSizes(
    avatarSize = 60.dp,
    textLineHeight = 20.sp,
    emojiStatusSize = 20.dp,
    verifiedSize = 16.dp,
    mutedIconSize = 24.dp,
    statusIconSize = 24.dp,
    badgeGap = 4.dp,
    thumbnailSize = 18.dp,
)
private val LaptopSizes = ChatListItemSizes(
    avatarSize = 50.dp,
    textLineHeight = 16.sp,
    emojiStatusSize = 16.dp,
    verifiedSize = 14.dp,
    mutedIconSize = 20.dp,
    statusIconSize = 20.dp,
    badgeGap = 9.dp,
    thumbnailSize = 16.dp,
)
private val AvatarGap = 10.dp
private val BadgeTextGap = 5.dp
private const val LIGHTER = 0.2f
private const val PIN_MILLIS = 300
private val EaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
private const val DARKER = 0.15f
private const val SEEN_ALPHA = 0.4f
private const val LABEL_ALPHA = 0.4f
private const val LABEL_BACKGROUND = 0.125f
private const val HIGHLIGHT_MIX = 0.1f
private const val TOPIC_ARROW_ALPHA = 0.56f
