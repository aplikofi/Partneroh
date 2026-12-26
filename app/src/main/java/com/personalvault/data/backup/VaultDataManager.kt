package com.personalvault.data.backup

import android.content.Context
import androidx.room.withTransaction
import com.personalvault.data.alarm.scheduler.AlarmScheduler
import com.personalvault.data.local.AppDatabase
import com.personalvault.data.local.AppMetadataEntity
import com.personalvault.data.local.alarm.AlarmEntity
import com.personalvault.data.local.alarm.toDomain
import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.data.local.entity.BudgetEntity
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.local.entity.DebtLoanEntity
import com.personalvault.data.local.entity.HabitDailyNoteEntity
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.entity.HabitLogEntity
import com.personalvault.data.local.entity.OverviewCardConfigEntity
import com.personalvault.data.local.entity.OverviewCardKey
import com.personalvault.data.local.entity.SortPreferencesEntity
import com.personalvault.data.local.entity.TagEntity
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.entity.TransactionTagCrossRef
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
import com.personalvault.data.local.pomodoro.PomodoroTimerEntity
import com.personalvault.data.preferences.AppPreferencesRepository
import com.personalvault.domain.alarm.model.ChallengeDifficulty
import com.personalvault.domain.alarm.model.ChallengeType
import com.personalvault.util.BillReminderScheduler
import com.personalvault.util.RecurringExpenseScheduler
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class VaultDataManager(
    private val database: AppDatabase,
    private val preferencesRepository: AppPreferencesRepository,
    private val alarmScheduler: AlarmScheduler? = null
) {
    private val dao = database.vaultBackupDao()

    suspend fun exportTransactionsCsv(context: Context): File = withContext(Dispatchers.IO) {
        val accountsById = dao.getAllAccounts().associateBy { it.id }
        val categoriesById = dao.getAllCategories().associateBy { it.id }
        val transactions = dao.getAllTransactions().sortedByDescending { it.timestamp }
        val zone = ZoneId.systemDefault()
        val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US)

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = "personal_vault_transactions_${LocalDate.now(zone).format(dateFmt)}.csv"
        val outFile = File(exportsDir, fileName)

        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("Date,Time,Type,Status,Account,ToAccount,Category,Amount,Currency,Title,Note,ExcludedFromBudget,Recurring,RecurrenceInterval")

        for (tx in transactions) {
            val zdt = Instant.ofEpochMilli(tx.timestamp).atZone(zone)
            val fromAccount = accountsById[tx.accountId]
            val toAccount = tx.toAccountId?.let { accountsById[it] }
            val category = tx.categoryId?.let { categoriesById[it] }
            val currency = fromAccount?.currency ?: preferencesRepository.preferences.value.currencyCode
            val recurrenceLabel = if (
                tx.isRecurring &&
                tx.recurrenceIntervalValue != null &&
                tx.recurrenceIntervalUnit != null
            ) {
                tx.recurrenceIntervalUnit.formatValue(tx.recurrenceIntervalValue)
            } else {
                ""
            }

            val fields = listOf(
                zdt.toLocalDate().format(dateFmt),
                zdt.toLocalTime().format(timeFmt),
                tx.type.name,
                tx.status.name,
                fromAccount?.name.orEmpty(),
                toAccount?.name.orEmpty(),
                category?.name.orEmpty(),
                String.format(Locale.US, "%.2f", tx.amount),
                currency,
                tx.name.orEmpty(),
                tx.note.orEmpty(),
                tx.isExcludedFromBudget.toString(),
                tx.isRecurring.toString(),
                recurrenceLabel
            )
            sb.appendLine(fields.joinToString(",") { csvEscape(it) })
        }

        outFile.writeText(sb.toString(), Charsets.UTF_8)
        outFile
    }

    suspend fun exportFullBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject().apply {
            put("app", "PersonalVault")
            put("schemaVersion", 18)
            put("exportedAtMillis", System.currentTimeMillis())
            put("preferences", preferencesRepository.exportToJson())
            put("categories", JSONArray().apply {
                dao.getAllCategories().forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("iconName", c.iconName)
                        put("colorHex", c.colorHex)
                        put("isDefault", c.isDefault)
                        put("orderIndex", c.orderIndex)
                    })
                }
            })
            put("habits", JSONArray().apply {
                dao.getAllHabits().forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("isPeriodicTask", h.isPeriodicTask)
                        put("isArchived", h.isArchived)
                        put("name", h.name)
                        put("category", h.category)
                        put("startDate", h.startDate)
                        putNullable("endDate", h.endDate)
                        put("priority", h.priority.name)
                        put("frequency", h.frequency.name)
                        putNullable("frequencyNValue", h.frequencyNValue)
                        putNullable("frequencyDaysMask", h.frequencyDaysMask)
                        putNullable("periodDaysCount", h.periodDaysCount)
                        putNullable("periodUnit", h.periodUnit?.name)
                        putNullable("specificDaysOfYearJson", h.specificDaysOfYearJson)
                        put("evaluationType", h.evaluationType.name)
                        putNullable("targetNumericValue", h.targetNumericValue)
                        putNullable("targetUnit", h.targetUnit)
                        putNullable("goalType", h.goalType?.name)
                        putNullable("timerDurationMinutes", h.timerDurationMinutes)
                        putNullable("timerCompletionGoal", h.timerCompletionGoal?.name)
                        putNullable("timerCustomGoalMinutes", h.timerCustomGoalMinutes)
                        putNullable("stopwatchGoalType", h.stopwatchGoalType?.name)
                        putNullable("stopwatchTargetValue", h.stopwatchTargetValue)
                        putNullable("checklistItemsJson", h.checklistItemsJson)
                        putNullable("weeklyGoal", h.weeklyGoal)
                        putNullable("monthlyGoal", h.monthlyGoal)
                        putNullable("yearlyGoal", h.yearlyGoal)
                        putNullable("allTimeGoal", h.allTimeGoal)
                        putNullable("description", h.description)
                        put("notesEnabled", h.notesEnabled)
                        put("reminderEnabled", h.reminderEnabled)
                        putNullable("reminderHour", h.reminderHour)
                        putNullable("reminderMinute", h.reminderMinute)
                        put("reminderType", h.reminderType)
                        put("reminderSound", h.reminderSound)
                        put("reminderVibration", h.reminderVibration)
                        put("manualOrderIndex", h.manualOrderIndex)
                        put("createdAt", h.createdAt)
                    })
                }
            })
            put("habitLogs", JSONArray().apply {
                dao.getAllHabitLogs().forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id)
                        put("habitId", l.habitId)
                        put("dateTimestamp", l.dateTimestamp)
                        put("status", l.status.name)
                        putNullable("valueLogged", l.valueLogged)
                        putNullable("noteText", l.noteText)
                        putNullable("completedChecklistItemIdsJson", l.completedChecklistItemIdsJson)
                    })
                }
            })
            put("habitDailyNotes", JSONArray().apply {
                dao.getAllHabitDailyNotes().forEach { n ->
                    put(JSONObject().apply {
                        put("id", n.id)
                        put("habitId", n.habitId)
                        put("dateMillis", n.dateMillis)
                        put("note", n.note)
                        put("updatedAt", n.updatedAt)
                    })
                }
            })
            put("tasks", JSONArray().apply {
                dao.getAllTasks().forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("name", t.name)
                        put("category", t.category)
                        put("startDate", t.startDate)
                        putNullable("dueDate", t.dueDate)
                        put("priority", t.priority.name)
                        put("isCompleted", t.isCompleted)
                        put("evaluationType", t.evaluationType.name)
                        putNullable("targetNumericValue", t.targetNumericValue)
                        putNullable("targetUnit", t.targetUnit)
                        putNullable("goalType", t.goalType?.name)
                        putNullable("timerDurationMinutes", t.timerDurationMinutes)
                        putNullable("timerCompletionGoal", t.timerCompletionGoal?.name)
                        putNullable("timerCustomGoalMinutes", t.timerCustomGoalMinutes)
                        putNullable("stopwatchGoalType", t.stopwatchGoalType?.name)
                        putNullable("stopwatchTargetValue", t.stopwatchTargetValue)
                        putNullable("checklistItemsJson", t.checklistItemsJson)
                        put("loggedValue", t.loggedValue)
                        putNullable("completedDateTimestamp", t.completedDateTimestamp)
                        putNullable("description", t.description)
                        put("notesEnabled", t.notesEnabled)
                        put("reminderEnabled", t.reminderEnabled)
                        putNullable("reminderHour", t.reminderHour)
                        putNullable("reminderMinute", t.reminderMinute)
                        put("reminderType", t.reminderType)
                        put("reminderSound", t.reminderSound)
                        put("reminderVibration", t.reminderVibration)
                        putNullable("reminderTimesJson", t.reminderTimesJson)
                        put("manualOrderIndex", t.manualOrderIndex)
                        put("createdAt", t.createdAt)
                    })
                }
            })
            put("sortPreferences", JSONArray().apply {
                dao.getAllSortPreferences().forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("sortingMethod", s.sortingMethod.name)
                        put("sortBy", s.sortBy.name)
                        put("orderBy", s.orderBy.name)
                    })
                }
            })
            put("accounts", JSONArray().apply {
                dao.getAllAccounts().forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("name", a.name)
                        put("type", a.type.name)
                        put("currency", a.currency)
                        put("initialBalance", a.initialBalance)
                        put("isIncludedInTotal", a.isIncludedInTotal)
                        put("isFavorite", a.isFavorite)
                        put("iconKey", a.iconKey)
                        put("colorArgb", a.colorArgb)
                        put("displayOrder", a.displayOrder)
                        put("openedAt", a.openedAt)
                        putNullable("note", a.note)
                        putNullable("subtypeLabel", a.subtypeLabel)
                    })
                }
            })
            put("transactions", JSONArray().apply {
                dao.getAllTransactions().forEach { tx ->
                    put(JSONObject().apply {
                        put("id", tx.id)
                        put("accountId", tx.accountId)
                        putNullable("toAccountId", tx.toAccountId)
                        putNullable("categoryId", tx.categoryId)
                        put("amount", tx.amount)
                        put("type", tx.type.name)
                        put("timestamp", tx.timestamp)
                        putNullable("note", tx.note)
                        put("status", tx.status.name)
                        put("isExcludedFromBudget", tx.isExcludedFromBudget)
                        putNullable("name", tx.name)
                        putNullable("receiptUri", tx.receiptUri)
                        put("isRecurring", tx.isRecurring)
                        put("tagIds", JSONArray(tx.tagIds))
                        putNullable("recurrenceIntervalValue", tx.recurrenceIntervalValue)
                        putNullable("recurrenceIntervalUnit", tx.recurrenceIntervalUnit?.name)
                        putNullable("recurrenceAnchorTimestamp", tx.recurrenceAnchorTimestamp)
                        putNullable("nextRecurrenceTriggerAt", tx.nextRecurrenceTriggerAt)
                        putNullable("parentRecurringTransactionId", tx.parentRecurringTransactionId)
                    })
                }
            })
            put("tags", JSONArray().apply {
                dao.getAllTags().forEach { tag ->
                    put(JSONObject().apply {
                        put("id", tag.id)
                        put("name", tag.name)
                        put("colorArgb", tag.colorArgb)
                    })
                }
            })
            put("transactionTagCrossRefs", JSONArray().apply {
                dao.getAllTransactionTagCrossRefs().forEach { ref ->
                    put(JSONObject().apply {
                        put("transactionId", ref.transactionId)
                        put("tagId", ref.tagId)
                    })
                }
            })
            put("budgets", JSONArray().apply {
                dao.getAllBudgets().forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("name", b.name)
                        put("scope", b.scope.name)
                        put("categoryIds", JSONArray(b.categoryIds))
                        put("limitAmount", b.limitAmount)
                        put("cadence", b.cadence.name)
                        put("startDate", b.startDate)
                        putNullable("endDate", b.endDate)
                        put("rolloverEnabled", b.rolloverEnabled)
                        putNullable("note", b.note)
                    })
                }
            })
            put("debts", JSONArray().apply {
                dao.getAllDebts().forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("direction", d.direction.name)
                        put("personName", d.personName)
                        put("principalAmount", d.principalAmount)
                        put("repaidAmount", d.repaidAmount)
                        putNullable("accountId", d.accountId)
                        put("createdAt", d.createdAt)
                        putNullable("dueDate", d.dueDate)
                        putNullable("note", d.note)
                        put("isSettled", d.isSettled)
                    })
                }
            })
            put("overviewCardConfigs", JSONArray().apply {
                dao.getAllOverviewCardConfigs().forEach { cfg ->
                    put(JSONObject().apply {
                        put("cardKey", cfg.cardKey)
                        put("isVisible", cfg.isVisible)
                        put("sortOrder", cfg.sortOrder)
                    })
                }
            })
            put("appMetadata", JSONArray().apply {
                dao.getAllAppMetadata().forEach { meta ->
                    put(JSONObject().apply {
                        put("key", meta.key)
                        put("value", meta.value)
                    })
                }
            })
            put("alarms", JSONArray().apply {
                dao.getAllAlarms().forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("hour", a.hour)
                        put("minute", a.minute)
                        put("daysOfWeekMask", a.daysOfWeekMask)
                        put("label", a.label)
                        put("isEnabled", a.isEnabled)
                        putNullable("ringtoneUri", a.ringtoneUri)
                        put("vibrate", a.vibrate)
                        put("challengeType", a.challengeType)
                        put("challengeDifficulty", a.challengeDifficulty)
                        put("challengeCount", a.challengeCount)
                        put("wakeUpCheckDelayMinutes", a.wakeUpCheckDelayMinutes)
                        put("wakeUpCheckTimeoutSeconds", a.wakeUpCheckTimeoutSeconds)
                        putNullable("linkedHabitId", a.linkedHabitId)
                    })
                }
            })
            put("pomodoroTimers", JSONArray().apply {
                dao.getAllPomodoroTimers().forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("durationSeconds", p.durationSeconds)
                        putNullable("soundUri", p.soundUri)
                        put("vibrate", p.vibrate)
                        putNullable("linkedHabitId", p.linkedHabitId)
                        put("sortOrder", p.sortOrder)
                    })
                }
            })
        }
        root.toString(2)
    }

    suspend fun restoreFullBackupJson(context: Context, jsonString: String) = withContext(Dispatchers.IO) {
        val root = JSONObject(jsonString)
        if (root.optString("app") != "PersonalVault") {
            throw IllegalArgumentException("Not a valid Personal Vault backup file")
        }

        val categories = parseArray(root.optJSONArray("categories")) { o ->
            CategoryEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                iconName = o.getString("iconName"),
                colorHex = o.getLong("colorHex"),
                isDefault = o.optBoolean("isDefault", false),
                orderIndex = o.optInt("orderIndex", 0)
            )
        }
        val habits = parseArray(root.optJSONArray("habits")) { o ->
            HabitEntity(
                id = o.getLong("id"),
                isPeriodicTask = o.optBoolean("isPeriodicTask", false),
                isArchived = o.optBoolean("isArchived", false),
                name = o.getString("name"),
                category = o.optString("category", "Other"),
                startDate = o.getLong("startDate"),
                endDate = o.optNullableLong("endDate"),
                priority = enumValueOrDefault(o.optString("priority"), PriorityLevel.DEFAULT),
                frequency = enumValueOrDefault(o.optString("frequency"), FrequencyType.DAILY),
                frequencyNValue = o.optNullableInt("frequencyNValue"),
                frequencyDaysMask = o.optNullableString("frequencyDaysMask"),
                periodDaysCount = o.optNullableInt("periodDaysCount"),
                periodUnit = o.optNullableString("periodUnit")?.let { enumValueOrNull<PeriodUnit>(it) },
                specificDaysOfYearJson = o.optNullableString("specificDaysOfYearJson"),
                evaluationType = enumValueOrDefault(o.optString("evaluationType"), EvaluationType.YES_NO),
                targetNumericValue = o.optNullableDouble("targetNumericValue"),
                targetUnit = o.optNullableString("targetUnit"),
                goalType = o.optNullableString("goalType")?.let { enumValueOrNull<GoalType>(it) },
                timerDurationMinutes = o.optNullableInt("timerDurationMinutes"),
                timerCompletionGoal = o.optNullableString("timerCompletionGoal")?.let { enumValueOrNull<TimerCompletionGoal>(it) },
                timerCustomGoalMinutes = o.optNullableInt("timerCustomGoalMinutes"),
                stopwatchGoalType = o.optNullableString("stopwatchGoalType")?.let { enumValueOrNull<StopwatchGoalType>(it) },
                stopwatchTargetValue = o.optNullableDouble("stopwatchTargetValue"),
                checklistItemsJson = o.optNullableString("checklistItemsJson"),
                weeklyGoal = o.optNullableDouble("weeklyGoal"),
                monthlyGoal = o.optNullableDouble("monthlyGoal"),
                yearlyGoal = o.optNullableDouble("yearlyGoal"),
                allTimeGoal = o.optNullableDouble("allTimeGoal"),
                description = o.optNullableString("description"),
                notesEnabled = o.optBoolean("notesEnabled", false),
                reminderEnabled = o.optBoolean("reminderEnabled", false),
                reminderHour = o.optNullableInt("reminderHour"),
                reminderMinute = o.optNullableInt("reminderMinute"),
                reminderType = o.optString("reminderType", "Notification"),
                reminderSound = o.optBoolean("reminderSound", true),
                reminderVibration = o.optBoolean("reminderVibration", true),
                manualOrderIndex = o.optInt("manualOrderIndex", 0),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
        val habitLogs = parseArray(root.optJSONArray("habitLogs")) { o ->
            HabitLogEntity(
                id = o.getLong("id"),
                habitId = o.getLong("habitId"),
                dateTimestamp = o.getLong("dateTimestamp"),
                status = enumValueOrDefault(o.optString("status"), LogStatus.COMPLETED),
                valueLogged = o.optNullableDouble("valueLogged"),
                noteText = o.optNullableString("noteText"),
                completedChecklistItemIdsJson = o.optNullableString("completedChecklistItemIdsJson")
            )
        }
        val habitDailyNotes = parseArray(root.optJSONArray("habitDailyNotes")) { o ->
            HabitDailyNoteEntity(
                id = o.getLong("id"),
                habitId = o.getLong("habitId"),
                dateMillis = o.getLong("dateMillis"),
                note = o.getString("note"),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        val tasks = parseArray(root.optJSONArray("tasks")) { o ->
            TaskEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                category = o.optString("category", "Other"),
                startDate = o.getLong("startDate"),
                dueDate = o.optNullableLong("dueDate"),
                priority = enumValueOrDefault(o.optString("priority"), PriorityLevel.DEFAULT),
                isCompleted = o.optBoolean("isCompleted", false),
                evaluationType = enumValueOrDefault(o.optString("evaluationType"), EvaluationType.YES_NO),
                targetNumericValue = o.optNullableDouble("targetNumericValue"),
                targetUnit = o.optNullableString("targetUnit"),
                goalType = o.optNullableString("goalType")?.let { enumValueOrNull<GoalType>(it) },
                timerDurationMinutes = o.optNullableInt("timerDurationMinutes"),
                timerCompletionGoal = o.optNullableString("timerCompletionGoal")?.let { enumValueOrNull<TimerCompletionGoal>(it) },
                timerCustomGoalMinutes = o.optNullableInt("timerCustomGoalMinutes"),
                stopwatchGoalType = o.optNullableString("stopwatchGoalType")?.let { enumValueOrNull<StopwatchGoalType>(it) },
                stopwatchTargetValue = o.optNullableDouble("stopwatchTargetValue"),
                checklistItemsJson = o.optNullableString("checklistItemsJson"),
                loggedValue = o.optDouble("loggedValue", 0.0),
                completedDateTimestamp = o.optNullableLong("completedDateTimestamp"),
                description = o.optNullableString("description"),
                notesEnabled = o.optBoolean("notesEnabled", false),
                reminderEnabled = o.optBoolean("reminderEnabled", false),
                reminderHour = o.optNullableInt("reminderHour"),
                reminderMinute = o.optNullableInt("reminderMinute"),
                reminderType = o.optString("reminderType", "Notification"),
                reminderSound = o.optBoolean("reminderSound", true),
                reminderVibration = o.optBoolean("reminderVibration", true),
                reminderTimesJson = o.optNullableString("reminderTimesJson"),
                manualOrderIndex = o.optInt("manualOrderIndex", 0),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
        val sortPrefs = parseArray(root.optJSONArray("sortPreferences")) { o ->
            SortPreferencesEntity(
                id = o.getInt("id"),
                sortingMethod = enumValueOrDefault(o.optString("sortingMethod"), SortingMethod.GLOBAL),
                sortBy = enumValueOrDefault(o.optString("sortBy"), SortBy.TIME),
                orderBy = enumValueOrDefault(o.optString("orderBy"), OrderBy.ASCENDING)
            )
        }
        val accounts = parseArray(root.optJSONArray("accounts")) { o ->
            AccountEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                type = enumValueOrDefault(o.optString("type"), AccountType.BANK),
                currency = o.optString("currency", "INR"),
                initialBalance = o.optDouble("initialBalance", 0.0),
                isIncludedInTotal = o.optBoolean("isIncludedInTotal", true),
                isFavorite = o.optBoolean("isFavorite", false),
                iconKey = o.optString("iconKey", "wallet"),
                colorArgb = o.optInt("colorArgb", 0xFF32D7C0.toInt()),
                displayOrder = o.optInt("displayOrder", 0),
                openedAt = o.optLong("openedAt", System.currentTimeMillis()),
                note = o.optNullableString("note"),
                subtypeLabel = o.optNullableString("subtypeLabel")
            )
        }
        val transactions = parseArray(root.optJSONArray("transactions")) { o ->
            TransactionEntity(
                id = o.getLong("id"),
                accountId = o.getLong("accountId"),
                toAccountId = o.optNullableLong("toAccountId"),
                categoryId = o.optNullableLong("categoryId"),
                amount = o.getDouble("amount"),
                type = enumValueOrDefault(o.optString("type"), TransactionType.EXPENSE),
                timestamp = o.getLong("timestamp"),
                note = o.optNullableString("note"),
                status = enumValueOrDefault(o.optString("status"), TransactionStatus.SETTLED),
                isExcludedFromBudget = o.optBoolean("isExcludedFromBudget", false),
                name = o.optNullableString("name"),
                receiptUri = o.optNullableString("receiptUri"),
                isRecurring = o.optBoolean("isRecurring", false),
                tagIds = o.optLongList("tagIds"),
                recurrenceIntervalValue = o.optNullableInt("recurrenceIntervalValue"),
                recurrenceIntervalUnit = o.optNullableString("recurrenceIntervalUnit")
                    ?.let { enumValueOrNull<RecurrenceIntervalUnit>(it) },
                recurrenceAnchorTimestamp = o.optNullableLong("recurrenceAnchorTimestamp"),
                nextRecurrenceTriggerAt = o.optNullableLong("nextRecurrenceTriggerAt"),
                parentRecurringTransactionId = o.optNullableLong("parentRecurringTransactionId")
            )
        }
        val tags = parseArray(root.optJSONArray("tags")) { o ->
            TagEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                colorArgb = o.getInt("colorArgb")
            )
        }
        val tagRefs = parseArray(root.optJSONArray("transactionTagCrossRefs")) { o ->
            TransactionTagCrossRef(
                transactionId = o.getLong("transactionId"),
                tagId = o.getLong("tagId")
            )
        }
        val budgets = parseArray(root.optJSONArray("budgets")) { o ->
            BudgetEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                scope = enumValueOrDefault(o.optString("scope"), BudgetScope.ONE_CATEGORY),
                categoryIds = o.optLongList("categoryIds"),
                limitAmount = o.getDouble("limitAmount"),
                cadence = enumValueOrDefault(o.optString("cadence"), BudgetCadence.MONTHLY),
                startDate = o.getLong("startDate"),
                endDate = o.optNullableLong("endDate"),
                rolloverEnabled = o.optBoolean("rolloverEnabled", false),
                note = o.optNullableString("note")
            )
        }
        val debts = parseArray(root.optJSONArray("debts")) { o ->
            DebtLoanEntity(
                id = o.getLong("id"),
                direction = enumValueOrDefault(o.optString("direction"), DebtDirection.LENT),
                personName = o.getString("personName"),
                principalAmount = o.getDouble("principalAmount"),
                repaidAmount = o.optDouble("repaidAmount", 0.0),
                accountId = o.optNullableLong("accountId"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                dueDate = o.optNullableLong("dueDate"),
                note = o.optNullableString("note"),
                isSettled = o.optBoolean("isSettled", false)
            )
        }
        val cardConfigs = parseArray(root.optJSONArray("overviewCardConfigs")) { o ->
            OverviewCardConfigEntity(
                cardKey = o.getString("cardKey"),
                isVisible = o.optBoolean("isVisible", true),
                sortOrder = o.optInt("sortOrder", 0)
            )
        }
        val metadata = parseArray(root.optJSONArray("appMetadata")) { o ->
            AppMetadataEntity(
                key = o.getString("key"),
                value = o.getString("value")
            )
        }
        val alarms = parseArray(root.optJSONArray("alarms")) { o ->
            AlarmEntity(
                id = o.getLong("id"),
                hour = o.getInt("hour"),
                minute = o.getInt("minute"),
                daysOfWeekMask = o.optInt("daysOfWeekMask", 0),
                label = o.optString("label", ""),
                isEnabled = o.optBoolean("isEnabled", true),
                ringtoneUri = o.optNullableString("ringtoneUri"),
                vibrate = o.optBoolean("vibrate", true),
                challengeType = o.optString("challengeType", ChallengeType.MATH.name),
                challengeDifficulty = o.optString("challengeDifficulty", ChallengeDifficulty.MEDIUM.name),
                challengeCount = o.optInt("challengeCount", 2),
                wakeUpCheckDelayMinutes = o.optInt("wakeUpCheckDelayMinutes", 5),
                wakeUpCheckTimeoutSeconds = o.optInt("wakeUpCheckTimeoutSeconds", 60),
                linkedHabitId = o.optNullableLong("linkedHabitId")
            )
        }
        val pomodoroTimers = parseArray(root.optJSONArray("pomodoroTimers")) { o ->
            PomodoroTimerEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                durationSeconds = o.getInt("durationSeconds"),
                soundUri = o.optNullableString("soundUri"),
                vibrate = o.optBoolean("vibrate", true),
                linkedHabitId = o.optNullableLong("linkedHabitId"),
                sortOrder = o.optInt("sortOrder", 0)
            )
        }

        val existingHabits = dao.getAllHabits()
        val existingTasks = dao.getAllTasks()
        val existingAlarms = dao.getAllAlarms()
        val existingTransactions = dao.getAllTransactions()
        existingHabits.forEach { ReminderScheduler.cancelReminder(context, it.id, isHabit = true) }
        existingTasks.forEach { ReminderScheduler.cancelReminder(context, it.id, isHabit = false) }
        existingAlarms.forEach { alarmScheduler?.cancelAlarm(it.id) }
        existingTransactions.filter { it.isRecurring }.forEach {
            RecurringExpenseScheduler.cancelTrigger(context, it.id)
        }

        database.withTransaction {
            dao.deleteAllTransactionTags()
            dao.deleteAllTransactions()
            dao.deleteAllBudgets()
            dao.deleteAllDebts()
            dao.deleteAllTags()
            dao.deleteAllAccounts()
            dao.deleteAllOverviewCardConfigs()
            dao.deleteAllHabitLogs()
            dao.deleteAllHabitDailyNotes()
            dao.deleteAllHabits()
            dao.deleteAllTasks()
            dao.deleteAllSortPreferences()
            dao.deleteAllCategories()
            dao.deleteAllAppMetadata()
            dao.deleteAllAlarms()
            dao.deleteAllPomodoroTimers()

            if (categories.isNotEmpty()) dao.insertCategories(categories)
            if (habits.isNotEmpty()) dao.insertHabits(habits)
            if (habitLogs.isNotEmpty()) dao.insertHabitLogs(habitLogs)
            if (habitDailyNotes.isNotEmpty()) dao.insertHabitDailyNotes(habitDailyNotes)
            if (tasks.isNotEmpty()) dao.insertTasks(tasks)
            if (sortPrefs.isNotEmpty()) dao.insertSortPreferences(sortPrefs)
            if (accounts.isNotEmpty()) dao.insertAccounts(accounts)
            if (tags.isNotEmpty()) dao.insertTags(tags)
            if (transactions.isNotEmpty()) dao.insertTransactions(transactions)
            if (tagRefs.isNotEmpty()) dao.insertTransactionTagCrossRefs(tagRefs)
            if (budgets.isNotEmpty()) dao.insertBudgets(budgets)
            if (debts.isNotEmpty()) dao.insertDebts(debts)
            if (cardConfigs.isNotEmpty()) {
                dao.insertOverviewCardConfigs(cardConfigs)
            } else {
                dao.insertOverviewCardConfigs(OverviewCardKey.defaultConfigs())
            }
            if (metadata.isNotEmpty()) dao.insertAppMetadata(metadata)
            if (alarms.isNotEmpty()) dao.insertAlarms(alarms)
            if (pomodoroTimers.isNotEmpty()) dao.insertPomodoroTimers(pomodoroTimers)
        }

        alarms.filter { it.isEnabled }.forEach { alarmScheduler?.scheduleAlarm(it.toDomain()) }
        habits.filter { !it.isArchived && it.reminderEnabled && it.reminderHour != null && it.reminderMinute != null }
            .forEach { habit ->
                ReminderScheduler.scheduleReminder(
                    context = context,
                    id = habit.id,
                    isHabit = true,
                    title = habit.name,
                    hour = habit.reminderHour!!,
                    minute = habit.reminderMinute!!,
                    reminderType = habit.reminderType,
                    sound = habit.reminderSound,
                    vibration = habit.reminderVibration
                )
            }
        tasks.filter { !it.isCompleted && it.reminderEnabled }
            .forEach { task ->
                ReminderScheduler.scheduleTaskReminders(context, task)
            }
        RecurringExpenseScheduler.rescheduleAll(context, transactions)

        root.optJSONObject("preferences")?.let { prefObj ->
            preferencesRepository.importFromJson(prefObj)
        }
    }

    suspend fun clearMoneyData(context: Context? = null) = withContext(Dispatchers.IO) {
        if (context != null) {
            dao.getAllTransactions()
                .filter { it.isRecurring }
                .forEach { RecurringExpenseScheduler.cancelTrigger(context, it.id) }
        }
        database.withTransaction {
            dao.deleteAllTransactionTags()
            dao.deleteAllTransactions()
            dao.deleteAllBudgets()
            dao.deleteAllDebts()
            dao.deleteAllTags()
            dao.deleteAllAccounts()
            dao.deleteAllOverviewCardConfigs()
            dao.insertOverviewCardConfigs(OverviewCardKey.defaultConfigs())
        }
    }

    suspend fun clearHabitsData(context: Context) = withContext(Dispatchers.IO) {
        val habits = dao.getAllHabits()
        val tasks = dao.getAllTasks()
        habits.forEach { ReminderScheduler.cancelReminder(context, it.id, isHabit = true) }
        tasks.forEach { ReminderScheduler.cancelReminder(context, it.id, isHabit = false) }
        database.withTransaction {
            dao.deleteAllHabitLogs()
            dao.deleteAllHabitDailyNotes()
            dao.deleteAllHabits()
            dao.deleteAllTasks()
        }
    }

    suspend fun resetEverything(context: Context) = withContext(Dispatchers.IO) {
        val habits = dao.getAllHabits()
        val tasks = dao.getAllTasks()
        val existingAlarms = dao.getAllAlarms()
        val existingTransactions = dao.getAllTransactions()
        habits.forEach { ReminderScheduler.cancelReminder(context, it.id, isHabit = true) }
        tasks.forEach { ReminderScheduler.cancelReminder(context, it.id, isHabit = false) }
        existingAlarms.forEach { alarmScheduler?.cancelAlarm(it.id) }
        existingTransactions.filter { it.isRecurring }.forEach {
            RecurringExpenseScheduler.cancelTrigger(context, it.id)
        }
        BillReminderScheduler.cancel(context)

        database.withTransaction {
            dao.deleteAllTransactionTags()
            dao.deleteAllTransactions()
            dao.deleteAllBudgets()
            dao.deleteAllDebts()
            dao.deleteAllTags()
            dao.deleteAllAccounts()
            dao.deleteAllOverviewCardConfigs()
            dao.insertOverviewCardConfigs(OverviewCardKey.defaultConfigs())
            dao.deleteAllHabitLogs()
            dao.deleteAllHabitDailyNotes()
            dao.deleteAllHabits()
            dao.deleteAllTasks()
            dao.deleteAllSortPreferences()
            dao.deleteAllAppMetadata()
            dao.deleteAllAlarms()
            dao.deleteAllPomodoroTimers()
        }
        preferencesRepository.resetAllPreferences()
    }

    private fun csvEscape(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return if (escaped.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"$escaped\""
        } else {
            escaped
        }
    }

    private fun JSONObject.putNullable(key: String, value: Any?) {
        put(key, value ?: JSONObject.NULL)
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key)
    }

    private fun JSONObject.optNullableLong(key: String): Long? {
        if (!has(key) || isNull(key)) return null
        return optLong(key)
    }

    private fun JSONObject.optNullableInt(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        return optInt(key)
    }

    private fun JSONObject.optNullableDouble(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val v = optDouble(key, Double.NaN)
        return if (v.isFinite()) v else null
    }

    private fun JSONObject.optLongList(key: String): List<Long> {
        val arr = optJSONArray(key) ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                add(arr.optLong(i))
            }
        }
    }

    private inline fun <T> parseArray(arr: JSONArray?, mapper: (JSONObject) -> T): List<T> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                add(mapper(arr.getJSONObject(i)))
            }
        }
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String, fallback: T): T {
        return enumValueOrNull<T>(raw) ?: fallback
    }

    private inline fun <reified T : Enum<T>> enumValueOrNull(raw: String): T? {
        return runCatching { enumValueOf<T>(raw) }.getOrNull()
    }
}

