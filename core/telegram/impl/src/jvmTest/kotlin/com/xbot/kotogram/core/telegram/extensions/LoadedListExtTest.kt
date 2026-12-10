package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.LoadedList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class LoadedListExtTest {
    private val list = LoadedList(items = [1, 2], totalCount = 5)

    @Test
    fun aLoadedItemCountsDownWhenItLeaves() {
        val removed = list.removing { it == 1 }
        assertEquals([2], removed.items)
        assertEquals(4, removed.totalCount)
    }

    @Test
    fun anItemPastTheLoadedPagesLeavesTheCountUnknown() {
        val removed = list.removing { it == 9 }
        assertEquals([1, 2], removed.items)
        assertNull(removed.totalCount)
    }

    @Test
    fun aWholeListKeepsItsCountForAnItemItNeverHad() {
        val whole = LoadedList(items = [1, 2], totalCount = 2, isComplete = true)
        assertSame(whole, whole.removing { it == 9 })
    }

    @Test
    fun aKnownMemberCountsDownPastTheLoadedPages() {
        assertEquals(4, list.removingMember { it == 9 }.totalCount)
        assertEquals(4, list.removingMember { it == 2 }.totalCount)
    }

    @Test
    fun onlyLoadedItemsCountWhenMembershipIsUnknown() {
        assertSame(list, list.removingLoaded { it == 9 })
        assertEquals(3, list.removingLoaded { it <= 2 }.totalCount)
    }

    @Test
    fun aNewItemGoesOnTopAndALoadedOneStaysWhereItIs() {
        val inserted = list.inserting(3) { it == 3 }
        assertEquals([3, 1, 2], inserted.items)
        assertEquals(6, inserted.totalCount)
        assertSame(list, list.inserting(2) { it == 2 })
    }

    @Test
    fun aNewItemIsPlacedByOrder() {
        val placed = LoadedList(items = [9, 5, 1], totalCount = 3).placing(4, { it == 4 }, precedes = { 4 > it })
        assertEquals([9, 5, 4, 1], placed.items)
        assertEquals(4, placed.totalCount)
    }
}
