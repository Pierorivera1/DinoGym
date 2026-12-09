package io.github.pierorivera1.dinogym.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.pierorivera1.dinogym.data.repository.ExerciseRepository
import io.github.pierorivera1.dinogym.data.repository.HistoryRepository
import io.github.pierorivera1.dinogym.ui.navigation.TabMemory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.ZoneId
import javax.inject.Inject

/**
 * The Stats tab shell: which segment is selected. The choice is kept in [TabMemory], so
 * coming back from a past session, a progress view or another tab keeps the segment.
 */
@HiltViewModel
class StatsViewModel @Inject constructor(private val memory: TabMemory) : ViewModel() {
    val tab: StateFlow<StatsTab> = memory.statsTab.asStateFlow()

    fun selectTab(tab: StatsTab) {
        memory.statsTab.value = tab
    }
}

/** The HISTORY segment: finished sessions by month, with their new-best counts. */
@HiltViewModel
class StatsHistoryViewModel @Inject constructor(historyRepository: HistoryRepository) : ViewModel() {
    val state: StateFlow<StatsHistoryUiState> = combine(
        historyRepository.observeFinishedSessions(),
        historyRepository.observeNewBestsBySession(),
    ) { sessions, newBests ->
        StatsHistoryMapper.map(sessions, newBests, ZoneId.systemDefault())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsHistoryUiState())
}

/** The PROGRESS segment: active exercises with their best set 1, then archived ones with history. */
@HiltViewModel
class ProgressListViewModel @Inject constructor(
    exerciseRepository: ExerciseRepository,
    historyRepository: HistoryRepository,
) : ViewModel() {
    val state: StateFlow<ProgressListUiState> = combine(
        exerciseRepository.observeExercises(archived = false),
        exerciseRepository.observeExercises(archived = true),
        historyRepository.observeBestSetOnes(),
    ) { active, archived, bests -> ProgressListMapper.map(active, bests, archived) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressListUiState())
}
