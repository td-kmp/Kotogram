package com.xbot.kotogram.core.designsystem.component

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.style.AdaptiveStyleScope
import com.xbot.kotogram.core.designsystem.style.ComponentStyle
import com.xbot.kotogram.core.designsystem.style.DefaultStyleResolver
import com.xbot.kotogram.core.designsystem.style.MediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.StyleResolver
import com.xbot.kotogram.core.designsystem.style.mediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.rememberStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Immutable
class StoryPeer(
    val key: Any,
    val title: String,
    val stories: StoryRing?,
    val canAdd: Boolean = false,
)

// Adapted from Telegram for iOS's ChatListNavigationBar: the stories open as the list is pulled down at its start, stay open past 65 points and close again above 61.
@Stable
class StoryPeerListState internal constructor(
    private val scope: CoroutineScope,
) {
    var offset by mutableFloatStateOf(0f)
        private set

    var isUnlocked by mutableStateOf(false)
        private set

    val fraction: Float
        get() = if (bandHeight > 0f) (offset / bandHeight).coerceIn(0f, 1f) else 0f

    internal var bandHeight = 0f
    internal var unlockOffset = 0f
    internal var lockOffset = 0f
    internal var isEnabled = false
    internal var settlesWhenIdle = false
    internal var onUnlockChange: (Boolean) -> Unit = {}
    internal var titleSlot: LayoutCoordinates? = null
    internal var titleSlotVersion by mutableIntStateOf(0)
    internal var collapsedVisibility by mutableFloatStateOf(1f)
    private var placements = 0
    private var settle: Job? = null

    // Workaround: the count lives outside the snapshot, so placing the title doesn't read what it writes and loop.
    internal fun placeTitleSlot(coordinates: LayoutCoordinates) {
        titleSlot = coordinates
        titleSlotVersion = ++placements
    }

    internal val connection = object : NestedScrollConnection {
        override fun onPreScroll(
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (available.y >= 0f || offset <= 0f) return Offset.Zero
            return Offset(0f, move(available.y))
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (!isEnabled || available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
            return Offset(0f, move(available.y))
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (available.y >= 0f) settleNow()
            return Velocity.Zero
        }

        override suspend fun onPostFling(
            consumed: Velocity,
            available: Velocity,
        ): Velocity {
            settleNow()
            return Velocity.Zero
        }
    }

    private fun move(delta: Float): Float {
        settle?.cancel()
        val moved = (offset + delta).coerceIn(0f, bandHeight)
        val used = moved - offset
        offset = moved
        when {
            !isUnlocked && moved >= unlockOffset -> unlock(true)
            isUnlocked && moved <= lockOffset -> unlock(false)
        }
        // Workaround: a mouse wheel ends no gesture, so the stories settle once it rests.
        if (settlesWhenIdle) settle = scope.launch { delay(WHEEL_REST_MILLIS).also { settleNow() } }
        return used
    }

    private fun unlock(unlocked: Boolean) {
        isUnlocked = unlocked
        onUnlockChange(unlocked)
    }

    private suspend fun settleNow() {
        val target = if (isUnlocked) bandHeight else 0f
        if (offset == target) return
        animate(offset, target, animationSpec = tween(SETTLE_MILLIS, easing = SystemCurve)) { value, _ ->
            offset = value
        }
    }
}

@Composable
fun rememberStoryPeerListState(): StoryPeerListState {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    return remember(scope) { StoryPeerListState(scope) }.also { state ->
        state.onUnlockChange = { unlocked ->
            haptics.performHapticFeedback(
                if (unlocked) HapticFeedbackType.GestureThresholdActivate else HapticFeedbackType.SegmentFrequentTick,
            )
        }
    }
}

fun Modifier.storyPeerListScrollSource(state: StoryPeerListState): Modifier = nestedScroll(state.connection)

@Composable
fun StoryPeerListTitleSlot(
    peers: List<StoryPeer>,
    state: StoryPeerListState,
    visible: Boolean,
    modifier: Modifier = Modifier,
    style: StoryPeerListStyle = StoryPeerListStyle,
) {
    val listStyle = rememberStyle(::StoryPeerListStyleScope, StoryPeerListStyle.Adaptive then style)
    val visibility by animateFloatAsState(if (visible) 1f else 0f, tween(SETTLE_MILLIS, easing = SystemCurve))
    val count = collapsedRange(peers).count()
    SideEffect { state.collapsedVisibility = visibility }
    val width = if (count == 0) {
        0.dp
    } else {
        (listStyle.collapsedSize + listStyle.collapsedDistance * (count - 1) + listStyle.collapsedTitleGap) *
            (1f - state.fraction) * visibility
    }
    Spacer(
        modifier
            .size(width, listStyle.collapsedSize)
            .onPlaced(state::placeTitleSlot),
    )
}

// Adapted from Telegram for iOS's StoryPeerListComponent: one row of stories whose first three fold into the title, each moving between its place there and in the row as the list is pulled.
@Composable
fun StoryPeerList(
    peers: List<StoryPeer>,
    state: StoryPeerListState,
    onClick: (StoryPeer) -> Unit,
    modifier: Modifier = Modifier,
    style: StoryPeerListStyle = StoryPeerListStyle,
    avatar: @Composable (StoryPeer) -> Unit,
) {
    val listStyle = rememberStyle(::StoryPeerListStyleScope, StoryPeerListStyle.Adaptive then style)
    val density = LocalDensity.current
    val laptop = mediaQueryInfo().isLaptop
    SideEffect {
        with(density) {
            state.bandHeight = listStyle.bandHeight.toPx()
            state.unlockOffset = state.bandHeight * UNLOCK_FRACTION
            state.lockOffset = state.bandHeight * LOCK_FRACTION
        }
        state.isEnabled = peers.isNotEmpty()
        state.settlesWhenIdle = laptop
    }
    var scrolled by remember { mutableFloatStateOf(0f) }
    val maxScroll = remember { FloatArray(1) }
    val scrollable = rememberScrollableState { delta ->
        val moved = (scrolled - delta).coerceIn(0f, maxScroll[0])
        val used = scrolled - moved
        scrolled = moved
        used
    }
    val own = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val collapsed = collapsedRange(peers)
    Layout(
        content = {
            peers.forEachIndexed { index, peer ->
                key(peer.key) { StoryPeerItem(peer, index in collapsed, listStyle, state, onClick, avatar) }
            }
        },
        modifier = modifier
            .onPlaced { own[0] = it }
            .scrollable(scrollable, Orientation.Horizontal, enabled = state.isUnlocked),
    ) { measurables, constraints ->
        val item = listStyle.itemSize.roundToPx()
        val spacing = listStyle.itemSpacing.roundToPx()
        val padding = listStyle.horizontalPadding.roundToPx()
        val placeables = measurables.map { it.measure(Constraints.fixed(item, listStyle.itemHeight.roundToPx())) }
        val width = constraints.maxWidth
        maxScroll[0] = (padding * 2 + placeables.size * item + (placeables.size - 1).coerceAtLeast(0) * spacing - width)
            .toFloat().coerceAtLeast(0f)
        val height = state.offset.roundToInt().coerceAtMost(constraints.maxHeight)
        layout(width, height) {
            state.titleSlotVersion
            val fraction = state.fraction
            val self = own[0]?.takeIf { it.isAttached }
            val anchor = state.titleSlot?.takeIf {
                self != null && it.isAttached
            }?.let { self?.localPositionOf(it, Offset.Zero) }
            val collapsedSide = listStyle.collapsedSize.toPx()
            val distance = listStyle.collapsedDistance.toPx()
            val top = height - listStyle.bandHeight.toPx() + listStyle.topPadding.toPx()
            placeables.forEachIndexed { index, placeable ->
                val expandedX = padding + index * (item + spacing) - scrolled
                val slot = (index - collapsed.first).coerceIn(0, (collapsed.count() - 1).coerceAtLeast(0))
                val collapsedX = (anchor?.x ?: expandedX) + slot * distance + collapsedSide / 2 - item / 2f
                val collapsedY = (anchor?.y ?: top) + collapsedSide / 2 - listStyle.avatarCenter.toPx()
                val x = lerp(collapsedX, expandedX, fraction)
                val y = lerp(collapsedY, top, fraction)
                placeable.place(x.roundToInt(), y.roundToInt(), zIndex = (placeables.size - index).toFloat())
            }
        }
    }
}

@Composable
private fun StoryPeerItem(
    peer: StoryPeer,
    inTitle: Boolean,
    style: StoryPeerListStyleScope,
    state: StoryPeerListState,
    onClick: (StoryPeer) -> Unit,
    avatar: @Composable (StoryPeer) -> Unit,
) {
    Box(
        Modifier
            .graphicsLayer {
                val fraction = state.fraction
                val collapsedScale = style.collapsedSize / style.itemSize
                val scale = lerp(collapsedScale, 1f, fraction)
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, style.avatarCenter / style.itemHeight)
                alpha = if (inTitle) lerp(state.collapsedVisibility, 1f, fraction) else fraction
            }
            .clickable(interactionSource = null, indication = null) { onClick(peer) },
    ) {
        val stories = peer.stories
        if (stories != null) StoryRingCanvas(stories, style, state)
        Box(
            Modifier
                .offset(y = style.avatarCenter - style.avatarSize / 2)
                .align(Alignment.TopCenter)
                .size(style.avatarSize)
                .clip(CircleShape),
        ) { avatar(peer) }
        if (peer.canAdd) AddBadge(style, state)
        Text(
            text = peer.title,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .graphicsLayer { alpha = state.fraction }
                .requiredSize(width = style.itemSize + style.itemSpacing, height = style.labelHeight),
            style = if (stories is StoryRing.Stories && stories.unseen == 0 &&
                !peer.canAdd
            ) style.seenLabelStyle else style.labelStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun StoryRingCanvas(
    stories: StoryRing,
    style: StoryPeerListStyleScope,
    state: StoryPeerListState,
) {
    Canvas(
        Modifier
            .offset(y = style.avatarCenter - style.itemSize / 2)
            .size(style.itemSize),
    ) {
        val fraction = state.fraction
        val scale = lerp(style.collapsedSize / style.itemSize, 1f, fraction)
        val lit = stories is StoryRing.Live || (stories is StoryRing.Stories && stories.unseen > 0)
        val line = (if (lit) RingLine else RingSeenLine).toPx() * lerp(COLLAPSED_RING_WEIGHT, 1f, fraction) / scale
        val brush = when {
            stories is StoryRing.Live -> Brush.verticalGradient([style.liveColor, style.liveColor])
            !lit -> Brush.verticalGradient([style.seenColor, style.seenColor])
            stories is StoryRing.Stories && stories.closeFriends -> Brush.verticalGradient(style.closeFriendsColors)
            else -> Brush.verticalGradient(style.unseenColors)
        }
        drawCircle(brush, radius = style.avatarSize.toPx() / 2 + RingGap.toPx() + line / 2, style = Stroke(line))
    }
}

@Composable
private fun AddBadge(
    style: StoryPeerListStyleScope,
    state: StoryPeerListState,
) {
    Canvas(
        Modifier
            .offset(
                x = style.itemSize / 2 + style.avatarSize / 2 - AddBadgeSize * 0.75f,
                y = style.avatarCenter + style.avatarSize / 2 - AddBadgeSize * 0.75f,
            )
            .size(AddBadgeSize)
            .graphicsLayer { alpha = state.fraction },
    ) {
        drawCircle(style.addBorderColor)
        drawCircle(style.addColor, radius = size.minDimension / 2 - AddBadgeBorder.toPx())
        val arm = AddBadgeArm.toPx()
        val stroke = AddBadgeLine.toPx()
        drawLine(Color.White, center - Offset(arm, 0f), center + Offset(arm, 0f), stroke, StrokeCap.Round)
        drawLine(Color.White, center - Offset(0f, arm), center + Offset(0f, arm), stroke, StrokeCap.Round)
    }
}

private fun collapsedRange(peers: List<StoryPeer>): IntRange {
    val start = if (peers.firstOrNull()?.stories == null) 1 else 0
    return start until minOf(peers.size, start + MAX_COLLAPSED)
}

private val SystemCurve = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
private val RingLine = 2.33.dp
private val RingSeenLine = 1.33.dp
private val AddBadgeSize = 20.dp
private val AddBadgeBorder = 2.dp
private val AddBadgeArm = 4.dp
private val AddBadgeLine = 1.66.dp
private val RingGap = 3.dp
private const val COLLAPSED_RING_WEIGHT = 0.75f
private const val MAX_COLLAPSED = 3
private const val UNLOCK_FRACTION = 65f / 96f
private const val LOCK_FRACTION = 61f / 96f
private const val SETTLE_MILLIS = 250
private const val WHEEL_REST_MILLIS = 150L

@Suppress("MagicNumber")
fun interface StoryPeerListStyle : ComponentStyle<StoryPeerListStyleScope> {
    companion object : StoryPeerListStyle {
        override fun StoryPeerListStyleScope.applyStyle() {}

        // Adapted from Telegram for iOS's StoryPeerListComponent: items of 60 by 77, 14 apart, avatars of 52, a band of 96, and 24 wide in the title, 14 apart.
        val Default = StoryPeerListStyle {
            val colors = theme.colors
            bandHeight(96.dp)
            topPadding(6.dp)
            horizontalPadding(16.dp)
            itemSize(60.dp)
            itemHeight(77.dp)
            itemSpacing(14.dp)
            avatarSize(52.dp)
            collapsedSize(24.dp)
            collapsedDistance(14.dp)
            collapsedTitleGap(6.dp)
            labelHeight(16.dp)
            labelStyle(theme.typography.labelSmall.merge(color = colors.onSurface))
            seenLabelStyle(theme.typography.labelSmall.merge(color = colors.onSurface.copy(alpha = SEEN_LABEL_ALPHA)))
            unseenColors([colors.tertiary, colors.primary])
            closeFriendsColors([lerp(colors.tertiary, Color.White, 0.2f), lerp(colors.tertiary, Color.Black, 0.2f)])
            seenColor(colors.outline.copy(alpha = 0.4f).compositeOver(colors.surface))
            liveColor(colors.error)
            addColor(colors.primary)
            addBorderColor(colors.surface)
        }

        val Adaptive = Default then StoryPeerListStyle {
            laptop {
                bandHeight(76.dp)
                topPadding(5.dp)
                horizontalPadding(10.dp)
                itemSize(48.dp)
                itemHeight(62.dp)
                itemSpacing(11.dp)
                avatarSize(42.dp)
                collapsedSize(20.dp)
                collapsedDistance(11.dp)
                collapsedTitleGap(5.dp)
                labelHeight(14.dp)
            }
        }
    }
}

infix fun StoryPeerListStyle.then(other: StoryPeerListStyle): StoryPeerListStyle = when {
    other === StoryPeerListStyle -> this

    this === StoryPeerListStyle -> other

    else -> StoryPeerListStyle {
        with(this@then) { applyStyle() }
        with(other) { applyStyle() }
    }
}

@Suppress("TooManyFunctions")
class StoryPeerListStyleScope(
    val theme: KotogramTheme.Values,
    override val mediaQueryInfo: MediaQueryInfo,
) : AdaptiveStyleScope<StoryPeerListStyleScope>,
    StyleResolver by DefaultStyleResolver() {

    var bandHeight: Dp = Dp.Unspecified
        private set

    var topPadding: Dp = Dp.Unspecified
        private set

    var horizontalPadding: Dp = Dp.Unspecified
        private set

    var itemSize: Dp = Dp.Unspecified
        private set

    var itemHeight: Dp = Dp.Unspecified
        private set

    var itemSpacing: Dp = Dp.Unspecified
        private set

    var avatarSize: Dp = Dp.Unspecified
        private set

    var collapsedSize: Dp = Dp.Unspecified
        private set

    var collapsedDistance: Dp = Dp.Unspecified
        private set

    var collapsedTitleGap: Dp = Dp.Unspecified
        private set

    var labelHeight: Dp = Dp.Unspecified
        private set

    var labelStyle: TextStyle = TextStyle.Default
        private set

    var seenLabelStyle: TextStyle = TextStyle.Default
        private set

    var unseenColors: List<Color> = []
        private set

    var closeFriendsColors: List<Color> = []
        private set

    var seenColor: Color = Color.Unspecified
        private set

    var liveColor: Color = Color.Unspecified
        private set

    var addColor: Color = Color.Unspecified
        private set

    var addBorderColor: Color = Color.Unspecified
        private set

    internal val avatarCenter: Dp
        get() = itemSize / 2

    fun bandHeight(height: Dp) {
        bandHeight = height
    }

    fun topPadding(padding: Dp) {
        topPadding = padding
    }

    fun horizontalPadding(padding: Dp) {
        horizontalPadding = padding
    }

    fun itemSize(size: Dp) {
        itemSize = size
    }

    fun itemHeight(height: Dp) {
        itemHeight = height
    }

    fun itemSpacing(spacing: Dp) {
        itemSpacing = spacing
    }

    fun avatarSize(size: Dp) {
        avatarSize = size
    }

    fun collapsedSize(size: Dp) {
        collapsedSize = size
    }

    fun collapsedDistance(distance: Dp) {
        collapsedDistance = distance
    }

    fun collapsedTitleGap(gap: Dp) {
        collapsedTitleGap = gap
    }

    fun labelHeight(height: Dp) {
        labelHeight = height
    }

    fun labelStyle(style: TextStyle) {
        labelStyle = style
    }

    fun seenLabelStyle(style: TextStyle) {
        seenLabelStyle = style
    }

    fun unseenColors(colors: List<Color>) {
        unseenColors = colors
    }

    fun closeFriendsColors(colors: List<Color>) {
        closeFriendsColors = colors
    }

    fun seenColor(color: Color) {
        seenColor = color
    }

    fun liveColor(color: Color) {
        liveColor = color
    }

    fun addColor(color: Color) {
        addColor = color
    }

    fun addBorderColor(color: Color) {
        addBorderColor = color
    }
}

private const val SEEN_LABEL_ALPHA = 0.5f
