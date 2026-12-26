package com.personalvault.domain.engine

import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.model.AccountType
import com.personalvault.data.local.model.TransactionStatus
import com.personalvault.data.local.model.TransactionType
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure Kotlin statistics analytics engine for Phase 3 Money Statistics.
 * Zero Android dependencies so all metrics can be tested directly on the JVM.
 */
object StatisticsCalculationEngine {

    private const val UNCATEGORIZED_LABEL = "Uncategorized"
    private const val UNCATEGORIZED_ICON = "category"
    private const val UNCATEGORIZED_COLOR_HEX = 0xFF7B7F90L
    private const val SAVED_COLOR_HEX = 0xFF2ECC71L
    private const val SMALL_EXPENSE_THRESHOLD = 500.0

    // =========================================================================
    // Result Models
    // =========================================================================

    data class NetSavingsSummary(
        val netAmount: Double,
        val totalIncome: Double,
        val totalExpense: Double,
        val incomeCount: Int,
        val expenseCount: Int,
        val savingsRatePercent: Int,
        val vsPriorPercent: Int?,
        val vsPriorLabel: String?,
        val sparklineValues: List<Double>,
        val largestExpenseCategoryName: String?,
        val largestExpenseCategorySharePercent: Int
    )

    data class CashFlowDayBucket(
        val index: Int,
        val date: LocalDate,
        val label: String,
        val cumulativeNet: Double,
        val dailyExpense: Double,
        val hasIncome: Boolean
    )

    data class CashFlowAnalytics(
        val buckets: List<CashFlowDayBucket>,
        val axisLabels: List<Pair<Int, String>>,
        val dailyAverageSpend: Double,
        val highestSpendAmount: Double,
        val highestSpendDate: LocalDate?,
        val highestSpendSharePercent: Int,
        val incomeDaysCount: Int
    )

    data class FlowNode(
        val categoryId: Long?,
        val label: String,
        val amount: Double,
        val colorHex: Long,
        val fractionOfSource: Float
    )

    data class IncomeToSpendingFlow(
        val totalIncome: Double,
        val totalExpense: Double,
        val savedAmount: Double,
        val deficitAmount: Double,
        val incomeSources: List<FlowNode>,
        val expenseDestinations: List<FlowNode>
    )

    data class CategorySlice(
        val categoryId: Long?,
        val name: String,
        val iconName: String,
        val colorHex: Long,
        val amount: Double,
        val percentage: Int,
        val fraction: Float
    )

    data class CategoryBreakdownResult(
        val mode: TransactionType,
        val totalAmount: Double,
        val categoryCount: Int,
        val slices: List<CategorySlice>
    )

    data class SpendingCalendarCell(
        val date: LocalDate?,
        val dayOfMonth: Int?,
        val spentAmount: Double,
        val intensityTier: Int,
        val isInPeriod: Boolean
    )

    data class SpendingRhythmResult(
        val monthYearLabel: String,
        val cells: List<SpendingCalendarCell>,
        val noSpendDays: Int,
        val maxDailySpend: Double
    )

    enum class TimeOfDayBucket(val label: String, val rangeHint: String) {
        MORNING("Morning", "05:00–11:59"),
        AFTERNOON("Afternoon", "12:00–16:59"),
        EVENING("Evening", "17:00–20:59"),
        NIGHT("Night", "21:00–04:59")
    }

    data class WeekdaySpendAverage(
        val dayOfWeek: DayOfWeek,
        val shortLabel: String,
        val fullLabel: String,
        val averageSpend: Double,
        val totalSpend: Double,
        val isPeak: Boolean
    )

    data class TimeOfDaySlice(
        val bucket: TimeOfDayBucket,
        val amount: Double,
        val percentage: Int,
        val fraction: Float,
        val isPeak: Boolean
    )

    data class TimeSpendingPatternsResult(
        val weekdayAverages: List<WeekdaySpendAverage>,
        val peakWeekday: WeekdaySpendAverage?,
        val timeOfDaySlices: List<TimeOfDaySlice>,
        val peakTimeBucket: TimeOfDaySlice?
    )

    data class CategoryPeriodDelta(
        val categoryId: Long?,
        val name: String,
        val currentSpend: Double,
        val priorSpend: Double,
        val deltaAmount: Double,
        val isNewInCurrent: Boolean
    )

    data class PeriodChangesResult(
        val hasComparison: Boolean,
        val priorLabel: String,
        val totalCurrentSpend: Double,
        val totalPriorSpend: Double,
        val totalDeltaAmount: Double,
        val totalDeltaPercent: Int?,
        val deltas: List<CategoryPeriodDelta>,
        val newCategoryNames: List<String>,
        val topMoverName: String?
    )

    data class FrequentExpenseSummary(
        val title: String,
        val count: Int,
        val totalAmount: Double,
        val averageAmount: Double
    )

    data class LargestExpenseEntry(
        val transactionId: Long,
        val title: String,
        val categoryName: String,
        val iconName: String,
        val colorHex: Long,
        val date: LocalDate,
        val accountName: String,
        val accountId: Long,
        val amount: Double,
        val currency: String
    )

    data class ExpensePatternsResult(
        val expenseCount: Int,
        val averageEntry: Double,
        val smallExpenseThreshold: Double,
        val smallExpenseCount: Int,
        val smallExpenseTotal: Double,
        val smallExpensePercentOfSpend: Int,
        val mostFrequent: FrequentExpenseSummary?,
        val largestExpenses: List<LargestExpenseEntry>
    )

    data class AccountFlowSummary(
        val accountId: Long,
        val accountName: String,
        val accountType: AccountType,
        val typeLabel: String,
        val currency: String,
        val iconKey: String,
        val colorArgb: Int,
        val inAmount: Double,
        val outAmount: Double,
        val netDelta: Double
    )

    data class AccountFlowsResult(
        val accounts: List<AccountFlowSummary>,
        val transferCount: Int,
        val totalTransferred: Double
    )

    // =========================================================================
    // 1. Net & Savings Summary
    // =========================================================================

    fun calculateNetAndSavingsSummary(
        currentTransactions: List<TransactionEntity>,
        priorTransactions: List<TransactionEntity>?,
        priorShortLabel: String?,
        categories: List<CategoryEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): NetSavingsSummary {
        val settledCurrent = currentTransactions.filter { it.status == TransactionStatus.SETTLED }

        var incomeSum = BigDecimal.ZERO
        var expenseSum = BigDecimal.ZERO
        var incomeCount = 0
        var expenseCount = 0
        val expenseByCategory = mutableMapOf<Long?, BigDecimal>()

        for (tx in settledCurrent) {
            val amt = safeBigDecimal(tx.amount)
            when (tx.type) {
                TransactionType.INCOME -> {
                    incomeSum = incomeSum.add(amt)
                    incomeCount++
                }
                TransactionType.EXPENSE -> {
                    expenseSum = expenseSum.add(amt)
                    expenseCount++
                    expenseByCategory[tx.categoryId] =
                        (expenseByCategory[tx.categoryId] ?: BigDecimal.ZERO).add(amt)
                }
                TransactionType.TRANSFER -> Unit
            }
        }

        val netBd = incomeSum.subtract(expenseSum)
        val totalIncome = incomeSum.toDouble()
        val totalExpense = expenseSum.toDouble()
        val netAmount = netBd.toDouble()

        val savingsRatePercent = if (incomeSum > BigDecimal.ZERO) {
            netBd.divide(incomeSum, 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal(100))
                .toDouble()
                .roundToInt()
                .coerceIn(0, 100)
        } else {
            0
        }

        val vsPriorPercent = if (priorTransactions != null && priorShortLabel != null) {
            var priorIncome = BigDecimal.ZERO
            var priorExpense = BigDecimal.ZERO
            for (tx in priorTransactions) {
                if (tx.status != TransactionStatus.SETTLED) continue
                val amt = safeBigDecimal(tx.amount)
                when (tx.type) {
                    TransactionType.INCOME -> priorIncome = priorIncome.add(amt)
                    TransactionType.EXPENSE -> priorExpense = priorExpense.add(amt)
                    TransactionType.TRANSFER -> Unit
                }
            }
            val priorNet = priorIncome.subtract(priorExpense).toDouble()
            when {
                abs(priorNet) > 0.0001 -> {
                    (((netAmount - priorNet) / abs(priorNet)) * 100.0).roundToInt()
                }
                abs(netAmount) > 0.0001 -> if (netAmount > 0) 100 else -100
                else -> null
            }
        } else {
            null
        }

        val categoryMap = categories.associateBy { it.id }
        val topCategoryEntry = expenseByCategory.entries.maxByOrNull { it.value }
        val largestCategoryName = topCategoryEntry?.let { entry ->
            entry.key?.let { categoryMap[it]?.name } ?: UNCATEGORIZED_LABEL
        }
        val largestCategoryShare = if (topCategoryEntry != null && expenseSum > BigDecimal.ZERO) {
            topCategoryEntry.value
                .divide(expenseSum, 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal(100))
                .toDouble()
                .roundToInt()
                .coerceIn(0, 100)
        } else {
            0
        }

        val cashFlow = calculateCashFlowAnalytics(
            transactions = settledCurrent,
            startDate = startDate,
            endDate = endDate,
            zoneId = zoneId
        )

        return NetSavingsSummary(
            netAmount = netAmount,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            incomeCount = incomeCount,
            expenseCount = expenseCount,
            savingsRatePercent = savingsRatePercent,
            vsPriorPercent = vsPriorPercent,
            vsPriorLabel = if (vsPriorPercent != null) priorShortLabel else null,
            sparklineValues = cashFlow.buckets.map { it.cumulativeNet },
            largestExpenseCategoryName = largestCategoryName,
            largestExpenseCategorySharePercent = largestCategoryShare
        )
    }

    // =========================================================================
    // 2. Cash Flow Analytics (Running Net + Daily Spending Bars)
    // =========================================================================

    fun calculateCashFlowAnalytics(
        transactions: List<TransactionEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): CashFlowAnalytics {
        val settled = transactions.filter { it.status == TransactionStatus.SETTLED }
        val totalDays = ChronoUnit.DAYS.between(startDate, endDate).toInt().coerceAtLeast(0) + 1

        val dailyIncome = mutableMapOf<LocalDate, BigDecimal>()
        val dailyExpense = mutableMapOf<LocalDate, BigDecimal>()
        var totalExpenseBd = BigDecimal.ZERO

        for (tx in settled) {
            if (tx.type == TransactionType.TRANSFER) continue
            val txDate = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate()
            if (txDate.isBefore(startDate) || txDate.isAfter(endDate)) continue
            val amt = safeBigDecimal(tx.amount)
            when (tx.type) {
                TransactionType.INCOME -> {
                    dailyIncome[txDate] = (dailyIncome[txDate] ?: BigDecimal.ZERO).add(amt)
                }
                TransactionType.EXPENSE -> {
                    dailyExpense[txDate] = (dailyExpense[txDate] ?: BigDecimal.ZERO).add(amt)
                    totalExpenseBd = totalExpenseBd.add(amt)
                }
                TransactionType.TRANSFER -> Unit
            }
        }

        val maxBuckets = 31
        val bucketCount = if (totalDays <= 35) totalDays else maxBuckets
        val bucketIncomes = Array(bucketCount) { BigDecimal.ZERO }
        val bucketExpenses = Array(bucketCount) { BigDecimal.ZERO }
        val bucketDates = Array(bucketCount) { startDate }

        if (totalDays <= 35) {
            for (i in 0 until totalDays) {
                val date = startDate.plusDays(i.toLong())
                bucketDates[i] = date
                bucketIncomes[i] = dailyIncome[date] ?: BigDecimal.ZERO
                bucketExpenses[i] = dailyExpense[date] ?: BigDecimal.ZERO
            }
        } else {
            for (i in 0 until bucketCount) {
                val dayOffset = ((i.toLong() * totalDays) / bucketCount)
                bucketDates[i] = startDate.plusDays(dayOffset)
            }
            for ((date, amt) in dailyIncome) {
                val dayIndex = ChronoUnit.DAYS.between(startDate, date).toInt()
                val bucket = ((dayIndex.toLong() * bucketCount) / totalDays)
                    .toInt()
                    .coerceIn(0, bucketCount - 1)
                bucketIncomes[bucket] = bucketIncomes[bucket].add(amt)
            }
            for ((date, amt) in dailyExpense) {
                val dayIndex = ChronoUnit.DAYS.between(startDate, date).toInt()
                val bucket = ((dayIndex.toLong() * bucketCount) / totalDays)
                    .toInt()
                    .coerceIn(0, bucketCount - 1)
                bucketExpenses[bucket] = bucketExpenses[bucket].add(amt)
            }
        }

        val dayFormat = DateTimeFormatter.ofPattern("d", Locale.ENGLISH)
        val monthFormat = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)

        var runningNet = BigDecimal.ZERO
        val buckets = (0 until bucketCount).map { idx ->
            runningNet = runningNet.add(bucketIncomes[idx]).subtract(bucketExpenses[idx])
            val date = bucketDates[idx]
            val label = if (totalDays <= 35) date.format(dayFormat) else date.format(monthFormat)
            CashFlowDayBucket(
                index = idx,
                date = date,
                label = label,
                cumulativeNet = runningNet.toDouble(),
                dailyExpense = bucketExpenses[idx].toDouble(),
                hasIncome = bucketIncomes[idx] > BigDecimal.ZERO
            )
        }

        val axisLabels = buildAxisTicks(buckets, totalDays)

        val highestDayEntry = dailyExpense.entries.maxByOrNull { it.value }
        val highestAmount = highestDayEntry?.value?.toDouble() ?: 0.0
        val highestShare = if (highestDayEntry != null && totalExpenseBd > BigDecimal.ZERO) {
            highestDayEntry.value
                .divide(totalExpenseBd, 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal(100))
                .toDouble()
                .roundToInt()
                .coerceIn(0, 100)
        } else {
            0
        }

        val dailyAverage = if (totalDays > 0 && totalExpenseBd > BigDecimal.ZERO) {
            totalExpenseBd.divide(BigDecimal(totalDays), 2, RoundingMode.HALF_UP).toDouble()
        } else {
            0.0
        }

        val incomeDaysCount = dailyIncome.count { it.value > BigDecimal.ZERO }

        return CashFlowAnalytics(
            buckets = buckets,
            axisLabels = axisLabels,
            dailyAverageSpend = dailyAverage,
            highestSpendAmount = highestAmount,
            highestSpendDate = highestDayEntry?.key,
            highestSpendSharePercent = highestShare,
            incomeDaysCount = incomeDaysCount
        )
    }

    private fun buildAxisTicks(buckets: List<CashFlowDayBucket>, totalDays: Int): List<Pair<Int, String>> {
        if (buckets.isEmpty()) return emptyList()
        if (buckets.size == 1) return listOf(0 to buckets[0].label)
        if (buckets.size <= 7) {
            val weekdayFmt = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
            return buckets.mapIndexed { index, bucket -> index to bucket.date.format(weekdayFmt) }
        }
        val tickCount = 5
        val last = buckets.lastIndex
        val indices = (0 until tickCount).map { step ->
            ((step.toDouble() / (tickCount - 1)) * last).roundToInt().coerceIn(0, last)
        }.distinct()
        val shortDateFmt = DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH)
        return indices.map { idx ->
            val text = if (totalDays > 120) buckets[idx].date.format(shortDateFmt) else buckets[idx].label
            idx to text
        }
    }

    // =========================================================================
    // 3. Income to Spending Sankey Flow
    // =========================================================================

    fun calculateIncomeToSpendingFlow(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>
    ): IncomeToSpendingFlow {
        val settled = transactions.filter { it.status == TransactionStatus.SETTLED }
        val categoryMap = categories.associateBy { it.id }

        val incomeTotals = mutableMapOf<Long?, BigDecimal>()
        val expenseTotals = mutableMapOf<Long?, BigDecimal>()
        var totalIncomeBd = BigDecimal.ZERO
        var totalExpenseBd = BigDecimal.ZERO

        for (tx in settled) {
            val amt = safeBigDecimal(tx.amount)
            when (tx.type) {
                TransactionType.INCOME -> {
                    totalIncomeBd = totalIncomeBd.add(amt)
                    incomeTotals[tx.categoryId] =
                        (incomeTotals[tx.categoryId] ?: BigDecimal.ZERO).add(amt)
                }
                TransactionType.EXPENSE -> {
                    totalExpenseBd = totalExpenseBd.add(amt)
                    expenseTotals[tx.categoryId] =
                        (expenseTotals[tx.categoryId] ?: BigDecimal.ZERO).add(amt)
                }
                TransactionType.TRANSFER -> Unit
            }
        }

        val totalIncome = totalIncomeBd.toDouble()
        val totalExpense = totalExpenseBd.toDouble()
        val savedAmount = max(0.0, totalIncome - totalExpense)
        val deficitAmount = max(0.0, totalExpense - totalIncome)

        val incomeScaleBase = max(totalIncome, 0.0001)
        val incomeSources = incomeTotals.entries
            .sortedByDescending { it.value }
            .map { (catId, amtBd) ->
                val amt = amtBd.toDouble()
                val cat = catId?.let { categoryMap[it] }
                FlowNode(
                    categoryId = catId,
                    label = cat?.name ?: UNCATEGORIZED_LABEL,
                    amount = amt,
                    colorHex = cat?.colorHex ?: UNCATEGORIZED_COLOR_HEX,
                    fractionOfSource = if (totalIncome > 0) (amt / incomeScaleBase).toFloat().coerceIn(0f, 1f) else 0f
                )
            }

        val rightTotalBase = max(totalExpense + savedAmount, 0.0001)
        val expenseDestinations = buildList {
            expenseTotals.entries
                .sortedByDescending { it.value }
                .forEach { (catId, amtBd) ->
                    val amt = amtBd.toDouble()
                    val cat = catId?.let { categoryMap[it] }
                    add(
                        FlowNode(
                            categoryId = catId,
                            label = cat?.name ?: UNCATEGORIZED_LABEL,
                            amount = amt,
                            colorHex = cat?.colorHex ?: UNCATEGORIZED_COLOR_HEX,
                            fractionOfSource = (amt / rightTotalBase).toFloat().coerceIn(0f, 1f)
                        )
                    )
                }
            if (savedAmount > 0.005) {
                add(
                    FlowNode(
                        categoryId = -1L,
                        label = "Saved",
                        amount = savedAmount,
                        colorHex = SAVED_COLOR_HEX,
                        fractionOfSource = (savedAmount / rightTotalBase).toFloat().coerceIn(0f, 1f)
                    )
                )
            }
        }

        return IncomeToSpendingFlow(
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            savedAmount = savedAmount,
            deficitAmount = deficitAmount,
            incomeSources = incomeSources,
            expenseDestinations = expenseDestinations
        )
    }

    // =========================================================================
    // 4. Category Breakdown ("Where it went")
    // =========================================================================

    fun calculateCategoryBreakdown(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        mode: TransactionType = TransactionType.EXPENSE
    ): CategoryBreakdownResult {
        val targetType = if (mode == TransactionType.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
        val settled = transactions.filter {
            it.status == TransactionStatus.SETTLED && it.type == targetType
        }
        val categoryMap = categories.associateBy { it.id }

        val byCat = mutableMapOf<Long?, BigDecimal>()
        var totalBd = BigDecimal.ZERO

        for (tx in settled) {
            val amt = safeBigDecimal(tx.amount)
            totalBd = totalBd.add(amt)
            byCat[tx.categoryId] = (byCat[tx.categoryId] ?: BigDecimal.ZERO).add(amt)
        }

        val totalAmount = totalBd.toDouble()
        val slices = byCat.entries
            .sortedByDescending { it.value }
            .map { (catId, amtBd) ->
                val cat = catId?.let { categoryMap[it] }
                val amt = amtBd.toDouble()
                val pct = if (totalBd > BigDecimal.ZERO) {
                    amtBd.divide(totalBd, 6, RoundingMode.HALF_UP)
                        .multiply(BigDecimal(100))
                        .toDouble()
                        .roundToInt()
                        .coerceIn(0, 100)
                } else {
                    0
                }
                val fraction = if (totalAmount > 0.0) (amt / totalAmount).toFloat().coerceIn(0f, 1f) else 0f
                CategorySlice(
                    categoryId = catId,
                    name = cat?.name ?: UNCATEGORIZED_LABEL,
                    iconName = cat?.iconName ?: UNCATEGORIZED_ICON,
                    colorHex = cat?.colorHex ?: UNCATEGORIZED_COLOR_HEX,
                    amount = amt,
                    percentage = pct,
                    fraction = fraction
                )
            }

        return CategoryBreakdownResult(
            mode = targetType,
            totalAmount = totalAmount,
            categoryCount = slices.size,
            slices = slices
        )
    }

    // =========================================================================
    // 5. Spending Rhythm (Sun-Sat Calendar Heatmap)
    // =========================================================================

    fun calculateSpendingRhythm(
        transactions: List<TransactionEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): SpendingRhythmResult {
        val settledExpenses = transactions.filter {
            it.status == TransactionStatus.SETTLED && it.type == TransactionType.EXPENSE
        }

        val spendByDate = mutableMapOf<LocalDate, BigDecimal>()
        for (tx in settledExpenses) {
            val txDate = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate()
            spendByDate[txDate] = (spendByDate[txDate] ?: BigDecimal.ZERO).add(safeBigDecimal(tx.amount))
        }

        // Display calendar month containing the period's endDate (or most recent active month for All time).
        val targetDate = if (ChronoUnit.DAYS.between(startDate, endDate) > 35 && spendByDate.isNotEmpty()) {
            spendByDate.keys.maxOrNull() ?: endDate
        } else {
            endDate
        }
        val yearMonth = YearMonth.from(targetDate)
        val firstOfMonth = yearMonth.atDay(1)
        val daysInMonth = yearMonth.lengthOfMonth()

        // Sunday-first offset: Sun -> 0, Mon -> 1, ..., Sat -> 6
        val leadingEmpty = firstOfMonth.dayOfWeek.value % 7

        val monthDailyAmounts = (1..daysInMonth).map { day ->
            val date = yearMonth.atDay(day)
            spendByDate[date]?.toDouble() ?: 0.0
        }
        val maxDailySpend = monthDailyAmounts.maxOrNull() ?: 0.0

        val cells = mutableListOf<SpendingCalendarCell>()
        repeat(leadingEmpty) {
            cells.add(
                SpendingCalendarCell(
                    date = null,
                    dayOfMonth = null,
                    spentAmount = 0.0,
                    intensityTier = 0,
                    isInPeriod = false
                )
            )
        }

        var noSpendDays = 0
        for (day in 1..daysInMonth) {
            val date = yearMonth.atDay(day)
            val amt = monthDailyAmounts[day - 1]
            if (amt <= 0.0) {
                noSpendDays++
            }
            val tier = when {
                amt <= 0.0 || maxDailySpend <= 0.0 -> 0
                else -> {
                    val ratio = amt / maxDailySpend
                    when {
                        ratio > 0.75 -> 4
                        ratio > 0.50 -> 3
                        ratio > 0.25 -> 2
                        else -> 1
                    }
                }
            }
            cells.add(
                SpendingCalendarCell(
                    date = date,
                    dayOfMonth = day,
                    spentAmount = amt,
                    intensityTier = tier,
                    isInPeriod = !date.isBefore(startDate) && !date.isAfter(endDate)
                )
            )
        }

        while (cells.size % 7 != 0) {
            cells.add(
                SpendingCalendarCell(
                    date = null,
                    dayOfMonth = null,
                    spentAmount = 0.0,
                    intensityTier = 0,
                    isInPeriod = false
                )
            )
        }

        val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
        return SpendingRhythmResult(
            monthYearLabel = yearMonth.format(monthFormatter),
            cells = cells,
            noSpendDays = noSpendDays,
            maxDailySpend = maxDailySpend
        )
    }

    // =========================================================================
    // 6. When You Spend (Weekday Averages & Time of Day)
    // =========================================================================

    fun calculateTimeSpendingPatterns(
        transactions: List<TransactionEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TimeSpendingPatternsResult {
        val settledExpenses = transactions.filter {
            it.status == TransactionStatus.SETTLED && it.type == TransactionType.EXPENSE
        }

        val orderedDays = listOf(
            DayOfWeek.SUNDAY,
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY
        )

        val weekdayOccurrenceCount = mutableMapOf<DayOfWeek, Int>().apply {
            orderedDays.forEach { this[it] = 0 }
        }
        val effectiveStart = if (ChronoUnit.DAYS.between(startDate, endDate) > 3650 && settledExpenses.isNotEmpty()) {
            settledExpenses.minOf { Instant.ofEpochMilli(it.timestamp).atZone(zoneId).toLocalDate() }
        } else {
            startDate
        }
        var cursor = effectiveStart
        while (!cursor.isAfter(endDate)) {
            weekdayOccurrenceCount[cursor.dayOfWeek] = (weekdayOccurrenceCount[cursor.dayOfWeek] ?: 0) + 1
            cursor = cursor.plusDays(1)
        }

        val weekdayTotals = mutableMapOf<DayOfWeek, BigDecimal>()
        val timeBucketTotals = mutableMapOf<TimeOfDayBucket, BigDecimal>()
        var totalExpenseBd = BigDecimal.ZERO

        for (tx in settledExpenses) {
            val zdt = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId)
            val amt = safeBigDecimal(tx.amount)
            totalExpenseBd = totalExpenseBd.add(amt)
            weekdayTotals[zdt.dayOfWeek] = (weekdayTotals[zdt.dayOfWeek] ?: BigDecimal.ZERO).add(amt)

            val hour = zdt.hour
            val bucket = when (hour) {
                in 5..11 -> TimeOfDayBucket.MORNING
                in 12..16 -> TimeOfDayBucket.AFTERNOON
                in 17..20 -> TimeOfDayBucket.EVENING
                else -> TimeOfDayBucket.NIGHT
            }
            timeBucketTotals[bucket] = (timeBucketTotals[bucket] ?: BigDecimal.ZERO).add(amt)
        }

        val rawAverages = orderedDays.map { dow ->
            val totalBd = weekdayTotals[dow] ?: BigDecimal.ZERO
            val occ = (weekdayOccurrenceCount[dow] ?: 0).coerceAtLeast(1)
            val avg = totalBd.divide(BigDecimal(occ), 2, RoundingMode.HALF_UP).toDouble()
            Triple(dow, totalBd.toDouble(), avg)
        }

        val peakAvgValue = rawAverages.maxOfOrNull { it.third } ?: 0.0
        val weekdayAverages = rawAverages.map { (dow, total, avg) ->
            WeekdaySpendAverage(
                dayOfWeek = dow,
                shortLabel = dow.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                fullLabel = dow.getDisplayName(TextStyle.FULL, Locale.ENGLISH),
                averageSpend = avg,
                totalSpend = total,
                isPeak = peakAvgValue > 0.0 && avg >= peakAvgValue - 0.001
            )
        }
        val peakWeekday = weekdayAverages.firstOrNull { it.isPeak }

        val totalExpenseDouble = totalExpenseBd.toDouble()
        val rawSlices = TimeOfDayBucket.entries.map { bucket ->
            val amt = (timeBucketTotals[bucket] ?: BigDecimal.ZERO).toDouble()
            val pct = if (totalExpenseDouble > 0.0) {
                ((amt / totalExpenseDouble) * 100.0).roundToInt().coerceIn(0, 100)
            } else {
                0
            }
            val fraction = if (totalExpenseDouble > 0.0) {
                (amt / totalExpenseDouble).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }
            Triple(bucket, amt, Pair(pct, fraction))
        }
        val maxTimeAmount = rawSlices.maxOfOrNull { it.second } ?: 0.0
        val timeOfDaySlices = rawSlices.map { (bucket, amt, pctAndFrac) ->
            TimeOfDaySlice(
                bucket = bucket,
                amount = amt,
                percentage = pctAndFrac.first,
                fraction = pctAndFrac.second,
                isPeak = maxTimeAmount > 0.0 && amt >= maxTimeAmount - 0.001
            )
        }
        val peakTimeBucket = timeOfDaySlices.firstOrNull { it.isPeak }

        return TimeSpendingPatternsResult(
            weekdayAverages = weekdayAverages,
            peakWeekday = peakWeekday,
            timeOfDaySlices = timeOfDaySlices,
            peakTimeBucket = peakTimeBucket
        )
    }

    // =========================================================================
    // 7. What Changed (Period vs Prior Period Deltas)
    // =========================================================================

    fun calculatePeriodChanges(
        currentTransactions: List<TransactionEntity>,
        priorTransactions: List<TransactionEntity>?,
        priorLabel: String,
        categories: List<CategoryEntity>
    ): PeriodChangesResult {
        if (priorTransactions == null) {
            return PeriodChangesResult(
                hasComparison = false,
                priorLabel = priorLabel,
                totalCurrentSpend = 0.0,
                totalPriorSpend = 0.0,
                totalDeltaAmount = 0.0,
                totalDeltaPercent = null,
                deltas = emptyList(),
                newCategoryNames = emptyList(),
                topMoverName = null
            )
        }

        val categoryMap = categories.associateBy { it.id }

        val currentByCat = mutableMapOf<Long?, BigDecimal>()
        var currentTotalBd = BigDecimal.ZERO
        for (tx in currentTransactions) {
            if (tx.status != TransactionStatus.SETTLED || tx.type != TransactionType.EXPENSE) continue
            val amt = safeBigDecimal(tx.amount)
            currentTotalBd = currentTotalBd.add(amt)
            currentByCat[tx.categoryId] = (currentByCat[tx.categoryId] ?: BigDecimal.ZERO).add(amt)
        }

        val priorByCat = mutableMapOf<Long?, BigDecimal>()
        var priorTotalBd = BigDecimal.ZERO
        for (tx in priorTransactions) {
            if (tx.status != TransactionStatus.SETTLED || tx.type != TransactionType.EXPENSE) continue
            val amt = safeBigDecimal(tx.amount)
            priorTotalBd = priorTotalBd.add(amt)
            priorByCat[tx.categoryId] = (priorByCat[tx.categoryId] ?: BigDecimal.ZERO).add(amt)
        }

        val allCatIds = (currentByCat.keys + priorByCat.keys).toSet()
        val deltas = allCatIds.mapNotNull { catId ->
            val cur = (currentByCat[catId] ?: BigDecimal.ZERO).toDouble()
            val prev = (priorByCat[catId] ?: BigDecimal.ZERO).toDouble()
            val delta = cur - prev
            if (abs(delta) < 0.005 && cur <= 0.0) return@mapNotNull null
            val name = catId?.let { categoryMap[it]?.name } ?: UNCATEGORIZED_LABEL
            CategoryPeriodDelta(
                categoryId = catId,
                name = name,
                currentSpend = cur,
                priorSpend = prev,
                deltaAmount = delta,
                isNewInCurrent = prev <= 0.005 && cur > 0.005
            )
        }.sortedWith(
            compareByDescending<CategoryPeriodDelta> { abs(it.deltaAmount) }
                .thenByDescending { it.currentSpend }
        )

        val totalCur = currentTotalBd.toDouble()
        val totalPrev = priorTotalBd.toDouble()
        val totalDelta = totalCur - totalPrev
        val totalDeltaPercent = when {
            totalPrev > 0.005 -> (((totalDelta) / totalPrev) * 100.0).roundToInt()
            totalCur > 0.005 -> 100
            else -> null
        }

        val newCategories = deltas.filter { it.isNewInCurrent }.map { it.name }
        val topMoverName = deltas.maxByOrNull { abs(it.deltaAmount) }?.name

        return PeriodChangesResult(
            hasComparison = true,
            priorLabel = priorLabel,
            totalCurrentSpend = totalCur,
            totalPriorSpend = totalPrev,
            totalDeltaAmount = totalDelta,
            totalDeltaPercent = totalDeltaPercent,
            deltas = deltas,
            newCategoryNames = newCategories,
            topMoverName = topMoverName
        )
    }

    // =========================================================================
    // 8. Expense Patterns (Average, Small Expenses, Most Frequent, Largest 3)
    // =========================================================================

    fun calculateExpensePatterns(
        transactions: List<TransactionEntity>,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ExpensePatternsResult {
        val settledExpenses = transactions.filter {
            it.status == TransactionStatus.SETTLED && it.type == TransactionType.EXPENSE
        }
        if (settledExpenses.isEmpty()) {
            return ExpensePatternsResult(
                expenseCount = 0,
                averageEntry = 0.0,
                smallExpenseThreshold = SMALL_EXPENSE_THRESHOLD,
                smallExpenseCount = 0,
                smallExpenseTotal = 0.0,
                smallExpensePercentOfSpend = 0,
                mostFrequent = null,
                largestExpenses = emptyList()
            )
        }

        val accountMap = accounts.associateBy { it.id }
        val categoryMap = categories.associateBy { it.id }

        var totalBd = BigDecimal.ZERO
        var smallCount = 0
        var smallTotalBd = BigDecimal.ZERO

        data class FreqAcc(val displayTitle: String, var count: Int = 0, var total: BigDecimal = BigDecimal.ZERO)
        val freqMap = mutableMapOf<String, FreqAcc>()

        for (tx in settledExpenses) {
            val amtBd = safeBigDecimal(tx.amount)
            val amt = amtBd.toDouble()
            totalBd = totalBd.add(amtBd)
            if (amt < SMALL_EXPENSE_THRESHOLD) {
                smallCount++
                smallTotalBd = smallTotalBd.add(amtBd)
            }

            val rawTitle = tx.name?.trim()?.takeIf { it.isNotEmpty() }
                ?: tx.categoryId?.let { categoryMap[it]?.name }
                ?: UNCATEGORIZED_LABEL
            val key = rawTitle.lowercase(Locale.ENGLISH)
            val acc = freqMap.getOrPut(key) { FreqAcc(rawTitle) }
            acc.count++
            acc.total = acc.total.add(amtBd)
        }

        val count = settledExpenses.size
        val averageEntry = totalBd.divide(BigDecimal(count), 2, RoundingMode.HALF_UP).toDouble()
        val smallTotal = smallTotalBd.toDouble()
        val smallPercent = if (totalBd > BigDecimal.ZERO) {
            smallTotalBd.divide(totalBd, 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal(100))
                .toDouble()
                .roundToInt()
                .coerceIn(0, 100)
        } else {
            0
        }

        val topFreq = freqMap.values
            .sortedWith(compareByDescending<FreqAcc> { it.count }.thenByDescending { it.total })
            .firstOrNull()
        val mostFrequent = topFreq?.let {
            val avg = it.total.divide(BigDecimal(it.count), 2, RoundingMode.HALF_UP).toDouble()
            FrequentExpenseSummary(
                title = it.displayTitle,
                count = it.count,
                totalAmount = it.total.toDouble(),
                averageAmount = avg
            )
        }

        val largestExpenses = settledExpenses
            .sortedByDescending { safeAmount(it.amount) }
            .take(3)
            .map { tx ->
                val cat = tx.categoryId?.let { categoryMap[it] }
                val acct = accountMap[tx.accountId]
                val date = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate()
                val title = tx.name?.trim()?.takeIf { it.isNotEmpty() }
                    ?: cat?.name
                    ?: UNCATEGORIZED_LABEL
                LargestExpenseEntry(
                    transactionId = tx.id,
                    title = title,
                    categoryName = cat?.name ?: UNCATEGORIZED_LABEL,
                    iconName = cat?.iconName ?: UNCATEGORIZED_ICON,
                    colorHex = cat?.colorHex ?: UNCATEGORIZED_COLOR_HEX,
                    date = date,
                    accountName = acct?.name ?: "Account",
                    accountId = tx.accountId,
                    amount = safeAmount(tx.amount),
                    currency = acct?.currency ?: "INR"
                )
            }

        return ExpensePatternsResult(
            expenseCount = count,
            averageEntry = averageEntry,
            smallExpenseThreshold = SMALL_EXPENSE_THRESHOLD,
            smallExpenseCount = smallCount,
            smallExpenseTotal = smallTotal,
            smallExpensePercentOfSpend = smallPercent,
            mostFrequent = mostFrequent,
            largestExpenses = largestExpenses
        )
    }

    // =========================================================================
    // 9. Flow by Account (Inclusive of Transfers per Account + Transfer Summary)
    // =========================================================================

    fun calculateAccountFlows(
        transactions: List<TransactionEntity>,
        accounts: List<AccountEntity>
    ): AccountFlowsResult {
        val settled = transactions.filter { it.status == TransactionStatus.SETTLED }
        val inTotals = mutableMapOf<Long, BigDecimal>()
        val outTotals = mutableMapOf<Long, BigDecimal>()
        var transferCount = 0
        var transferSumBd = BigDecimal.ZERO

        for (tx in settled) {
            val amt = safeBigDecimal(tx.amount)
            when (tx.type) {
                TransactionType.INCOME -> {
                    inTotals[tx.accountId] = (inTotals[tx.accountId] ?: BigDecimal.ZERO).add(amt)
                }
                TransactionType.EXPENSE -> {
                    outTotals[tx.accountId] = (outTotals[tx.accountId] ?: BigDecimal.ZERO).add(amt)
                }
                TransactionType.TRANSFER -> {
                    transferCount++
                    transferSumBd = transferSumBd.add(amt)
                    outTotals[tx.accountId] = (outTotals[tx.accountId] ?: BigDecimal.ZERO).add(amt)
                    tx.toAccountId?.let { destId ->
                        inTotals[destId] = (inTotals[destId] ?: BigDecimal.ZERO).add(amt)
                    }
                }
            }
        }

        val summaries = accounts
            .sortedBy { it.displayOrder }
            .mapNotNull { acct ->
                val inAmt = (inTotals[acct.id] ?: BigDecimal.ZERO).toDouble()
                val outAmt = (outTotals[acct.id] ?: BigDecimal.ZERO).toDouble()
                if (inAmt <= 0.005 && outAmt <= 0.005) return@mapNotNull null
                AccountFlowSummary(
                    accountId = acct.id,
                    accountName = acct.name,
                    accountType = acct.type,
                    typeLabel = acct.subtypeLabel?.takeIf { it.isNotBlank() } ?: formatAccountType(acct.type),
                    currency = acct.currency,
                    iconKey = acct.iconKey,
                    colorArgb = acct.colorArgb,
                    inAmount = inAmt,
                    outAmount = outAmt,
                    netDelta = inAmt - outAmt
                )
            }

        return AccountFlowsResult(
            accounts = summaries,
            transferCount = transferCount,
            totalTransferred = transferSumBd.toDouble()
        )
    }

    private fun formatAccountType(type: AccountType): String = when (type) {
        AccountType.BANK -> "Bank"
        AccountType.CASH -> "Cash"
        AccountType.SAVINGS -> "Savings"
        AccountType.WALLET -> "Wallet"
        AccountType.CREDIT -> "Credit"
    }

    private fun safeAmount(amount: Double): Double {
        return if (amount.isFinite()) max(0.0, amount) else 0.0
    }

    private fun safeBigDecimal(amount: Double): BigDecimal {
        return BigDecimal.valueOf(safeAmount(amount))
    }
}
