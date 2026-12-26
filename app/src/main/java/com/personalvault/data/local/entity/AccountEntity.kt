package com.personalvault.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.personalvault.data.local.model.AccountType

@Entity(
    tableName = "accounts",
    indices = [
        Index(value = ["displayOrder"])
    ]
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val type: AccountType,
    val currency: String = "INR",
    val initialBalance: Double = 0.0,
    val isIncludedInTotal: Boolean = true,
    val isFavorite: Boolean = false,
    val iconKey: String = "wallet",
    val colorArgb: Int = 0xFF32D7C0.toInt(),
    val displayOrder: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val openedAt: Long = System.currentTimeMillis(),
    val note: String? = null,
    val subtypeLabel: String? = null
)
