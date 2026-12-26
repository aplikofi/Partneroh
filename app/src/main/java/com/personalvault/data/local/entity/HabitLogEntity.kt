package com.personalvault.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.personalvault.data.local.model.LogStatus

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["habitId", "dateTimestamp"], unique = true),
        Index(value = ["habitId"]),
        Index(value = ["dateTimestamp"])
    ]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val habitId: Long,
    val dateTimestamp: Long,
    val status: LogStatus,
    val valueLogged: Double? = null,
    val noteText: String? = null,
    val completedChecklistItemIdsJson: String? = null
)

