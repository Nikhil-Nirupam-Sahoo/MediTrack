package com.meditrack.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    val passwordHash: String,
    val salt: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "medicines",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("userId")]
)
data class Medicine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val name: String,
    val dosage: String = "",
    val totalStock: Int,
    val remainingStock: Int,
    val lowStockThreshold: Int = 5,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "schedules",
    foreignKeys = [
        ForeignKey(
            entity = Medicine::class,
            parentColumns = ["id"],
            childColumns = ["medicineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("medicineId")]
)
data class Schedule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val medicineId: Long,
    /** Minutes from midnight, 0..1439. */
    val timeMinutes: Int,
    /** Bit 0 = Monday ... bit 6 = Sunday. */
    val daysMask: Int,
    val doseQty: Int = 1,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "dose_logs",
    foreignKeys = [
        ForeignKey(
            entity = Medicine::class,
            parentColumns = ["id"],
            childColumns = ["medicineId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Schedule::class,
            parentColumns = ["id"],
            childColumns = ["scheduleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("userId"),
        Index("date"),
        Index("medicineId"),
        Index(value = ["scheduleId", "date"], unique = true)
    ]
)
data class DoseLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val medicineId: Long,
    val scheduleId: Long,
    /** ISO date, yyyy-MM-dd. */
    val date: String,
    val timeMinutes: Int,
    val doseQty: Int,
    val status: DoseStatus = DoseStatus.PENDING,
    val actionAt: Long? = null
)

enum class DoseStatus { PENDING, TAKEN, SKIPPED }

data class DoseLogWithMedicine(
    @Embedded val log: DoseLog,
    @Relation(parentColumn = "medicineId", entityColumn = "id")
    val medicine: Medicine
)

data class ScheduleWithMedicine(
    @Embedded val schedule: Schedule,
    @Relation(parentColumn = "medicineId", entityColumn = "id")
    val medicine: Medicine
)

data class StatusCount(
    val status: String,
    val count: Int
)
