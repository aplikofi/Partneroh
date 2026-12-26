package com.personalvault.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.personalvault.data.local.model.BudgetCadence
import com.personalvault.data.local.model.BudgetScope

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val scope: BudgetScope = BudgetScope.ONE_CATEGORY,
    val categoryIds: List<Long> = emptyList(),
    val limitAmount: Double,
    val cadence: BudgetCadence = BudgetCadence.MONTHLY,
    val startDate: Long,
    val endDate: Long? = null,
    val rolloverEnabled: Boolean = false,
    val note: String? = null
)

