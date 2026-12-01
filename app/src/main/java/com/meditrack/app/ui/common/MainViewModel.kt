package com.meditrack.app.ui.common

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meditrack.app.MediTrackApp
import com.meditrack.app.data.AppRepository
import com.meditrack.app.data.DoseLogWithMedicine
import com.meditrack.app.data.Medicine
import com.meditrack.app.data.Schedule
import com.meditrack.app.data.ScheduleWithMedicine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repository: AppRepository = (app as MediTrackApp).repository

    val userName: String = repository.session.userName
    val userEmail: String = repository.session.userEmail

    private val today = MutableStateFlow(LocalDate.now())

    val todayLogs: StateFlow<List<DoseLogWithMedicine>> =
        today.flatMapLatest { repository.observeTodayLogs(date = it.toString()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val medicines: StateFlow<List<Medicine>> =
        repository.observeMedicines()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val schedules: StateFlow<List<ScheduleWithMedicine>> =
        repository.observeSchedules()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val lastThirtyDaysLogs: StateFlow<List<DoseLogWithMedicine>> =
        today.flatMapLatest { date ->
            repository.observeLogsBetween(
                from = date.minusDays(29).toString(),
                to = date.toString()
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val logCount: StateFlow<Int> =
        repository.observeLogCount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    init {
        refresh()
    }

    fun refresh() {
        val now = LocalDate.now()
        if (today.value != now) today.value = now
        viewModelScope.launch {
            repository.generateLogsForDate(now)
            repository.rescheduleAllAlarms()
        }
    }

    fun markTaken(logId: Long, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch { onResult(repository.markTaken(logId)) }
    }

    fun markSkipped(logId: Long, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch { onResult(repository.markSkipped(logId)) }
    }

    fun snooze(logId: Long) {
        viewModelScope.launch { repository.snooze(logId) }
    }

    fun deleteMedicine(medicine: Medicine, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteMedicine(medicine)
            onDone()
        }
    }

    fun setScheduleEnabled(item: ScheduleWithMedicine, enabled: Boolean) {
        viewModelScope.launch { repository.setScheduleEnabled(item.schedule, enabled) }
    }

    fun deleteSchedule(schedule: Schedule, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteSchedule(schedule)
            onDone()
        }
    }

    fun medicineCount(): Int = medicines.value.size
}
