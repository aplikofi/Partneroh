package com.personalvault.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.personalvault.data.local.model.DebtDirection

@Entity(
    tableName = "debts_loans",
    indices = [
        Index(value = ["direction"]),
        Index(value = ["isSettled"]),
        Index(value = ["dueDate"])
    ]
)
data class DebtLoanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val direction: DebtDirection,
    val personName: String,
    val principalAmount: Double,
    val repaidAmount: Double = 0.0,
    val accountId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val dueDate: Long? = null,
    val note: String? = null,
    val isSettled: Boolean = false
)

