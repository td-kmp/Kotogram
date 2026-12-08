package com.xbot.kotogram.core.designsystem.component

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.Snapshot
import io.github.alexzhirkevich.compottie.LottieComposition
import io.github.alexzhirkevich.compottie.LottieCompositionCache
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Workaround: Compottie's cache returns animations parsed after the reading composition's snapshot, unreadable in it.
internal class SnapshotLottieCache(
    private val limit: Int,
) : LottieCompositionCache {
    private val cache = LottieCompositionCache(limit)
    private val visible = mutableStateMapOf<Any, LottieComposition>()
    private val order = ArrayDeque<Any>()
    private val mutex = Mutex()

    override fun get(key: Any?): LottieComposition? = key?.let { Snapshot.withoutReadObservation { visible[it] } }

    override suspend fun getOrPut(
        key: Any?,
        create: suspend () -> LottieComposition,
    ): LottieComposition {
        val composition = cache.getOrPut(key, create)
        if (key != null) {
            mutex.withLock {
                visible[key] = composition
                order.remove(key)
                order.addLast(key)
                while (order.size > limit) visible.remove(order.removeFirst())
            }
        }
        return composition
    }

    override suspend fun clear() {
        cache.clear()
        mutex.withLock {
            visible.clear()
            order.clear()
        }
    }
}
