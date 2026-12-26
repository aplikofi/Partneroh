package com.personalvault.data.repository

import androidx.room.withTransaction
import com.personalvault.data.local.AppDatabase
import com.personalvault.data.local.dao.CategoryDao
import com.personalvault.data.local.dao.HabitDao
import com.personalvault.data.local.dao.TaskDao
import com.personalvault.data.local.entity.CategoryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal val sharedCategorySeedMutex = Mutex()

data class CategoryWithEntryCount(
    val category: CategoryEntity,
    val entryCount: Int
)

interface CategoryRepository {
    val categoriesStream: Flow<List<CategoryEntity>>
    fun getCategoriesWithCounts(): Flow<List<CategoryWithEntryCount>>
    fun getCategoryByIdStream(id: Long): Flow<CategoryEntity?>
    suspend fun getCategoryById(id: Long): CategoryEntity?
    suspend fun insertCategory(category: CategoryEntity): Long
    suspend fun updateCategory(category: CategoryEntity)
    suspend fun deleteCategory(category: CategoryEntity)
    suspend fun ensureDefaultCategoriesSeeded()
}

class OfflineCategoryRepository(
    private val categoryDao: CategoryDao,
    private val habitDao: HabitDao,
    private val taskDao: TaskDao,
    private val database: AppDatabase? = null
) : CategoryRepository {

    private suspend inline fun <T> runInTransaction(crossinline block: suspend () -> T): T {
        return if (database != null) {
            database.withTransaction { block() }
        } else {
            block()
        }
    }

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        applicationScope.launch {
            ensureDefaultCategoriesSeeded()
        }
    }

    override val categoriesStream: Flow<List<CategoryEntity>> = categoryDao.getAllCategoriesFlow()
        .onStart { ensureDefaultCategoriesSeeded() }

    override fun getCategoriesWithCounts(): Flow<List<CategoryWithEntryCount>> {
        return combine(
            categoryDao.getAllCategoriesFlow().onStart { ensureDefaultCategoriesSeeded() },
            habitDao.getAllHabitsIncludingPeriodicFlow(),
            taskDao.getSingleTasksFlow()
        ) { categories, habits, tasks ->
            categories.map { category ->
                val habitCount = habits.count { it.category.equals(category.name, ignoreCase = true) }
                val taskCount = tasks.count { it.category.equals(category.name, ignoreCase = true) }
                CategoryWithEntryCount(
                    category = category,
                    entryCount = habitCount + taskCount
                )
            }
        }
    }

    override fun getCategoryByIdStream(id: Long): Flow<CategoryEntity?> {
        return categoryDao.getCategoryById(id)
    }

    override suspend fun getCategoryById(id: Long): CategoryEntity? {
        return categoryDao.getCategoryByIdDirect(id)
    }

    override suspend fun insertCategory(category: CategoryEntity): Long {
        return categoryDao.insertCategory(category)
    }

    override suspend fun updateCategory(category: CategoryEntity) = runInTransaction {
        val existing = categoryDao.getCategoryByIdDirect(category.id)
        if (existing != null && existing.name != category.name) {
            // Reassign habits and tasks if category name was updated
            habitDao.reassignHabitsCategory(existing.name, category.name)
            taskDao.reassignTasksCategory(existing.name, category.name)
        }
        categoryDao.updateCategory(category)
    }

    override suspend fun deleteCategory(category: CategoryEntity) = runInTransaction {
        if (category.isDefault) {
            // Cannot delete default categories
            return@runInTransaction
        }
        // Safely reassign all habits and tasks using this custom category to "Other"
        habitDao.reassignHabitsCategory(category.name, "Other")
        taskDao.reassignTasksCategory(category.name, "Other")
        categoryDao.deleteCategory(category)
    }

    override suspend fun ensureDefaultCategoriesSeeded() = sharedCategorySeedMutex.withLock {
        val existing = categoryDao.getAllCategoriesDirect()
        if (existing.isEmpty()) {
            categoryDao.insertCategories(DEFAULT_CATEGORY_ENTITIES)
            return@withLock
        }
        val existingNamesLower = existing.map { it.name.trim().lowercase() }.toSet()
        val hasAnyHabitDefaults = listOf("study", "work", "home", "art", "gym", "outdoor", "mental health")
            .any { it in existingNamesLower }
        if (!hasAnyHabitDefaults) {
            var nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: -1) + 1
            val missing = DEFAULT_CATEGORY_ENTITIES
                .filter { it.name.trim().lowercase() !in existingNamesLower }
                .map { it.copy(orderIndex = nextOrder++) }
            if (missing.isNotEmpty()) {
                categoryDao.insertCategories(missing)
            }
        }
    }

    companion object {
        val DEFAULT_CATEGORY_ENTITIES = listOf(
            CategoryEntity(
                name = "Other",
                iconName = "Other",
                colorHex = 0xFFEF4444,
                isDefault = true,
                orderIndex = 0
            ),
            CategoryEntity(
                name = "Health",
                iconName = "Health",
                colorHex = 0xFFF43F5E,
                isDefault = true,
                orderIndex = 1
            ),
            CategoryEntity(
                name = "Study",
                iconName = "Study",
                colorHex = 0xFFE11D48,
                isDefault = true,
                orderIndex = 2
            ),
            CategoryEntity(
                name = "Work",
                iconName = "Work",
                colorHex = 0xFFA855F7,
                isDefault = true,
                orderIndex = 3
            ),
            CategoryEntity(
                name = "Home",
                iconName = "Home",
                colorHex = 0xFF8B5CF6,
                isDefault = true,
                orderIndex = 4
            ),
            CategoryEntity(
                name = "Art",
                iconName = "Art",
                colorHex = 0xFF818CF8,
                isDefault = true,
                orderIndex = 5
            ),
            CategoryEntity(
                name = "Gym",
                iconName = "Gym",
                colorHex = 0xFF38BDF8,
                isDefault = true,
                orderIndex = 6
            ),
            CategoryEntity(
                name = "Outdoor",
                iconName = "Outdoor",
                colorHex = 0xFF14B8A6,
                isDefault = true,
                orderIndex = 7
            ),
            CategoryEntity(
                name = "Mental health",
                iconName = "Mental health",
                colorHex = 0xFF10B981,
                isDefault = true,
                orderIndex = 8
            )
        )
    }
}

