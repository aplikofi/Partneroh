package com.personalvault.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.personalvault.data.local.model.RecurrenceIntervalUnit
import com.personalvault.data.local.model.TransactionStatus
import com.personalvault.data.local.model.TransactionType

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["toAccountId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["toAccountId"]),
        Index(value = ["categoryId"]),
        Index(value = ["timestamp"]),
        Index(value = ["type"]),
        Index(value = ["nextRecurrenceTriggerAt"]),
        Index(value = ["parentRecurringTransactionId"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val accountId: Long,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val amount: Double,
    val type: TransactionType,
    val timestamp: Long,
    val note: String? = null,
    val status: TransactionStatus = TransactionStatus.SETTLED,
    val isExcludedFromBudget: Boolean = false,
    val name: String? = null,
    val receiptUri: String? = null,
    @ColumnInfo(defaultValue = "0")
    val isRecurring: Boolean = false,
    @ColumnInfo(defaultValue = "")
    val tagIds: List<Long> = emptyList(),
    val recurrenceIntervalValue: Int? = null,
    val recurrenceIntervalUnit: RecurrenceIntervalUnit? = null,
    val recurrenceAnchorTimestamp: Long? = null,
    val nextRecurrenceTriggerAt: Long? = null,
    val parentRecurringTransactionId: Long? = null
)
