package com.ferdyhape.nearly.ui.history

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.controls.ControlsRepository
import com.ferdyhape.nearly.data.controls.GpxExporter
import com.ferdyhape.nearly.data.controls.TrailPoint
import com.ferdyhape.nearly.data.network.DEFAULT_RETENTION_DAYS
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface TrailState {
    data object Loading : TrailState

    data object Failed : TrailState

    data class Loaded(
        val points: List<TrailPoint>,
    ) : TrailState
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
    ) : ViewModel() {
        private val _mine = MutableStateFlow(false)
        val mine: StateFlow<Boolean> = _mine.asStateFlow()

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

        init {
            load()
            viewModelScope.launch { repository.controls()?.let { _retention.value = it.retentionDays } }
        }

        fun pickWho(mine: Boolean) {
            _mine.value = mine
            load()
        }

        fun pickRange(range: Range) {
            _range.value = range
            load()
        }

        fun load() {
            _trail.value = TrailState.Loading
            viewModelScope.launch {
                val points = repository.history(_mine.value, _range.value.hours)
                _trail.value = points?.let { TrailState.Loaded(it) } ?: TrailState.Failed
            }
        }

        fun setRetention(days: Int) {
            if (_busy.value || days == _retention.value) return
            viewModelScope.launch {
                _busy.value = true
                val updated = repository.setRetention(days)
                updated?.let { _retention.value = it.retentionDays }
                _message.value = if (updated == null) R.string.history_failed else null
                _busy.value = false
            }
        }

        fun export(
            name: String,
            onReady: (Uri) -> Unit,
        ) {
            val points = (_trail.value as? TrailState.Loaded)?.points ?: return
            viewModelScope.launch { onReady(exporter.export(name, points)) }
        }

        fun deleteMine(onDone: () -> Unit) {
            if (_busy.value) return
            viewModelScope.launch {
                _busy.value = true
                val ok = repository.deleteMyData()
                _message.value = if (ok) R.string.history_deleted else R.string.history_failed
                _busy.value = false
                if (ok) {
                    load()
                    onDone()
                }
            }
        }
    }
