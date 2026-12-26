package com.personalvault.data.repository

import com.personalvault.data.local.dao.SortPreferencesDao
import com.personalvault.data.local.entity.SortPreferencesEntity
import com.personalvault.data.local.model.OrderBy
import com.personalvault.data.local.model.SortBy
import com.personalvault.data.local.model.SortPreferences
import com.personalvault.data.local.model.SortingMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface SortPreferencesRepository {
    val sortPreferencesStream: Flow<SortPreferences>
    suspend fun getSortPreferences(): SortPreferences
    suspend fun updateSortPreferences(sortingMethod: SortingMethod, sortBy: SortBy, orderBy: OrderBy)
    suspend fun updateSortingMethod(sortingMethod: SortingMethod)
    suspend fun updateSortBy(sortBy: SortBy)
    suspend fun updateOrderBy(orderBy: OrderBy)
}

class OfflineSortPreferencesRepository(
    private val sortPreferencesDao: SortPreferencesDao
) : SortPreferencesRepository {

    override val sortPreferencesStream: Flow<SortPreferences> =
        sortPreferencesDao.getPreferencesStream().map { entity ->
            entity?.toDomain() ?: SortPreferences()
        }

    override suspend fun getSortPreferences(): SortPreferences {
        return sortPreferencesDao.getPreferencesDirect()?.toDomain() ?: SortPreferences()
    }

    override suspend fun updateSortPreferences(
        sortingMethod: SortingMethod,
        sortBy: SortBy,
        orderBy: OrderBy
    ) {
        sortPreferencesDao.insertOrUpdatePreferences(
            SortPreferencesEntity(
                id = 1,
                sortingMethod = sortingMethod,
                sortBy = sortBy,
                orderBy = orderBy
            )
        )
    }

    override suspend fun updateSortingMethod(sortingMethod: SortingMethod) {
        val curr = getSortPreferences()
        updateSortPreferences(sortingMethod, curr.sortBy, curr.orderBy)
    }

    override suspend fun updateSortBy(sortBy: SortBy) {
        val curr = getSortPreferences()
        updateSortPreferences(curr.sortingMethod, sortBy, curr.orderBy)
    }

    override suspend fun updateOrderBy(orderBy: OrderBy) {
        val curr = getSortPreferences()
        updateSortPreferences(curr.sortingMethod, curr.sortBy, orderBy)
    }
}

