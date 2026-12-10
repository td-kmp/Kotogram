package com.xbot.kotogram.core.telegram.extensions

import kotlinx.collections.immutable.PersistentMap

internal inline fun <K, V> PersistentMap<K, V>.editing(edit: (K, V) -> V): PersistentMap<K, V> {
    if (isEmpty()) return this
    var edited = this
    for ((key, value) in this) {
        val changed = edit(key, value)
        if (changed !== value) edited = edited.putting(key, changed)
    }
    return edited
}
