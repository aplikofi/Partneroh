package com.personalvault.data.local.converter

import androidx.room.TypeConverter
import com.personalvault.data.local.model.AccountType
import com.personalvault.data.local.model.BudgetCadence
import com.personalvault.data.local.model.BudgetScope
import com.personalvault.data.local.model.DebtDirection
import com.personalvault.data.local.model.EvaluationType
import com.personalvault.data.local.model.FrequencyType
import com.personalvault.data.local.model.GoalType
import com.personalvault.data.local.model.LogStatus
import com.personalvault.data.local.model.OrderBy
import com.personalvault.data.local.model.PeriodUnit
import com.personalvault.data.local.model.PriorityLevel
import com.personalvault.data.local.model.RecurrenceIntervalUnit
import com.personalvault.data.local.model.SortBy
import com.personalvault.data.local.model.SortingMethod
import com.personalvault.data.local.model.StopwatchGoalType
import com.personalvault.data.local.model.TimerCompletionGoal
import com.personalvault.data.local.model.TransactionStatus
import com.personalvault.data.local.model.TransactionType

class Converters {

    @TypeConverter
    fun fromPriorityLevel(priority: PriorityLevel?): String? {
        return priority?.name
    }

    @TypeConverter
    fun toPriorityLevel(value: String?): PriorityLevel? {
        return value?.let {
            runCatching { PriorityLevel.valueOf(it) }.getOrDefault(PriorityLevel.DEFAULT)
        }
    }

    @TypeConverter
    fun fromFrequencyType(frequency: FrequencyType?): String? {
        return frequency?.name
    }

    @TypeConverter
    fun toFrequencyType(value: String?): FrequencyType? {
        return value?.let {
            runCatching { FrequencyType.valueOf(it) }.getOrDefault(FrequencyType.DAILY)
        }
    }

    @TypeConverter
    fun fromEvaluationType(evaluation: EvaluationType?): String? {
        return evaluation?.name
    }

    @TypeConverter
    fun toEvaluationType(value: String?): EvaluationType? {
        return value?.let {
            runCatching { EvaluationType.valueOf(it) }.getOrDefault(EvaluationType.YES_NO)
        }
    }

    @TypeConverter
    fun fromLogStatus(status: LogStatus?): String? {
        return status?.name
    }

    @TypeConverter
    fun toLogStatus(value: String?): LogStatus? {
        return value?.let {
            runCatching { LogStatus.valueOf(it) }.getOrNull()
        }
    }

    @TypeConverter
    fun fromGoalType(goal: GoalType?): String? {
        return goal?.name
    }

    @TypeConverter
    fun toGoalType(value: String?): GoalType? {
        return value?.let {
            runCatching { GoalType.valueOf(it) }.getOrNull()
        }
    }

    @TypeConverter
    fun fromPeriodUnit(unit: PeriodUnit?): String? {
        return unit?.name
    }

    @TypeConverter
    fun toPeriodUnit(value: String?): PeriodUnit? {
        return value?.let {
            runCatching { PeriodUnit.valueOf(it) }.getOrNull()
        }
    }

    @TypeConverter
    fun fromTimerCompletionGoal(goal: TimerCompletionGoal?): String? {
        return goal?.name
    }

    @TypeConverter
    fun toTimerCompletionGoal(value: String?): TimerCompletionGoal? {
        return value?.let {
            runCatching { TimerCompletionGoal.valueOf(it) }.getOrNull()
        }
    }

    @TypeConverter
    fun fromStopwatchGoalType(type: StopwatchGoalType?): String? {
        return type?.name
    }

    @TypeConverter
    fun toStopwatchGoalType(value: String?): StopwatchGoalType? {
        return value?.let {
            runCatching { StopwatchGoalType.valueOf(it) }.getOrNull()
        }
    }

    @TypeConverter
    fun fromSortingMethod(method: SortingMethod?): String? {
        return method?.name
    }

    @TypeConverter
    fun toSortingMethod(value: String?): SortingMethod? {
        return value?.let {
            runCatching { SortingMethod.valueOf(it) }.getOrDefault(SortingMethod.GLOBAL)
        }
    }

    @TypeConverter
    fun fromSortBy(sortBy: SortBy?): String? {
        return sortBy?.name
    }

    @TypeConverter
    fun toSortBy(value: String?): SortBy? {
        return value?.let {
            runCatching { SortBy.valueOf(it) }.getOrDefault(SortBy.TIME)
        }
    }

    @TypeConverter
    fun fromOrderBy(orderBy: OrderBy?): String? {
        return orderBy?.name
    }

    @TypeConverter
    fun toOrderBy(value: String?): OrderBy? {
        return value?.let {
            runCatching { OrderBy.valueOf(it) }.getOrDefault(OrderBy.ASCENDING)
        }
    }

    @TypeConverter
    fun fromAccountType(type: AccountType?): String? {
        return type?.name
    }

    @TypeConverter
    fun toAccountType(value: String?): AccountType? {
        return value?.let {
            runCatching { AccountType.valueOf(it) }.getOrDefault(AccountType.BANK)
        }
    }

    @TypeConverter
    fun fromTransactionType(type: TransactionType?): String? {
        return type?.name
    }

    @TypeConverter
    fun toTransactionType(value: String?): TransactionType? {
        return value?.let {
            runCatching { TransactionType.valueOf(it) }.getOrDefault(TransactionType.EXPENSE)
        }
    }

    @TypeConverter
    fun fromTransactionStatus(status: TransactionStatus?): String? {
        return status?.name
    }

    @TypeConverter
    fun toTransactionStatus(value: String?): TransactionStatus? {
        return value?.let {
            runCatching { TransactionStatus.valueOf(it) }.getOrDefault(TransactionStatus.SETTLED)
        }
    }

    @TypeConverter
    fun fromLongList(values: List<Long>?): String {
        if (values.isNullOrEmpty()) return ""
        return values.joinToString(",")
    }

    @TypeConverter
    fun toLongList(raw: String?): List<Long> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.trim().toLongOrNull() }
    }

    @TypeConverter
    fun fromBudgetScope(scope: BudgetScope?): String? = scope?.name

    @TypeConverter
    fun toBudgetScope(value: String?): BudgetScope? {
        return value?.let {
            runCatching { BudgetScope.valueOf(it) }.getOrDefault(BudgetScope.ONE_CATEGORY)
        }
    }

    @TypeConverter
    fun fromBudgetCadence(cadence: BudgetCadence?): String? = cadence?.name

    @TypeConverter
    fun toBudgetCadence(value: String?): BudgetCadence? {
        return value?.let {
            runCatching { BudgetCadence.valueOf(it) }.getOrDefault(BudgetCadence.MONTHLY)
        }
    }

    @TypeConverter
    fun fromDebtDirection(direction: DebtDirection?): String? = direction?.name

    @TypeConverter
    fun toDebtDirection(value: String?): DebtDirection? {
        return value?.let {
            runCatching { DebtDirection.valueOf(it) }.getOrDefault(DebtDirection.LENT)
        }
    }

    @TypeConverter
    fun fromRecurrenceIntervalUnit(unit: RecurrenceIntervalUnit?): String? = unit?.name

    @TypeConverter
    fun toRecurrenceIntervalUnit(value: String?): RecurrenceIntervalUnit? {
        return value?.let {
            runCatching { RecurrenceIntervalUnit.valueOf(it) }.getOrNull()
        }
    }
}

