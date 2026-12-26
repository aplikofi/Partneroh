package com.personalvault.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.personalvault.data.local.model.OrderBy
import com.personalvault.data.local.model.SortBy
import com.personalvault.data.local.model.SortPreferences
import com.personalvault.data.local.model.SortingMethod

@Entity(tableName = "sort_preferences")
data class SortPreferencesEntity(
    @PrimaryKey
    val id: Int = 1,
    val sortingMethod: SortingMethod = SortingMethod.GLOBAL,
    val sortBy: SortBy = SortBy.TIME,
    val orderBy: OrderBy = OrderBy.ASCENDING
) {
    fun toDomain(): SortPreferences = SortPreferences(
        sortingMethod = sortingMethod,
        sortBy = sortBy,
        orderBy = orderBy
    )
}

