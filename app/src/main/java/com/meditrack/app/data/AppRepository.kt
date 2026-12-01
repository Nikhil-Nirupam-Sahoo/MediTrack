package com.meditrack.app.data

import android.content.Context
import com.meditrack.app.notifications.AlarmScheduler
import com.meditrack.app.notifications.NotificationHelper
import com.meditrack.app.util.PasswordUtils
import com.meditrack.app.util.TimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate

class AppRepository(
    private val db: AppDatabase,
    val session: SessionManager,
    private val notifications: NotificationHelper,
    private val alarms: AlarmScheduler
) {
    private val userDao = db.userDao()
    private val medicineDao = db.medicineDao()
    private val scheduleDao = db.scheduleDao()
    private val doseLogDao = db.doseLogDao()

    // ---------- Auth ----------

    suspend fun register(name: String, email: String, password: String): Result<User> =
        withContext(Dispatchers.IO) {
            val normalizedEmail = email.trim().lowercase()
            if (userDao.findByEmail(normalizedEmail) != null) {
                return@withContext Result.failure(AuthException.EmailTaken())
            }
            val hashed = PasswordUtils.hash(password)
            val user = User(
                name = name.trim(),
                email = normalizedEmail,
                passwordHash = hashed.hash,
                salt = hashed.salt
            )
            val id = userDao.insert(user)
            Result.success(user.copy(id = id))
        }

    suspend fun login(email: String, password: String): Result<User> =
        withContext(Dispatchers.IO) {
            val user = userDao.findByEmail(email.trim()) 
                ?: return@withContext Result.failure(AuthException.InvalidCredentials())
            val valid = PasswordUtils.verify(password, user.passwordHash, user.salt)
            if (!valid) Result.failure(AuthException.InvalidCredentials()) else Result.success(user)
        }

    suspend fun getUser(): User? = withContext(Dispatchers.IO) {
        userDao.findById(session.userId)
    }

    fun logout() {
        session.logout()
    }

    // ---------- Medicines ----------

    fun observeMedicines(userId: Long = session.userId): Flow<List<Medicine>> =
        medicineDao.observeForUser(userId)

    fun observeMedicineCount(userId: Long = session.userId): Flow<Int> =
        medicineDao.observeCount(userId)

    suspend fun getMedicine(id: Long): Medicine? = medicineDao.findById(id)

    suspend fun getMedicines(): List<Medicine> = medicineDao.getAllForUser(session.userId)

    suspend fun addMedicine(
        name: String,
        dosage: String,
        totalStock: Int,
        remainingStock: Int,
        lowStockThreshold: Int,
        notes: String
    ): Long = withContext(Dispatchers.IO) {
        medicineDao.insert(
            Medicine(
                userId = session.userId,
                name = name.trim(),
                dosage = dosage.trim(),
                totalStock = totalStock,
                remainingStock = remainingStock,
                lowStockThreshold = lowStockThreshold,
                notes = notes.trim()
            )
        )
    }

    suspend fun updateMedicine(medicine: Medicine) = withContext(Dispatchers.IO) {
        medicineDao.update(medicine)
        if (medicine.remainingStock > medicine.lowStockThreshold) {
            notifications.cancelStock(medicine.id)
        } else {
            val today = LocalDate.now().toString()
            if (session.lastStockAlertDate(medicine.id) != today) {
                notifications.showStockAlert(medicine)
                session.setLastStockAlertDate(medicine.id, today)
            }
        }
    }

    suspend fun deleteMedicine(medicine: Medicine) = withContext(Dispatchers.IO) {
        scheduleDao.getAllForMedicine(medicine.id).forEach { alarms.cancel(it.id) }
        notifications.cancelStock(medicine.id)
        medicineDao.delete(medicine)
    }

    // ---------- Schedules ----------

    fun observeSchedules(userId: Long = session.userId): Flow<List<ScheduleWithMedicine>> =
        scheduleDao.observeForUser(userId)

    fun observeScheduleCount(userId: Long = session.userId): Flow<Int> =
        scheduleDao.observeCount(userId)

    suspend fun getSchedulesForMedicine(medicineId: Long): List<ScheduleWithMedicine> =
        scheduleDao.getForMedicine(medicineId)

    suspend fun findScheduleWithMedicine(id: Long): ScheduleWithMedicine? =
        scheduleDao.findWithMedicine(id)

    suspend fun addSchedule(
        medicineId: Long,
        timeMinutes: Int,
        daysMask: Int,
        doseQty: Int
    ): Long = withContext(Dispatchers.IO) {
        val id = scheduleDao.insert(
            Schedule(
                medicineId = medicineId,
                timeMinutes = timeMinutes,
                daysMask = daysMask,
                doseQty = doseQty
            )
        )
        generateLogsForDate(LocalDate.now(), session.userId)
        scheduleDao.findById(id)?.let { alarms.scheduleNext(it) }
        id
    }

    suspend fun updateSchedule(schedule: Schedule) = withContext(Dispatchers.IO) {
        val today = LocalDate.now()
        scheduleDao.update(schedule)
        alarms.cancel(schedule.id)
        if (schedule.enabled) {
            alarms.scheduleNext(schedule)
            if ((schedule.daysMask and TimeUtils.dayBit(today.dayOfWeek)) != 0) {
                generateLogsForDate(today, session.userId)
                doseLogDao.updatePendingForSchedule(
                    schedule.id,
                    today.toString(),
                    schedule.timeMinutes,
                    schedule.doseQty
                )
            } else {
                doseLogDao.deletePendingForScheduleOn(schedule.id, today.toString())
            }
        } else {
            doseLogDao.deletePendingForScheduleOn(schedule.id, today.toString())
        }
    }

    suspend fun setScheduleEnabled(schedule: Schedule, enabled: Boolean) = withContext(Dispatchers.IO) {
        val updated = schedule.copy(enabled = enabled)
        val today = LocalDate.now()
        scheduleDao.update(updated)
        alarms.cancel(schedule.id)
        if (enabled) {
            alarms.scheduleNext(updated)
            generateLogsForDate(today, session.userId)
            if ((updated.daysMask and TimeUtils.dayBit(today.dayOfWeek)) != 0) {
                doseLogDao.updatePendingForSchedule(
                    updated.id,
                    today.toString(),
                    updated.timeMinutes,
                    updated.doseQty
                )
            }
        } else {
            doseLogDao.deletePendingForScheduleOn(updated.id, today.toString())
        }
    }

    suspend fun deleteSchedule(schedule: Schedule) = withContext(Dispatchers.IO) {
        alarms.cancel(schedule.id)
        scheduleDao.delete(schedule)
    }

    // ---------- Dose logs ----------

    fun observeTodayLogs(userId: Long = session.userId, date: String = LocalDate.now().toString()): Flow<List<DoseLogWithMedicine>> =
        doseLogDao.observeForDate(userId, date)

    fun observeLogsBetween(userId: Long = session.userId, from: String, to: String): Flow<List<DoseLogWithMedicine>> =
        doseLogDao.observeBetween(userId, from, to)

    fun observeStatusCounts(userId: Long = session.userId, from: String, to: String): Flow<List<StatusCount>> =
        doseLogDao.observeStatusCounts(userId, from, to)

    fun observeLogCount(userId: Long = session.userId): Flow<Int> =
        doseLogDao.observeLogCount(userId)

    suspend fun findLog(id: Long): DoseLogWithMedicine? = doseLogDao.findWithMedicine(id)

    suspend fun findLogForSchedule(scheduleId: Long, date: LocalDate): DoseLog? =
        doseLogDao.findForScheduleDate(scheduleId, date.toString())

    /**
     * Creates PENDING log rows for every enabled schedule due on [date].
     * Safe to call repeatedly (unique schedule/date index).
     */
    suspend fun generateLogsForDate(date: LocalDate = LocalDate.now(), userId: Long = session.userId) =
        withContext(Dispatchers.IO) {
            if (userId <= 0) return@withContext
            val mask = TimeUtils.dayBit(date.dayOfWeek)
            val schedules = scheduleDao.getEnabledForUser(userId)
            val due = schedules.filter { (it.daysMask and mask) != 0 }
            for (schedule in due) {
                doseLogDao.insertIgnore(
                    DoseLog(
                        userId = userId,
                        medicineId = schedule.medicineId,
                        scheduleId = schedule.id,
                        date = date.toString(),
                        timeMinutes = schedule.timeMinutes,
                        doseQty = schedule.doseQty
                    )
                )
            }
            // Remove dangling pending rows that are over 45 days old.
            doseLogDao.deleteStalePending(userId, date.minusDays(45).toString())
        }

    suspend fun markTaken(logId: Long): Boolean = withContext(Dispatchers.IO) {
        val item = doseLogDao.findWithMedicine(logId) ?: return@withContext false
        if (item.log.status != DoseStatus.PENDING) return@withContext false
        doseLogDao.updateStatus(logId, DoseStatus.TAKEN, System.currentTimeMillis())
        medicineDao.decrementStock(item.medicine.id, item.log.doseQty)
        notifications.cancelDose(logId)

        val updated = medicineDao.findById(item.medicine.id)
        if (updated != null && updated.remainingStock <= updated.lowStockThreshold) {
            notifications.showStockAlert(updated)
            session.setLastStockAlertDate(updated.id, LocalDate.now().toString())
        }
        true
    }

    suspend fun markSkipped(logId: Long): Boolean = withContext(Dispatchers.IO) {
        val item = doseLogDao.findWithMedicine(logId) ?: return@withContext false
        if (item.log.status != DoseStatus.PENDING) return@withContext false
        doseLogDao.updateStatus(logId, DoseStatus.SKIPPED, System.currentTimeMillis())
        notifications.cancelDose(logId)
        true
    }

    suspend fun snooze(logId: Long) = withContext(Dispatchers.IO) {
        alarms.scheduleSnooze(logId)
        notifications.cancelDose(logId)
    }

    // ---------- Alarms / notifications ----------

    suspend fun rescheduleAllAlarms() = withContext(Dispatchers.IO) {
        if (!session.isLoggedIn) return@withContext
        scheduleDao.getEnabledForUser(session.userId).forEach { alarms.scheduleNext(it) }
    }

    suspend fun logoutAndClear() = withContext(Dispatchers.IO) {
        if (session.isLoggedIn) {
            scheduleDao.getAllForUser(session.userId).forEach { alarms.cancel(it.id) }
        }
        notifications.cancelAll()
        session.logout()
    }
}

sealed class AuthException : Exception() {
    class EmailTaken : AuthException()
    class InvalidCredentials : AuthException()
}
