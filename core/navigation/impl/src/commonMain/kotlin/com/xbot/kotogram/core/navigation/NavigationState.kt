package com.xbot.kotogram.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.get
import androidx.navigation3.runtime.metadata
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.savedstate.serialization.SavedStateConfiguration
import com.xbot.kotogram.core.navigation.extensions.listDetailPanes
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.modules.SerializersModule

// Adapted from android/nav3-recipes, navscenedecorator/NavigationState.kt: a back stack a tab, the start tab first, each tab opened on its first visit.
@Stable
class NavigationState internal constructor(
    stacks: List<List<NavKey>>,
    current: Int,
) {
    internal val stacks: SnapshotStateList<SnapshotStateList<NavKey>> =
        stacks.map { it.toMutableStateList() }.toMutableStateList()

    internal var current by mutableIntStateOf(current)

    var returnsToStartTab by mutableStateOf(false)

    val currentStack: List<NavKey>
        get() = stacks[current]

    val currentTopLevel: TopLevelNavKey?
        get() = stacks[current].first() as? TopLevelNavKey

    internal val stacksInUse: List<List<NavKey>>
        get() = if (current == 0 || !returnsToStartTab) [stacks[current]] else [stacks[0], stacks[current]]
}

@Composable
fun rememberNavigationState(
    startRoute: NavKey,
    serializersModule: SerializersModule,
): NavigationState = rememberSerializable(
    configuration = SavedStateConfiguration { this.serializersModule = serializersModule },
    serializer = NavigationStateSerializer,
) {
    NavigationState(stacks = [[startRoute]], current = 0)
}

@Composable
fun NavigationState.rememberEntries(
    entryProvider: (NavKey) -> NavEntry<NavKey>,
    entryDecorators: @Composable () -> List<NavEntryDecorator<NavKey>>,
): List<NavEntry<NavKey>> {
    val decorated = stacks.associate { stack ->
        val tab = tabName(stack)
        tab to key(tab) {
            val provider = remember(tab, entryProvider) { tabEntryProvider(tab, entryProvider) }
            rememberDecoratedNavEntries(
                backStack = stack,
                entryDecorators = entryDecorators(),
                entryProvider = provider,
            )
        }
    }
    return stacksInUse.flatMap { decorated.getValue(tabName(it)) }
}

val NavEntry<*>.topLevelKey: TopLevelNavKey?
    get() = metadata[TopLevelKey]

private object TopLevelKey : NavMetadataKey<TopLevelNavKey>

// Hack: two tabs may show the same screen, so a content key carries its tab's name.
private fun tabEntryProvider(
    tab: String,
    entryProvider: (NavKey) -> NavEntry<NavKey>,
): (NavKey) -> NavEntry<NavKey> = { key ->
    val entry = entryProvider(key)
    val root = if (key is TopLevelNavKey) metadata { put(TopLevelKey, key) } else emptyMap()
    val metadata = entry.metadata + entry.listDetailPanes(tab) + root
    NavEntry(key = key, contentKey = "$tab/${entry.contentKey}", metadata = metadata) { entry.Content() }
}

private fun tabName(stack: List<NavKey>): String = stack.first()::class.simpleName.orEmpty()

@Serializable
private class SavedNavigationState(
    val stacks: List<List<NavKey>>,
    val current: Int,
)

private object NavigationStateSerializer : KSerializer<NavigationState> {
    private val surrogate = SavedNavigationState.serializer()

    @OptIn(ExperimentalSerializationApi::class)
    override val descriptor: SerialDescriptor =
        SerialDescriptor("com.xbot.kotogram.core.navigation.NavigationState", surrogate.descriptor)

    override fun serialize(
        encoder: Encoder,
        value: NavigationState,
    ) {
        encoder.encodeSerializableValue(
            surrogate,
            SavedNavigationState(
                value.stacks.map {
                    it.toList()
                },
                value.current,
            ),
        )
    }

    override fun deserialize(decoder: Decoder): NavigationState {
        val saved = decoder.decodeSerializableValue(surrogate)
        return NavigationState(saved.stacks, saved.current)
    }
}
