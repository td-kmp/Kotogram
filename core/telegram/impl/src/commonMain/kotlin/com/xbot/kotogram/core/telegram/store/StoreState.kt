package com.xbot.kotogram.core.telegram.store

// Workaround: StateFlow compares with equals, and the DTOs' generated one is deep.
internal sealed class StoreState {
    final override fun equals(other: Any?): Boolean = this === other

    final override fun hashCode(): Int = super.hashCode()
}
