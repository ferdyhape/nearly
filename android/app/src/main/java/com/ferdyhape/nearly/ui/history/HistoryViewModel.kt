package com.ferdyhape.nearly.ui.history

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.controls.ControlsRepository
import com.ferdyhape.nearly.data.controls.GpxExporter
import com.ferdyhape.nearly.data.controls.PlaceVisit
import com.ferdyhape.nearly.data.controls.TrailPoint
import com.ferdyhape.nearly.data.network.DEFAULT_RETENTION_DAYS
import com.ferdyhape.nearly.ui.components.Toaster
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

sealed interface TrailState {
    data object Loading : TrailState

    data object Failed : TrailState

    /** Both trails for the range; [partnerPaused] is true when the partner's trail could not be read (paused). */
    data class Loaded(
        val mine: List<TrailPoint>,
        val partner: List<TrailPoint>,
        val partnerPaused: Boolean = false,
    ) : TrailState {
        val isEmpty: Boolean get() = mine.isEmpty() && partner.isEmpty()
    }
}

private const val HOURS_PER_DAY = 24
private const val WEEK_DAYS = 7
private const val MONTH_DAYS = 30

enum class Range(
    val hours: Int,
    val label: Int,
) {
    Day(HOURS_PER_DAY, R.string.history_range_24h),
    Week(HOURS_PER_DAY * WEEK_DAYS, R.string.history_range_7d),
    Month(HOURS_PER_DAY * MONTH_DAYS, R.string.history_range_30d),
}

val RETENTION_CHOICES = listOf(7, 30, 90, 180)

/** The trail, retention setting, backup and delete for the history page (PRD 06). */
@HiltViewModel
class HistoryViewModel
    @Inject
    constructor(
        private val repository: ControlsRepository,
        private val exporter: GpxExporter,
        private val toaster: Toaster,
    ) : ViewModel() {
        private val _range = MutableStateFlow(Range.Day)
        val range: StateFlow<Range> = _range.asStateFlow()

        private val _trail = MutableStateFlow<TrailState>(TrailState.Loading)
        val trail: StateFlow<TrailState> = _trail.asStateFlow()

        private val _retention = MutableStateFlow(DEFAULT_RETENTION_DAYS)
        val retention: StateFlow<Int> = _retention.asStateFlow()

        private val _busy = MutableStateFlow(false)
        val busy: StateFlow<Boolean> = _busy.asStateFlow()

        private val _message = MutableStateFlow<Int?>(null)
        val message: StateFlow<Int?> = _message.asStateFlow()

        val backupDue: Boolean get() = exporter.backupDue()

        private val _visits = MutableStateFlow<List<PlaceVisit>?>(null)

        /** Today's stays at saved places; null while loading or when they could not be read. */
        val visits: StateFlow<List<PlaceVisit>?> = _visits.asStateFlow()

        init {
            load()
            viewModelScope.launch { repository.controls()?.let { _retention.value = it.retentionDays } }
        }

        fun pickRange(range: Range) {
            _range.value = range
            load()
        }

        fun load() {
            _trail.value = TrailState.Loading
            _visits.value = null
            viewModelScope.launch {
                val hours = _range.value.hours
                val (mine, partner) =
                    coroutineScope {
                        val mineTrail = async { repository.history(true, hours) }
                        val partnerTrail = async { repository.history(false, hours) }
                        mineTrail.await() to partnerTrail.await()
                    }
                _trail.value =
                    if (mine == null && partner == null) {
                        TrailState.Failed
                    } else {
                        TrailState.Loaded(mine.orEmpty(), partner.orEmpty(), partnerPaused = partner == null)
                    }
            }
            viewModelScope.launch { _visits.value = todayVisits() }
        }

        /** The Today timeline follows my partner, as in the mockup. */
        private suspend fun todayVisits(): List<PlaceVisit>? {
            val midnight = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
            val hours = Duration.between(midnight, Instant.now()).toHours().toInt() + 1
            return repository.timeline(false, hours)?.filter { !it.to.isBefore(midnight) }
        }

        fun setRetention(days: Int) {
            if (_busy.value || days == _retention.value) return
            viewModelScope.launch {
                _busy.value = true
                val updated = repository.setRetention(days)
                updated?.let { _retention.value = it.retentionDays }
                _message.value = if (updated == null) R.string.history_failed else null
                if (updated != null) toaster.show(R.string.toast_retention, updated.retentionDays)
                _busy.value = false
            }
        }

        fun export(
            name: String,
            onReady: (Uri) -> Unit,
        ) {
            val loaded = _trail.value as? TrailState.Loaded ?: return
            val points = loaded.partner.ifEmpty { loaded.mine }
            viewModelScope.launch {
                onReady(exporter.export(name, points))
                toaster.show(R.string.toast_backup_saved)
            }
        }

        fun deleteMine(onDone: () -> Unit) {
            if (_busy.value) return
            viewModelScope.launch {
                _busy.value = true
                val ok = repository.deleteMyData()
                _message.value = if (ok) null else R.string.history_failed
                if (ok) toaster.show(R.string.toast_history_deleted)
                _busy.value = false
                if (ok) {
                    load()
                    onDone()
                }
            }
        }
    }
