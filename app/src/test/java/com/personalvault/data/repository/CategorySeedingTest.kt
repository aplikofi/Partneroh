package com.personalvault.data.repository

import com.personalvault.data.local.dao.AccountDao
import com.personalvault.data.local.dao.BudgetDao
import com.personalvault.data.local.dao.CategoryDao
import com.personalvault.data.local.dao.DebtDao
import com.personalvault.data.local.dao.OverviewCardConfigDao
import com.personalvault.data.local.dao.TagDao
import com.personalvault.data.local.dao.TransactionDao
import com.personalvault.data.local.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.lang.reflect.Proxy

class CategorySeedingTest {

    private class FakeCategoryDao : CategoryDao {
        private val list = mutableListOf<CategoryEntity>()
        private val flow = MutableStateFlow<List<CategoryEntity>>(emptyList())

        private fun update() {
            flow.value = list.toList()
        }

        override fun getAllCategoriesFlow(): Flow<List<CategoryEntity>> = flow
        override suspend fun getAllCategoriesDirect(): List<CategoryEntity> = list.toList()
        override fun getCategoryById(id: Long): Flow<CategoryEntity?> =
            flowOf(list.firstOrNull { it.id == id })
        override suspend fun getCategoryByIdDirect(id: Long): CategoryEntity? =
            list.firstOrNull { it.id == id }
        override suspend fun getCategoryByName(name: String): CategoryEntity? =
            list.firstOrNull { it.name.equals(name, ignoreCase = true) }
        override suspend fun insertCategory(category: CategoryEntity): Long {
            val id = if (category.id == 0L) (list.size + 1).toLong() else category.id
            list.add(category.copy(id = id))
            update()
            return id
        }
        override suspend fun insertCategories(categories: List<CategoryEntity>) {
            categories.forEach { insertCategory(it) }
        }
        override suspend fun updateCategory(category: CategoryEntity) {
            val idx = list.indexOfFirst { it.id == category.id }
            if (idx >= 0) list[idx] = category
            update()
        }
        override suspend fun deleteCategory(category: CategoryEntity) {
            list.removeAll { it.id == category.id }
            update()
        }
        override suspend fun getCategoriesCount(): Int = list.size
    }

    private inline fun <reified T : Any> createStubDao(): T {
        return Proxy.newProxyInstance(
            T::class.java.classLoader,
            arrayOf(T::class.java)
        ) { _, method, _ ->
            when (method.returnType) {
                Flow::class.java -> flowOf(emptyList<Any>())
                List::class.java -> emptyList<Any>()
                java.lang.Boolean.TYPE -> false
                java.lang.Integer.TYPE -> 0
                java.lang.Long.TYPE -> 0L
                java.lang.Double.TYPE -> 0.0
                else -> null
            }
        } as T
    }

    private lateinit var categoryDao: FakeCategoryDao
    private lateinit var repository: OfflineMoneyRepository

    @Before
    fun setUp() {
        categoryDao = FakeCategoryDao()
        repository = OfflineMoneyRepository(
            accountDao = createStubDao<AccountDao>(),
            transactionDao = createStubDao<TransactionDao>(),
            overviewCardConfigDao = createStubDao<OverviewCardConfigDao>(),
            categoryDao = categoryDao,
            tagDao = createStubDao<TagDao>(),
            budgetDao = createStubDao<BudgetDao>(),
            debtDao = createStubDao<DebtDao>()
        )
    }

    @Test
    fun seedDefaultMoneyCategories_whenEmpty_insertsBothExpenseAndIncome() = runBlocking {
        repository.seedDefaultMoneyCategoriesIfEmpty()
        val all = categoryDao.getAllCategoriesDirect()
        val names = all.map { it.name }.toSet()

        // 8 default expense categories
        assertTrue(names.contains("Bills"))
        assertTrue(names.contains("Groceries"))
        assertTrue(names.contains("Transport"))
        assertTrue(names.contains("Fun"))
        assertTrue(names.contains("Dining"))
        assertTrue(names.contains("Shopping"))
        assertTrue(names.contains("Health"))
        assertTrue(names.contains("Education"))

        // 5 default income categories
        assertTrue(names.contains("Salary"))
        assertTrue(names.contains("Freelance"))
        assertTrue(names.contains("Allowance"))
        assertTrue(names.contains("Gifts"))
        assertTrue(names.contains("Other"))

        // Total should be 13 default categories
        assertEquals(13, all.size)
    }

    @Test
    fun seedDefaultMoneyCategories_whenHabitCategoriesOnlyExist_insertsMissingWithoutDuplicating() = runBlocking {
        // Seed Habit categories first (which include Other and Health)
        OfflineCategoryRepository.DEFAULT_CATEGORY_ENTITIES.forEach {
            categoryDao.insertCategory(it)
        }
        val habitCount = categoryDao.getAllCategoriesDirect().size
        assertEquals(9, habitCount)

        repository.seedDefaultMoneyCategoriesIfEmpty()
        val all = categoryDao.getAllCategoriesDirect()
        val names = all.map { it.name.lowercase() }

        // Confirm missing expense categories exist now
        assertTrue(names.contains("bills"))
        assertTrue(names.contains("groceries"))
        assertTrue(names.contains("transport"))
        assertTrue(names.contains("fun"))
        assertTrue(names.contains("dining"))
        assertTrue(names.contains("shopping"))
        assertTrue(names.contains("education"))

        // Confirm missing income categories exist now
        assertTrue(names.contains("salary"))
        assertTrue(names.contains("freelance"))
        assertTrue(names.contains("allowance"))
        assertTrue(names.contains("gifts"))

        // Confirm "Other" and "Health" were not duplicated
        assertEquals(1, names.count { it == "other" })
        assertEquals(1, names.count { it == "health" })
    }
}
