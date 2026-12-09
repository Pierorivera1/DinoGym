package io.github.pierorivera1.dinogym.ui.navigation

import io.github.pierorivera1.dinogym.ui.exercises.LibraryFilter
import io.github.pierorivera1.dinogym.ui.stats.StatsTab
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The segment last chosen inside a tab, kept while the app runs (decision 129). Opening a tab
 * clears the back stack and with it the tab's ViewModel, so the Stats segment and the library
 * filter live here instead and are read back by the next ViewModel. Not saved to disk: a cold
 * start opens on HISTORY and ACTIVE again.
 */
@Singleton
class TabMemory @Inject constructor() {
    /** HISTORY, PROGRESS or WEIGHT in the Stats tab. */
    val statsTab = MutableStateFlow(StatsTab.HISTORY)

    /** ACTIVE or ARCHIVED in the exercise library. */
    val libraryFilter = MutableStateFlow(LibraryFilter.ACTIVE)
}
