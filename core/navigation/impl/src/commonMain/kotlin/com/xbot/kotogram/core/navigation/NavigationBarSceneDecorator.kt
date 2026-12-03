package com.xbot.kotogram.core.navigation

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateMeasurement
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneDecoratorStrategy
import androidx.navigation3.scene.SceneDecoratorStrategyScope
import androidx.navigation3.ui.LocalNavAnimatedContentScope

// Adapted from android/nav3-recipes, navscenedecorator/ResponsiveNavigationSceneDecorator.kt: the bar belongs to the scenes of a tab's root, and stays in place while they change.
@Composable
fun <T : Any> rememberNavigationBarSceneDecoratorStrategy(
    sharedTransitionScope: SharedTransitionScope,
    hasBar: (Scene<T>) -> Boolean,
    targetHasBar: () -> Boolean,
    layout: @Composable (bar: @Composable () -> Unit, content: @Composable () -> Unit) -> Unit,
    bar: @Composable () -> Unit,
): SceneDecoratorStrategy<T> {
    val currentBar by rememberUpdatedState(bar)
    val currentLayout by rememberUpdatedState(layout)
    val currentHasBar by rememberUpdatedState(hasBar)
    val currentTargetHasBar by rememberUpdatedState(targetHasBar)
    val movableBar = remember { movableContentOf { currentBar() } }
    return remember(sharedTransitionScope) {
        NavigationBarSceneDecoratorStrategy(
            sharedTransitionScope = sharedTransitionScope,
            hasBar = { currentHasBar(it) },
            targetHasBar = { currentTargetHasBar() },
            layout = { barSlot, content -> currentLayout(barSlot, content) },
            bar = movableBar,
        )
    }
}

private class NavigationBarSceneDecoratorStrategy<T : Any>(
    private val sharedTransitionScope: SharedTransitionScope,
    private val hasBar: (Scene<T>) -> Boolean,
    private val targetHasBar: () -> Boolean,
    private val layout: @Composable (bar: @Composable () -> Unit, content: @Composable () -> Unit) -> Unit,
    private val bar: @Composable () -> Unit,
) : SceneDecoratorStrategy<T> {
    override fun SceneDecoratorStrategyScope<T>.decorateScene(scene: Scene<T>): Scene<T> = if (hasBar(scene)) {
        NavigationBarScene(scene, sharedTransitionScope, targetHasBar, layout, bar)
    } else {
        scene
    }
}

private class NavigationBarScene<T : Any>(
    private val scene: Scene<T>,
    private val sharedTransitionScope: SharedTransitionScope,
    private val targetHasBar: () -> Boolean,
    private val layout: @Composable (bar: @Composable () -> Unit, content: @Composable () -> Unit) -> Unit,
    private val bar: @Composable () -> Unit,
) : Scene<T> by scene {
    override val key: Any = scene::class to scene.key

    override val content: @Composable () -> Unit = {
        val animatedContentScope = LocalNavAnimatedContentScope.current
        val isTarget = animatedContentScope.transition.targetState == EnterExitState.Visible
        // Hack: unlike the recipe, a scene that leaves for one without the bar keeps it, so the bar goes with its screen.
        val callsBar = isTarget || !targetHasBar()
        val barSlot = @Composable {
            with(sharedTransitionScope) {
                Box(
                    Modifier
                        .cacheSize(!callsBar)
                        .sharedElement(rememberSharedContentState(BAR_KEY), animatedContentScope),
                ) {
                    if (callsBar) bar()
                }
            }
        }
        layout(barSlot, scene.content)
    }

    override fun equals(other: Any?): Boolean = other is NavigationBarScene<*> && scene == other.scene

    override fun hashCode(): Int = scene.hashCode()
}

private const val BAR_KEY = "NavigationBarSceneDecorator.Bar"

// Copied from android/nav3-recipes, navscenedecorator/Modifiers.kt.
private fun Modifier.cacheSize(useCachedSize: Boolean): Modifier = this.then(CacheSizeElement(useCachedSize))

private data class CacheSizeElement(
    val useCachedSize: Boolean,
) : ModifierNodeElement<CacheSizeNode>() {
    override fun create() = CacheSizeNode(useCachedSize)

    override fun update(node: CacheSizeNode) {
        node.useCachedSize = useCachedSize
    }
}

private class CacheSizeNode(
    useCachedSize: Boolean,
) : Modifier.Node(),
    LayoutModifierNode {
    var useCachedSize: Boolean = useCachedSize
        set(value) {
            if (field != value) {
                field = value
                invalidateMeasurement()
            }
        }
    private var isSizeCached = false
    private var cachedSize: IntSize = IntSize.Zero

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        val currentSize = IntSize(placeable.width, placeable.height)
        val size = if (useCachedSize && isSizeCached) cachedSize else currentSize
        cachedSize = size
        isSizeCached = true
        return layout(size.width, size.height) { placeable.placeRelative(0, 0) }
    }
}
