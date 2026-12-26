package com.personalvault.ui.screens.money.transaction

import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.model.TransactionType
import com.personalvault.data.repository.OfflineMoneyRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth
import java.time.ZoneId

class EditTransactionCategoryFilterTest {

    private val allCategories = listOf(
        CategoryEntity(id = 1, name = "Bills", iconName = "ReceiptCheck", colorHex = 0xFFF59E0B, isDefault = true, orderIndex = 0),
        CategoryEntity(id = 2, name = "Groceries", iconName = "ShoppingCart", colorHex = 0xFF2ECC71, isDefault = true, orderIndex = 1),
        CategoryEntity(id = 3, name = "Transport", iconName = "CarAuto", colorHex = 0xFF38BDF8, isDefault = true, orderIndex = 2),
        CategoryEntity(id = 4, name = "Fun", iconName = "GamepadController", colorHex = 0xFFA855F7, isDefault = true, orderIndex = 3),
        CategoryEntity(id = 5, name = "Dining", iconName = "CoffeeCup", colorHex = 0xFFFF5A5F, isDefault = true, orderIndex = 4),
        CategoryEntity(id = 6, name = "Shopping", iconName = "CreditCard", colorHex = 0xFFEC4899, isDefault = true, orderIndex = 5),
        CategoryEntity(id = 7, name = "Health", iconName = "Health", colorHex = 0xFFF43F5E, isDefault = true, orderIndex = 6),
        CategoryEntity(id = 8, name = "Education", iconName = "Study", colorHex = 0xFF6366F1, isDefault = true, orderIndex = 7),
        CategoryEntity(id = 9, name = "Salary", iconName = "BankBuilding", colorHex = 0xFF32D7C0, isDefault = true, orderIndex = 8),
        CategoryEntity(id = 10, name = "Freelance", iconName = "LaptopComputer", colorHex = 0xFF14B8A6, isDefault = true, orderIndex = 9),
        CategoryEntity(id = 11, name = "Allowance", iconName = "WalletMoney", colorHex = 0xFF22C55E, isDefault = true, orderIndex = 10),
        CategoryEntity(id = 12, name = "Gifts", iconName = "SparklesStar", colorHex = 0xFFF97316, isDefault = true, orderIndex = 11),
        CategoryEntity(id = 13, name = "Other", iconName = "Other", colorHex = 0xFF8E92A2, isDefault = true, orderIndex = 12)
    )

    private fun rankCategoriesByUsage(
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        targetType: TransactionType,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<CategoryEntity> {
        if (categories.isEmpty()) return emptyList()
        val currentMonth = YearMonth.now(zoneId)
        val monthStart = currentMonth.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val monthCounts = mutableMapOf<Long, Int>()

        for (tx in transactions) {
            if (tx.type != targetType) continue
            val catId = tx.categoryId ?: continue
            if (tx.timestamp >= monthStart) {
                monthCounts[catId] = (monthCounts[catId] ?: 0) + 1
            }
        }

        val incomeOnlyNames = setOf("salary", "freelance", "allowance", "gifts")
        val expenseOnlyNames = setOf("bills", "groceries", "transport", "fun", "dining", "shopping", "health", "education")

        val matchingCategories = categories.filter { category ->
            val lower = category.name.trim().lowercase()
            when (targetType) {
                TransactionType.EXPENSE -> lower !in incomeOnlyNames
                TransactionType.INCOME -> lower !in expenseOnlyNames
                TransactionType.TRANSFER -> true
            }
        }

        return matchingCategories.sortedWith(
            compareByDescending<CategoryEntity> { monthCounts[it.id] ?: 0 }
                .thenBy { it.orderIndex }
                .thenBy { it.id }
        )
    }

    @Test
    fun expenseTransaction_excludesIncomeOnlyCategories_andKeepsZeroUsageCategories() {
        val ranked = rankCategoriesByUsage(
            categories = allCategories,
            transactions = emptyList(),
            targetType = TransactionType.EXPENSE
        )

        // Verify income only names are excluded
        val names = ranked.map { it.name.lowercase() }
        assertFalse(names.contains("salary"))
        assertFalse(names.contains("freelance"))
        assertFalse(names.contains("allowance"))
        assertFalse(names.contains("gifts"))

        // Verify expense categories and shared Other are included
        assertTrue(names.contains("bills"))
        assertTrue(names.contains("groceries"))
        assertTrue(names.contains("other"))

        // Even with 0 transactions, all matching categories (9 items) are present
        assertEquals(9, ranked.size)

        // Top 5 items are the first 5 in orderIndex
        val top5 = ranked.take(5).map { it.name }
        assertEquals(listOf("Bills", "Groceries", "Transport", "Fun", "Dining"), top5)
    }

    @Test
    fun incomeTransaction_excludesExpenseOnlyCategories_andKeepsZeroUsageCategories() {
        val ranked = rankCategoriesByUsage(
            categories = allCategories,
            transactions = emptyList(),
            targetType = TransactionType.INCOME
        )

        val names = ranked.map { it.name.lowercase() }
        assertFalse(names.contains("bills"))
        assertFalse(names.contains("groceries"))
        assertFalse(names.contains("transport"))

        // Income categories and Other are included
        assertTrue(names.contains("salary"))
        assertTrue(names.contains("freelance"))
        assertTrue(names.contains("allowance"))
        assertTrue(names.contains("gifts"))
        assertTrue(names.contains("other"))

        // Total 5 items
        assertEquals(5, ranked.size)
        val top5 = ranked.take(5).map { it.name }
        assertEquals(listOf("Salary", "Freelance", "Allowance", "Gifts", "Other"), top5)
    }

    @Test
    fun monthlyUsage_promotesUsedCategoryToTop() {
        val txThisMonth = TransactionEntity(
            id = 1,
            accountId = 1,
            categoryId = 5, // Dining
            amount = 150.0,
            type = TransactionType.EXPENSE,
            timestamp = System.currentTimeMillis()
        )

        val ranked = rankCategoriesByUsage(
            categories = allCategories,
            transactions = listOf(txThisMonth),
            targetType = TransactionType.EXPENSE
        )

        // Dining was used this month, so it should rank #1
        assertEquals("Dining", ranked.first().name)
    }
}
