package com.xbot.kotogram.feature.chats.impl.screen.list

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.xbot.kotogram.core.designsystem.component.CircularProgressIndicator
import com.xbot.kotogram.core.designsystem.component.StoryPeer
import com.xbot.kotogram.core.designsystem.component.StoryPeerListState
import com.xbot.kotogram.core.designsystem.component.StoryPeerListTitleSlot
import com.xbot.kotogram.core.designsystem.component.Text
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.extensions.title
import com.xbot.kotogram.core.resources.peerlist_title_chats
import com.xbot.kotogram.core.resources.stringResource
import io.xbot.tdlib.api.ConnectionState

@Composable
context(style: ChatListScreenStyleScope)
internal fun ChatListTitle(
    connection: ConnectionState?,
    peers: List<StoryPeer>,
    stories: StoryPeerListState,
    modifier: Modifier = Modifier,
) {
    val status = connection?.title
    val leading = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TrailingCenter else LeadingCenter
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        AnimatedVisibility(
            visible = status != null,
            enter = fadeIn(titleSpec()) +
                scaleIn(titleSpec(), initialScale = INDICATOR_HIDDEN_SCALE) +
                expandHorizontally(titleSpec(), expandFrom = Alignment.End, clip = false),
            exit = fadeOut(titleSpec()) +
                scaleOut(titleSpec(), targetScale = INDICATOR_HIDDEN_SCALE) +
                shrinkHorizontally(titleSpec(), shrinkTowards = Alignment.End, clip = false),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.padding(end = style.connectionIndicatorGap),
                style = style.connectionIndicatorStyle,
            )
        }
        StoryPeerListTitleSlot(peers = peers, state = stories, visible = status == null)
        AnimatedContent(
            targetState = status,
            transitionSpec = {
                (fadeIn(titleSpec()) + scaleIn(titleSpec(), TITLE_HIDDEN_SCALE, leading))
                    .togetherWith(fadeOut(titleSpec()) + scaleOut(titleSpec(), TITLE_HIDDEN_SCALE, leading))
                    .using(SizeTransform(clip = false) { _, _ -> titleSpec() })
            },
            contentAlignment = Alignment.CenterStart,
        ) { shown ->
            Text(
                text = if (shown != null) stringResource(shown) else stringResource(Res.string.peerlist_title_chats),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// Adapted from Telegram for iOS's StoryPeerListComponent: a new title fades in from 0.3 of its size at its leading edge as the old one leaves the same way, the activity indicator grows from 0.1, in 0.25 s on listViewAnimationCurveSystem, whose fallback is this bezier.
private fun <T> titleSpec(): FiniteAnimationSpec<T> = tween(TITLE_DURATION_MILLIS, easing = SystemCurve)

private val SystemCurve = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
private val LeadingCenter = TransformOrigin(0f, 0.5f)
private val TrailingCenter = TransformOrigin(1f, 0.5f)
private const val TITLE_DURATION_MILLIS = 250
private const val TITLE_HIDDEN_SCALE = 0.3f
private const val INDICATOR_HIDDEN_SCALE = 0.1f
