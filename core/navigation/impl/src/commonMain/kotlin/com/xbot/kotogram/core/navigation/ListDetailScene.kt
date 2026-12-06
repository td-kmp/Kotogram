package com.xbot.kotogram.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.contains
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

// Adapted from android/nav3-recipes, scenes/listdetail/ListDetailScene.kt: a list keeps its column while it has no detail yet, with a placeholder beside it.
internal class ListDetailScene<T : Any>(
    override val key: Any,
    override val previousEntries: List<NavEntry<T>>,
    private val listEntry: NavEntry<T>,
    private val detailEntry: NavEntry<T>?,
    private val listWidth: Dp,
    private val placeholder: @Composable () -> Unit,
) : Scene<T> {
    override val entries: List<NavEntry<T>> = listOfNotNull(listEntry, detailEntry)

    override val content: @Composable () -> Unit = {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.width(listWidth).fillMaxHeight()) { listEntry.Content() }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                if (detailEntry != null) detailEntry.Content() else placeholder()
            }
        }
    }

    override fun equals(other: Any?): Boolean = other is ListDetailScene<*> &&
        key == other.key &&
        previousEntries == other.previousEntries &&
        listEntry == other.listEntry &&
        detailEntry == other.detailEntry &&
        listWidth == other.listWidth

    override fun hashCode(): Int = listOf(key, previousEntries, listEntry, detailEntry, listWidth).hashCode()
}

class ListDetailSceneStrategy<T : Any> internal constructor(
    private val listWidth: Dp,
    private val placeholder: @Composable () -> Unit,
) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val last = entries.lastOrNull()
        val detailEntry = last?.takeIf { ListDetailPanes.DetailKey in it.metadata }
        val listEntry = when {
            last == null -> null

            detailEntry == null -> last.takeIf { ListDetailPanes.ListKey in it.metadata }

            else -> {
                val tabStart = entries.indexOfLast { it.topLevelKey != null }.coerceAtLeast(0)
                entries.subList(tabStart, entries.size).findLast { ListDetailPanes.ListKey in it.metadata }
            }
        }
        return listEntry?.let {
            ListDetailScene(
                key = it.contentKey,
                previousEntries = entries.dropLast(1),
                listEntry = it,
                detailEntry = detailEntry,
                listWidth = listWidth,
                placeholder = placeholder,
            )
        }
    }
}

@Composable
fun <T : Any> rememberListDetailSceneStrategy(
    listWidth: Dp,
    placeholder: @Composable () -> Unit,
): ListDetailSceneStrategy<T> {
    val currentPlaceholder by rememberUpdatedState(placeholder)
    return remember(listWidth) { ListDetailSceneStrategy(listWidth) { currentPlaceholder() } }
}
