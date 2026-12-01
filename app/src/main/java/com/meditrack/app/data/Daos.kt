package com.meditrack.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert
    suspend fun insert(user: User): Long

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun findByEmail(email: String): User?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): User?
}

@Dao
interface MedicineDao {
    @Query("SELECT * FROM medicines WHERE userId = :userId ORDER BY name COLLATE NOCASE")
    fun observeForUser(userId: Long): Flow<List<Medicine>>

    @Query("SELECT * FROM medicines WHERE userId = :userId ORDER BY name COLLATE NOCASE")
    suspend fun getAllForUser(userId: Long): List<Medicine>

    @Query("SELECT * FROM medicines WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): Medicine?

    @Insert
    suspend fun insert(medicine: Medicine): Long

    @Update
    suspend fun update(medicine: Medicine)

    @Delete
    suspend fun delete(medicine: Medicine)

    @Query("UPDATE medicines SET remainingStock = MAX(0, remainingStock - :qty) WHERE id = :id")
    suspend fun decrementStock(id: Long, qty: Int)

    @Query("UPDATE medicines SET remainingStock = remainingStock + :qty WHERE id = :id")
    suspend fun increaseStock(id: Long, qty: Int)

    @Query("SELECT COUNT(*) FROM medicines WHERE userId = :userId")
    fun observeCount(userId: Long): Flow<Int>
}

@Dao
interface ScheduleDao {
    @Transaction
    @Query("SELECT * FROM schedules WHERE medicineId IN (SELECT id FROM medicines WHERE userId = :userId) ORDER BY timeMinutes, id")
    fun observeForUser(userId: Long): Flow<List<ScheduleWithMedicine>>

    @Transaction
    @Query("SELECT * FROM schedules WHERE id = :id LIMIT 1")
    suspend fun findWithMedicine(id: Long): ScheduleWithMedicine?

    @Transaction
    @Query("SELECT * FROM schedules WHERE medicineId = :medicineId ORDER BY timeMinutes")
    suspend fun getForMedicine(medicineId: Long): List<ScheduleWithMedicine>

    @Query("SELECT * FROM schedules WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): Schedule?

    @Query("SELECT s.* FROM schedules s INNER JOIN medicines m ON m.id = s.medicineId WHERE m.userId = :userId AND s.enabled = 1")
    suspend fun getEnabledForUser(userId: Long): List<Schedule>

    @Query("SELECT s.* FROM schedules s INNER JOIN medicines m ON m.id = s.medicineId WHERE m.userId = :userId")
    suspend fun getAllForUser(userId: Long): List<Schedule>

    @Query("SELECT * FROM schedules WHERE medicineId = :medicineId")
    suspend fun getAllForMedicine(medicineId: Long): List<Schedule>

    @Insert
    suspend fun insert(schedule: Schedule): Long

    @Update
    suspend fun update(schedule: Schedule)

    @Delete
    suspend fun delete(schedule: Schedule)

    @Query("SELECT COUNT(*) FROM schedules WHERE medicineId IN (SELECT id FROM medicines WHERE userId = :userId)")
    fun observeCount(userId: Long): Flow<Int>
}

@Dao
interface DoseLogDao {
    @Transaction
    @Query("SELECT * FROM dose_logs WHERE userId = :userId AND date = :date ORDER BY timeMinutes, id")
    fun observeForDate(userId: Long, date: String): Flow<List<DoseLogWithMedicine>>

    @Transaction
    @Query("SELECT * FROM dose_logs WHERE userId = :userId AND date BETWEEN :from AND :to ORDER BY date DESC, timeMinutes DESC, id DESC")
    fun observeBetween(userId: Long, from: String, to: String): Flow<List<DoseLogWithMedicine>>

    @Transaction
    @Query("SELECT * FROM dose_logs WHERE id = :id LIMIT 1")
    suspend fun findWithMedicine(id: Long): DoseLogWithMedicine?

    @Query("SELECT * FROM dose_logs WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): DoseLog?

    @Query("SELECT * FROM dose_logs WHERE scheduleId = :scheduleId AND date = :date LIMIT 1")
    suspend fun findForScheduleDate(scheduleId: Long, date: String): DoseLog?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(log: DoseLog): Long

    @Query("UPDATE dose_logs SET status = :status, actionAt = :actionAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: DoseStatus, actionAt: Long?)

    @Query("SELECT status AS status, COUNT(*) AS count FROM dose_logs WHERE userId = :userId AND date BETWEEN :from AND :to GROUP BY status")
    fun observeStatusCounts(userId: Long, from: String, to: String): Flow<List<StatusCount>>

    @Query("SELECT COUNT(*) FROM dose_logs WHERE userId = :userId")
    fun observeLogCount(userId: Long): Flow<Int>

    @Query("UPDATE dose_logs SET timeMinutes = :timeMinutes, doseQty = :doseQty WHERE scheduleId = :scheduleId AND date = :date AND status = 'PENDING'")
    suspend fun updatePendingForSchedule(
        scheduleId: Long,
        date: String,
        timeMinutes: Int,
        doseQty: Int
    ): Int

    @Query("DELETE FROM dose_logs WHERE scheduleId = :scheduleId AND date = :date AND status = 'PENDING'")
    suspend fun deletePendingForScheduleOn(scheduleId: Long, date: String): Int

    @Query("DELETE FROM dose_logs WHERE scheduleId = :scheduleId AND status = 'PENDING'")
    suspend fun deletePendingForSchedule(scheduleId: Long): Int

    @Query("DELETE FROM dose_logs WHERE userId = :userId AND date < :before AND status = 'PENDING'")
    suspend fun deleteStalePending(userId: Long, before: String)
}
