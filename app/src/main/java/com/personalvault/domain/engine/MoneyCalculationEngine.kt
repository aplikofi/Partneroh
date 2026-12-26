package com.personalvault.domain.engine

import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.data.local.entity.BudgetEntity
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.local.entity.DebtLoanEntity
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.model.BudgetCadence
import com.personalvault.data.local.model.BudgetScope
import com.personalvault.data.local.model.DebtDirection
import com.personalvault.data.local.model.TransactionStatus
import com.personalvault.data.local.model.TransactionType
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

data class NetWorthSummary(
    val totalAssets: Double,
    val totalLiabilities: Double,
    val netWorth: Double
)

enum class BudgetStatus {
    ACTIVE,
    UPCOMING,
    ENDED
}

data class BudgetCycleProgress(
    val budget: BudgetEntity,
    val status: BudgetStatus,
    val cycleStartDate: LocalDate,
    val cycleEndDate: LocalDate,
    val baseLimit: Double,
    val rolloverCarryOver: Double,
    val effectiveLimit: Double,
    val spentAmount: Double,
    val remainingAmount: Double,
    val percentageUsed: Int,
    val progressFraction: Float,
    val isOverBudget: Boolean
)

data class SmartBudgetSuggestion(
    val categoryId: Long,
    val categoryName: String,
    val iconName: String,
    val colorHex: Long,
    val monthlyAverage: Double
)

data class DateRange(
    val startEpoch: Long,
    val endEpoch: Long
)

data class BalanceDataPoint(
    val timestamp: Long,
    val date: LocalDate,
    val balance: Double,
    val openingBalance: Double,
    val closingBalance: Double,
    val dailyNetChange: Double,
    val periodMin: Double,
    val periodMax: Double,
    val periodOpening: Double,
    val periodClosing: Double
)

data class MonthlyPaceSummary(
    val currentSpent: Double,
    val previousPeriodSpent: Double,
    val dailyAverageSpend: Double,
    val projectedTotal: Double,
    val deltaAmount: Double,
    val percentageChange: Double,
    val currentDeltaPercentage: Double,
    val isOverPace: Boolean,
    val daysElapsed: Int,
    val totalDaysInMonth: Int
)

data class MonthlyCashFlowBar(
    val yearMonth: YearMonth,
    val monthLabel: String,
    val fullMonthLabel: String,
    val totalIn: Double,
    val totalOut: Double,
    val netDelta: Double
)

/**
 * Pure Kotlin financial calculation engine for Money Management.
 * Contains zero Android framework dependencies for deterministic unit testing.
 */
object MoneyCalculationEngine {

    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
    private val fullMonthFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)

    /**
     * Calculates the current settled balance for each provided account.
     */
    fun calculateAccountBalances(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>
    ): Map<Long, Double> {
        return computeBalancesInternal(accounts, transactions)
            .mapValues { (_, decimal) -> decimal.toDouble() }
    }

    /**
     * Calculates the current settled balance for a single account.
     */
    fun calculateAccountBalance(
        account: AccountEntity,
        transactions: List<TransactionEntity>
    ): Double {
        return computeBalancesInternal(listOf(account), transactions)[account.id]?.toDouble()
            ?: safeSignedDecimal(account.initialBalance).toDouble()
    }

    /**
     * Sums initial balances + settled incomes - settled expenses (and net transfers across the boundary)
     * for all accounts where [AccountEntity.isIncludedInTotal] is true.
     */
    fun calculateTotalBalance(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>
    ): Double {
        if (accounts.isEmpty()) return 0.0
        val balances = computeBalancesInternal(accounts, transactions)
        var total = BigDecimal.ZERO
        for (account in accounts) {
            if (account.isIncludedInTotal) {
                total = total.add(balances[account.id] ?: BigDecimal.ZERO)
            }
        }
        return total.toDouble()
    }

    /**
     * Computes portfolio assets (positive owned balances), liabilities (owed / negative credit or overdrawn balances),
     * and net worth (assets - liabilities) across all accounts.
     */
    @JvmOverloads
    fun calculateNetWorth(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        debts: List<DebtLoanEntity> = emptyList()
    ): NetWorthSummary {
        if (accounts.isEmpty() && debts.isEmpty()) {
            return NetWorthSummary(
                totalAssets = 0.0,
                totalLiabilities = 0.0,
                netWorth = 0.0
            )
        }

        val balances = computeBalancesInternal(accounts, transactions)
        var assets = BigDecimal.ZERO
        var liabilities = BigDecimal.ZERO

        for (account in accounts) {
            val balance = balances[account.id] ?: BigDecimal.ZERO
            if (balance >= BigDecimal.ZERO) {
                assets = assets.add(balance)
            } else {
                liabilities = liabilities.add(balance.abs())
            }
        }

        for (debt in debts) {
            if (debt.isSettled) continue
            val principal = safeNonNegativeDecimal(debt.principalAmount)
            val repaid = safeNonNegativeDecimal(debt.repaidAmount)
            val remaining = principal.subtract(repaid).max(BigDecimal.ZERO)
            if (remaining <= BigDecimal.ZERO) continue

            when (debt.direction) {
                DebtDirection.LENT -> assets = assets.add(remaining)
                DebtDirection.BORROWED -> liabilities = liabilities.add(remaining)
            }
        }

        val netWorth = assets.subtract(liabilities)
        return NetWorthSummary(
            totalAssets = assets.toDouble(),
            totalLiabilities = liabilities.toDouble(),
            netWorth = netWorth.toDouble()
        )
    }

    /**
     * Generates day-by-day running balance points for a step-line chart over [period].
     *
     * When [targetAccountId] is null (overview/portfolio mode), internal transfers net to zero.
     * When [targetAccountId] is specified, incoming/outgoing transfers for that account update its balance.
     */
    fun generateStepLinePoints(
        openingBalance: Double,
        transactions: List<TransactionEntity>,
        period: DateRange,
        targetAccountId: Long? = null,
        includedAccountIds: Set<Long>? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<BalanceDataPoint> {
        if (period.startEpoch > period.endEpoch) return emptyList()

        val startDate = Instant.ofEpochMilli(period.startEpoch).atZone(zoneId).toLocalDate()
        val endDate = Instant.ofEpochMilli(period.endEpoch).atZone(zoneId).toLocalDate()
        if (endDate.isBefore(startDate)) return emptyList()

        val dailyDeltas = mutableMapOf<LocalDate, BigDecimal>()
        for (tx in transactions) {
            if (tx.status != TransactionStatus.SETTLED) continue
            if (tx.timestamp < period.startEpoch || tx.timestamp > period.endEpoch) continue

            val delta = signedDeltaForStepLine(tx, targetAccountId, includedAccountIds)
            if (delta.compareTo(BigDecimal.ZERO) == 0) continue

            val txDate = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate()
            dailyDeltas[txDate] = (dailyDeltas[txDate] ?: BigDecimal.ZERO).add(delta)
        }

        val safeOpening = safeSignedDecimal(openingBalance)
        var runningBalance = safeOpening
        val rawPoints = mutableListOf<DailyPointRaw>()

        var cursorDate = startDate
        while (!cursorDate.isAfter(endDate)) {
            val dayOpening = runningBalance
            val dayDelta = dailyDeltas[cursorDate] ?: BigDecimal.ZERO
            val dayClosing = dayOpening.add(dayDelta)
            runningBalance = dayClosing

            val dayEpoch = cursorDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
            rawPoints.add(
                DailyPointRaw(
                    timestamp = dayEpoch,
                    date = cursorDate,
                    opening = dayOpening,
                    closing = dayClosing,
                    delta = dayDelta
                )
            )
            cursorDate = cursorDate.plusDays(1)
        }

        if (rawPoints.isEmpty()) return emptyList()

        var minVal = rawPoints.first().closing
        var maxVal = rawPoints.first().closing
        for (point in rawPoints) {
            if (point.closing < minVal) minVal = point.closing
            if (point.closing > maxVal) maxVal = point.closing
        }

        val periodOpening = safeOpening.toDouble()
        val periodClosing = rawPoints.last().closing.toDouble()
        val periodMin = minVal.toDouble()
        val periodMax = maxVal.toDouble()

        return rawPoints.map { point ->
            val closingDouble = point.closing.toDouble()
            BalanceDataPoint(
                timestamp = point.timestamp,
                date = point.date,
                balance = closingDouble,
                openingBalance = point.opening.toDouble(),
                closingBalance = closingDouble,
                dailyNetChange = point.delta.toDouble(),
                periodMin = periodMin,
                periodMax = periodMax,
                periodOpening = periodOpening,
                periodClosing = periodClosing
            )
        }
    }

    /**
     * Calculates monthly spending pace, end-of-month run-rate projection, and percentage delta vs previous period.
     */
    fun calculateMonthlyPace(
        currentSpent: Double,
        previousPeriodSpent: Double,
        daysElapsed: Int,
        totalDaysInMonth: Int
    ): MonthlyPaceSummary {
        val safeCurrent = safeNonNegativeDecimal(currentSpent)
        val safePrevious = safeNonNegativeDecimal(previousPeriodSpent)
        val safeTotalDays = totalDaysInMonth.coerceAtLeast(1)
        val safeElapsedDays = daysElapsed.coerceIn(0, safeTotalDays)

        val dailyAverage = if (safeElapsedDays > 0) {
            safeCurrent.divide(BigDecimal(safeElapsedDays), 6, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO
        }

        val projected = if (safeElapsedDays > 0) {
            dailyAverage.multiply(BigDecimal(safeTotalDays))
        } else {
            safeCurrent
        }

        val deltaAmount = projected.subtract(safePrevious)
        val projectedDeltaPercentage = percentageDelta(projected, safePrevious)
        val currentDeltaPercentage = percentageDelta(safeCurrent, safePrevious)

        return MonthlyPaceSummary(
            currentSpent = safeCurrent.toDouble(),
            previousPeriodSpent = safePrevious.toDouble(),
            dailyAverageSpend = dailyAverage.setScale(2, RoundingMode.HALF_UP).toDouble(),
            projectedTotal = projected.setScale(2, RoundingMode.HALF_UP).toDouble(),
            deltaAmount = deltaAmount.setScale(2, RoundingMode.HALF_UP).toDouble(),
            percentageChange = projectedDeltaPercentage,
            currentDeltaPercentage = currentDeltaPercentage,
            isOverPace = safePrevious > BigDecimal.ZERO && projected > safePrevious,
            daysElapsed = safeElapsedDays,
            totalDaysInMonth = safeTotalDays
        )
    }

    /**
     * Calculates monthly cash flow bars (total in, total out, net delta) for [monthsBack] calendar months
     * ending at [referenceMonth], ordered chronologically from oldest to newest.
     *
     * Internal transfers are excluded from cash flow totals so inflows/outflows are not double-counted.
     */
    fun calculateCashFlow(
        transactions: List<TransactionEntity>,
        monthsBack: Int = 6,
        zoneId: ZoneId = ZoneId.systemDefault(),
        referenceMonth: YearMonth = YearMonth.now(zoneId)
    ): List<MonthlyCashFlowBar> {
        if (monthsBack <= 0) return emptyList()

        val startMonth = referenceMonth.minusMonths((monthsBack - 1).toLong())
        val monthBuckets = LinkedHashMap<YearMonth, Pair<BigDecimal, BigDecimal>>(monthsBack)
        var cursor = startMonth
        while (!cursor.isAfter(referenceMonth)) {
            monthBuckets[cursor] = BigDecimal.ZERO to BigDecimal.ZERO
            cursor = cursor.plusMonths(1)
        }

        for (tx in transactions) {
            if (tx.status != TransactionStatus.SETTLED) continue
            if (tx.type == TransactionType.TRANSFER) continue

            val txMonth = YearMonth.from(
                Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate()
            )
            val currentTotals = monthBuckets[txMonth] ?: continue
            val amount = safeNonNegativeDecimal(tx.amount)

            monthBuckets[txMonth] = when (tx.type) {
                TransactionType.INCOME -> currentTotals.first.add(amount) to currentTotals.second
                TransactionType.EXPENSE -> currentTotals.first to currentTotals.second.add(amount)
                TransactionType.TRANSFER -> currentTotals
            }
        }

        return monthBuckets.entries.map { (month, totals) ->
            val totalIn = totals.first
            val totalOut = totals.second
            val netDelta = totalIn.subtract(totalOut)
            MonthlyCashFlowBar(
                yearMonth = month,
                monthLabel = month.format(shortMonthFormatter),
                fullMonthLabel = month.format(fullMonthFormatter),
                totalIn = totalIn.toDouble(),
                totalOut = totalOut.toDouble(),
                netDelta = netDelta.toDouble()
            )
        }
    }

    private fun computeBalancesInternal(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>
    ): Map<Long, BigDecimal> {
        val balances = HashMap<Long, BigDecimal>(accounts.size)
        for (account in accounts) {
            balances[account.id] = safeSignedDecimal(account.initialBalance)
        }

        for (tx in transactions) {
            if (tx.status != TransactionStatus.SETTLED) continue
            val amount = safeNonNegativeDecimal(tx.amount)
            if (amount.compareTo(BigDecimal.ZERO) == 0) continue

            when (tx.type) {
                TransactionType.INCOME -> {
                    balances[tx.accountId]?.let { current ->
                        balances[tx.accountId] = current.add(amount)
                    }
                }
                TransactionType.EXPENSE -> {
                    balances[tx.accountId]?.let { current ->
                        balances[tx.accountId] = current.subtract(amount)
                    }
                }
                TransactionType.TRANSFER -> {
                    if (tx.accountId == tx.toAccountId) continue
                    balances[tx.accountId]?.let { current ->
                        balances[tx.accountId] = current.subtract(amount)
                    }
                    val destinationId = tx.toAccountId
                    if (destinationId != null) {
                        balances[destinationId]?.let { destCurrent ->
                            balances[destinationId] = destCurrent.add(amount)
                        }
                    }
                }
            }
        }

        return balances
    }

    private fun signedDeltaForStepLine(
        tx: TransactionEntity,
        targetAccountId: Long?,
        includedAccountIds: Set<Long>?
    ): BigDecimal {
        val amount = safeNonNegativeDecimal(tx.amount)
        if (amount.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO

        if (targetAccountId != null) {
            return when (tx.type) {
                TransactionType.INCOME -> if (tx.accountId == targetAccountId) amount else BigDecimal.ZERO
                TransactionType.EXPENSE -> if (tx.accountId == targetAccountId) amount.negate() else BigDecimal.ZERO
                TransactionType.TRANSFER -> {
                    val outgoing = tx.accountId == targetAccountId && tx.toAccountId != targetAccountId
                    val incoming = tx.toAccountId == targetAccountId && tx.accountId != targetAccountId
                    when {
                        outgoing -> amount.negate()
                        incoming -> amount
                        else -> BigDecimal.ZERO
                    }
                }
            }
        }

        if (includedAccountIds != null) {
            return when (tx.type) {
                TransactionType.INCOME -> if (tx.accountId in includedAccountIds) amount else BigDecimal.ZERO
                TransactionType.EXPENSE -> if (tx.accountId in includedAccountIds) amount.negate() else BigDecimal.ZERO
                TransactionType.TRANSFER -> {
                    val fromIncluded = tx.accountId in includedAccountIds
                    val toIncluded = tx.toAccountId != null && tx.toAccountId in includedAccountIds
                    when {
                        fromIncluded && !toIncluded -> amount.negate()
                        !fromIncluded && toIncluded -> amount
                        else -> BigDecimal.ZERO
                    }
                }
            }
        }

        return when (tx.type) {
            TransactionType.INCOME -> amount
            TransactionType.EXPENSE -> amount.negate()
            TransactionType.TRANSFER -> BigDecimal.ZERO
        }
    }

    // =========================================================================
    // Budgets & Smart Average Engine
    // =========================================================================

    @JvmOverloads
    fun calculateBudgetProgress(
        budget: BudgetEntity,
        transactions: List<TransactionEntity>,
        referenceDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): BudgetCycleProgress {
        val startLocal = Instant.ofEpochMilli(budget.startDate).atZone(zoneId).toLocalDate()
        val endLocal = budget.endDate?.let { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
        val baseLimitBd = safeNonNegativeDecimal(budget.limitAmount)
        val baseLimit = baseLimitBd.toDouble()

        val status = when {
            referenceDate.isBefore(startLocal) -> BudgetStatus.UPCOMING
            endLocal != null && referenceDate.isAfter(endLocal) -> BudgetStatus.ENDED
            else -> BudgetStatus.ACTIVE
        }

        val targetDate = when (status) {
            BudgetStatus.UPCOMING -> startLocal
            BudgetStatus.ENDED -> endLocal ?: referenceDate
            BudgetStatus.ACTIVE -> referenceDate
        }

        val cycles = buildBudgetCyclesUpTo(
            startDate = startLocal,
            endDateCap = endLocal,
            targetDate = targetDate,
            cadence = budget.cadence
        )
        val activeBounds = cycles.last()
        val priorCycles = if (cycles.size > 1) cycles.dropLast(1) else emptyList()

        val matchingExpenses = transactions.filter { tx ->
            tx.status == TransactionStatus.SETTLED &&
                tx.type == TransactionType.EXPENSE &&
                !tx.isExcludedFromBudget &&
                matchesBudgetScope(budget, tx.categoryId)
        }

        fun sumSpendInDates(from: LocalDate, to: LocalDate): BigDecimal {
            val fromEpoch = from.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val toEpoch = to.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
            var sum = BigDecimal.ZERO
            for (tx in matchingExpenses) {
                if (tx.timestamp in fromEpoch..toEpoch) {
                    sum = sum.add(safeNonNegativeDecimal(tx.amount))
                }
            }
            return sum
        }

        var carryOverBd = BigDecimal.ZERO
        if (budget.rolloverEnabled && status != BudgetStatus.UPCOMING) {
            for (cycle in priorCycles) {
                val spentInCycle = sumSpendInDates(cycle.first, cycle.second)
                carryOverBd = baseLimitBd.add(carryOverBd).subtract(spentInCycle)
            }
        }

        val spentBd = if (status == BudgetStatus.UPCOMING) {
            BigDecimal.ZERO
        } else {
            sumSpendInDates(activeBounds.first, activeBounds.second)
        }

        val effectiveLimitBd = baseLimitBd.add(carryOverBd).max(BigDecimal.ZERO)
        val remainingBd = effectiveLimitBd.subtract(spentBd)

        val effectiveLimit = effectiveLimitBd.toDouble()
        val spent = spentBd.toDouble()
        val remaining = remainingBd.toDouble()

        val pctUsed = when {
            effectiveLimitBd > BigDecimal.ZERO -> {
                spentBd.multiply(BigDecimal(100))
                    .divide(effectiveLimitBd, 0, RoundingMode.HALF_UP)
                    .toInt()
                    .coerceAtLeast(0)
            }
            spentBd > BigDecimal.ZERO -> 100
            else -> 0
        }

        val fraction = when {
            effectiveLimit > 0.0 -> (spent / effectiveLimit).toFloat().coerceAtLeast(0f)
            spent > 0.0 -> 1.0f
            else -> 0f
        }

        return BudgetCycleProgress(
            budget = budget,
            status = status,
            cycleStartDate = activeBounds.first,
            cycleEndDate = activeBounds.second,
            baseLimit = baseLimit,
            rolloverCarryOver = carryOverBd.toDouble(),
            effectiveLimit = effectiveLimit,
            spentAmount = spent,
            remainingAmount = remaining,
            percentageUsed = pctUsed,
            progressFraction = fraction,
            isOverBudget = spentBd > effectiveLimitBd
        )
    }

    @JvmOverloads
    fun calculateThreeMonthCategoryAverage(
        categoryId: Long?,
        transactions: List<TransactionEntity>,
        referenceDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Double {
        val windowStartEpoch = referenceDate.minusMonths(3)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
        val windowEndEpoch = referenceDate.plusDays(1)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli() - 1L

        var sum = BigDecimal.ZERO
        for (tx in transactions) {
            if (tx.status != TransactionStatus.SETTLED) continue
            if (tx.type != TransactionType.EXPENSE) continue
            if (tx.isExcludedFromBudget) continue
            if (tx.timestamp !in windowStartEpoch..windowEndEpoch) continue
            if (categoryId != null && tx.categoryId != categoryId) continue
            sum = sum.add(safeNonNegativeDecimal(tx.amount))
        }
        if (sum <= BigDecimal.ZERO) return 0.0
        return sum.divide(BigDecimal(3), 2, RoundingMode.HALF_UP).toDouble()
    }

    @JvmOverloads
    fun findBiggestUnbudgetedCategorySuggestion(
        budgets: List<BudgetEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        referenceDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): SmartBudgetSuggestion? {
        val nonEndedBudgets = budgets.filter { budget ->
            val endLocal = budget.endDate?.let { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
            endLocal == null || !referenceDate.isAfter(endLocal)
        }
        if (nonEndedBudgets.any { it.scope == BudgetScope.ALL_EXPENSES }) {
            return null
        }

        val coveredCategoryIds = nonEndedBudgets
            .flatMap { it.categoryIds }
            .toSet()

        val windowStartEpoch = referenceDate.minusMonths(3)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
        val windowEndEpoch = referenceDate.plusDays(1)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli() - 1L

        val spendByCat = mutableMapOf<Long, BigDecimal>()
        for (tx in transactions) {
            if (tx.status != TransactionStatus.SETTLED) continue
            if (tx.type != TransactionType.EXPENSE) continue
            if (tx.isExcludedFromBudget) continue
            val catId = tx.categoryId ?: continue
            if (catId in coveredCategoryIds) continue
            if (tx.timestamp !in windowStartEpoch..windowEndEpoch) continue
            spendByCat[catId] = (spendByCat[catId] ?: BigDecimal.ZERO)
                .add(safeNonNegativeDecimal(tx.amount))
        }

        val topEntry = spendByCat.entries.maxByOrNull { it.value } ?: return null
        if (topEntry.value <= BigDecimal.ZERO) return null
        val category = categories.firstOrNull { it.id == topEntry.key } ?: return null
        val avg = topEntry.value.divide(BigDecimal(3), 2, RoundingMode.HALF_UP).toDouble()

        return SmartBudgetSuggestion(
            categoryId = category.id,
            categoryName = category.name,
            iconName = category.iconName,
            colorHex = category.colorHex,
            monthlyAverage = avg
        )
    }

    private fun matchesBudgetScope(budget: BudgetEntity, txCategoryId: Long?): Boolean {
        return when (budget.scope) {
            BudgetScope.ALL_EXPENSES -> true
            BudgetScope.ONE_CATEGORY,
            BudgetScope.SEVERAL_CATEGORIES -> txCategoryId != null && txCategoryId in budget.categoryIds
        }
    }

    private fun buildBudgetCyclesUpTo(
        startDate: LocalDate,
        endDateCap: LocalDate?,
        targetDate: LocalDate,
        cadence: BudgetCadence
    ): List<Pair<LocalDate, LocalDate>> {
        val result = mutableListOf<Pair<LocalDate, LocalDate>>()
        var cycleStart = startDate
        var safety = 0
        while (safety < 500) {
            safety++
            val rawEnd = when (cadence) {
                BudgetCadence.WEEKLY -> cycleStart.plusWeeks(1).minusDays(1)
                BudgetCadence.MONTHLY -> cycleStart.plusMonths(1).minusDays(1)
                BudgetCadence.YEARLY -> cycleStart.plusYears(1).minusDays(1)
            }
            val cappedEnd = if (endDateCap != null && rawEnd.isAfter(endDateCap)) endDateCap else rawEnd
            result.add(cycleStart to cappedEnd)

            if (!targetDate.isAfter(cappedEnd)) {
                break
            }
            val nextStart = when (cadence) {
                BudgetCadence.WEEKLY -> cycleStart.plusWeeks(1)
                BudgetCadence.MONTHLY -> cycleStart.plusMonths(1)
                BudgetCadence.YEARLY -> cycleStart.plusYears(1)
            }
            if (endDateCap != null && nextStart.isAfter(endDateCap)) {
                break
            }
            cycleStart = nextStart
        }
        return result
    }

    private fun safeAmount(value: Double): Double {
        return if (value.isFinite()) max(0.0, value) else 0.0
    }

    private fun percentageDelta(current: BigDecimal, baseline: BigDecimal): Double {
        if (baseline <= BigDecimal.ZERO) return 0.0
        val diff = current.subtract(baseline)
        val pct = diff.multiply(BigDecimal(100)).divide(baseline, 2, RoundingMode.HALF_UP)
        val result = pct.toDouble()
        return if (abs(result) == 0.0) 0.0 else result
    }

    private fun safeSignedDecimal(value: Double): BigDecimal {
        return if (value.isFinite()) BigDecimal.valueOf(value) else BigDecimal.ZERO
    }

    private fun safeNonNegativeDecimal(value: Double): BigDecimal {
        return if (value.isFinite() && value > 0.0) BigDecimal.valueOf(value) else BigDecimal.ZERO
    }

    private data class DailyPointRaw(
        val timestamp: Long,
        val date: LocalDate,
        val opening: BigDecimal,
        val closing: BigDecimal,
        val delta: BigDecimal
    )
}
