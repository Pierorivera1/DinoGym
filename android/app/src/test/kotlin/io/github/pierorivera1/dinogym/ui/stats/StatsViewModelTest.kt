package io.github.pierorivera1.dinogym.ui.stats

import io.github.pierorivera1.dinogym.ui.navigation.TabMemory
import org.junit.Assert.assertEquals
import org.junit.Test

/** Decision 129: the Stats segment outlives the Stats entry, which every tab switch clears. */
class StatsViewModelTest {

    @Test
    fun aNewStatsEntryOpensOnTheSegmentLastChosen() {
        val memory = TabMemory()
        assertEquals(StatsTab.HISTORY, StatsViewModel(memory).tab.value)

        StatsViewModel(memory).selectTab(StatsTab.WEIGHT)

        assertEquals(StatsTab.WEIGHT, StatsViewModel(memory).tab.value)
    }
}
