package com.lazydevs.agate.ui.health

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.agate.health.HealthProfile
import com.lazydevs.agate.health.HealthRange
import com.lazydevs.agate.health.HealthRepository
import com.lazydevs.agate.health.HealthSummary
import com.lazydevs.agate.health.RangeReport
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Clock
import kotlinx.datetime.todayIn
import kotlinx.datetime.TimeZone
import kotlinx.datetime.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HealthUiState(
    val profile: HealthProfile? = null,
    val summary: HealthSummary = HealthSummary(),
    val connected: Boolean = false,
    val syncing: Boolean = false,
    val range: HealthRange = HealthRange.Day,
    val offset: Int = 0,
    /** Null while the period is being read. */
    val report: RangeReport? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HealthViewModel(private val repository: HealthRepository) : ViewModel() {
    private val syncing = MutableStateFlow(false)
    /** Range and offset move together, so a range change is one update, not two. */
    private val period = MutableStateFlow(HealthRange.Day to 0)

    /** Recomputed when the period changes and whenever new data arrives from the watch. */
    private val report = combine(period, repository.summary) { p, _ -> p }
        .mapLatest { (r, o) -> repository.report(r, o) }

    val state: StateFlow<HealthUiState> = combine(
        combine(repository.profile, repository.summary, repository.connected, syncing) { profile, summary, connected, syncing ->
            HealthUiState(profile, summary, connected, syncing)
        },
        period, report,
    ) { base, (r, o), rep ->
        base.copy(range = r, offset = o, report = rep?.takeIf { it.range == r && it.offset == o })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HealthUiState())

    fun sync() {
        if (syncing.value) return
        viewModelScope.launch {
            syncing.value = true
            try { repository.sync() } finally { syncing.value = false }
        }
    }

    fun setRange(r: HealthRange) {
        if (period.value.first != r) period.value = r to 0
    }

    /** Shows one day of a week or month: [day] is an ISO date, [today] the current local date. */
    fun openDay(day: String, today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())) {
        val offset = today.toEpochDays() - LocalDate.parse(day).toEpochDays()
        if (offset >= 0) period.value = HealthRange.Day to offset.toInt()
    }

    fun previous() { period.value = period.value.let { (r, o) -> r to o + 1 } }
    fun next() { period.value = period.value.let { (r, o) -> r to (o - 1).coerceAtLeast(0) } }

    /** Applies [change] to the current profile and saves it; the watch picks it up over BlobDB. */
    fun edit(change: (HealthProfile) -> HealthProfile) {
        val current = state.value.profile ?: return
        viewModelScope.launch { repository.updateProfile(change(current)) }
    }
}
