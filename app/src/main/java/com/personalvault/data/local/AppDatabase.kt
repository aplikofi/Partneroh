package com.personalvault.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.personalvault.data.local.alarm.AlarmDao
import com.personalvault.data.local.alarm.AlarmEntity
import com.personalvault.data.local.converter.Converters
import com.personalvault.data.local.pomodoro.PomodoroDao
import com.personalvault.data.local.pomodoro.PomodoroTimerEntity
import com.personalvault.data.local.dao.AccountDao
import com.personalvault.data.local.dao.BudgetDao
import com.personalvault.data.local.dao.CategoryDao
import com.personalvault.data.local.dao.DebtDao
import com.personalvault.data.local.dao.HabitDao
import com.personalvault.data.local.dao.HabitDailyNoteDao
import com.personalvault.data.local.dao.HabitLogDao
import com.personalvault.data.local.dao.OverviewCardConfigDao
import com.personalvault.data.local.dao.SortPreferencesDao
import com.personalvault.data.local.dao.TagDao
import com.personalvault.data.local.dao.TaskDao
import com.personalvault.data.local.dao.TransactionDao
import com.personalvault.data.local.dao.VaultBackupDao
import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.data.local.entity.BudgetEntity
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.local.entity.DebtLoanEntity
import com.personalvault.data.local.entity.HabitDailyNoteEntity
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.entity.HabitLogEntity
import com.personalvault.data.local.entity.OverviewCardConfigEntity
import com.personalvault.data.local.entity.SortPreferencesEntity
import com.personalvault.data.local.entity.TagEntity
import com.personalvault.data.local.entity.TaskEntity
import com.personalvault.data.local.entity.TransactionEntity
import com.personalvault.data.local.entity.TransactionTagCrossRef

/**
 * Base Room Database for Personal Vault.
 * Holds entities and DAOs for Tasks, Habits, Logs, Categories, Money, and Metadata.
 */
@Database(
    entities = [
        AppMetadataEntity::class,
        TaskEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        HabitDailyNoteEntity::class,
        SortPreferencesEntity::class,
        CategoryEntity::class,
        AccountEntity::class,
        TransactionEntity::class,
        OverviewCardConfigEntity::class,
        TagEntity::class,
        TransactionTagCrossRef::class,
        BudgetEntity::class,
        DebtLoanEntity::class,
        AlarmEntity::class,
        PomodoroTimerEntity::class
    ],
    version = 18,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao
    abstract fun habitLogDao(): HabitLogDao
    abstract fun habitDailyNoteDao(): HabitDailyNoteDao
    abstract fun sortPreferencesDao(): SortPreferencesDao
    abstract fun categoryDao(): CategoryDao
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun overviewCardConfigDao(): OverviewCardConfigDao
    abstract fun tagDao(): TagDao
    abstract fun budgetDao(): BudgetDao
    abstract fun debtDao(): DebtDao
    abstract fun vaultBackupDao(): VaultBackupDao
    abstract fun alarmDao(): AlarmDao
    abstract fun pomodoroDao(): PomodoroDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `accounts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `currency` TEXT NOT NULL,
                        `initialBalance` REAL NOT NULL,
                        `isIncludedInTotal` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `colorArgb` INTEGER NOT NULL,
                        `displayOrder` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_displayOrder` ON `accounts` (`displayOrder`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `accountId` INTEGER NOT NULL,
                        `toAccountId` INTEGER,
                        `categoryId` INTEGER,
                        `amount` REAL NOT NULL,
                        `type` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `note` TEXT,
                        `status` TEXT NOT NULL,
                        `isExcludedFromBudget` INTEGER NOT NULL,
                        FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_toAccountId` ON `transactions` (`toAccountId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_categoryId` ON `transactions` (`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_timestamp` ON `transactions` (`timestamp`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type` ON `transactions` (`type`)")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `overview_card_configs` (
                        `cardKey` TEXT NOT NULL,
                        `isVisible` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`cardKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `accounts` ADD COLUMN `openedAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `accounts` ADD COLUMN `note` TEXT")
                db.execSQL("ALTER TABLE `accounts` ADD COLUMN `subtypeLabel` TEXT")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `name` TEXT")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `receiptUri` TEXT")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `isRecurring` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `tagIds` TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tags` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `colorArgb` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tags_name` ON `tags` (`name`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transaction_tags` (
                        `transactionId` INTEGER NOT NULL,
                        `tagId` INTEGER NOT NULL,
                        PRIMARY KEY(`transactionId`, `tagId`),
                        FOREIGN KEY(`transactionId`) REFERENCES `transactions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaction_tags_transactionId` ON `transaction_tags` (`transactionId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaction_tags_tagId` ON `transaction_tags` (`tagId`)")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `budgets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `scope` TEXT NOT NULL,
                        `categoryIds` TEXT NOT NULL,
                        `limitAmount` REAL NOT NULL,
                        `cadence` TEXT NOT NULL,
                        `startDate` INTEGER NOT NULL,
                        `endDate` INTEGER,
                        `rolloverEnabled` INTEGER NOT NULL,
                        `note` TEXT
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `debts_loans` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `direction` TEXT NOT NULL,
                        `personName` TEXT NOT NULL,
                        `principalAmount` REAL NOT NULL,
                        `repaidAmount` REAL NOT NULL,
                        `accountId` INTEGER,
                        `createdAt` INTEGER NOT NULL,
                        `dueDate` INTEGER,
                        `note` TEXT,
                        `isSettled` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_loans_direction` ON `debts_loans` (`direction`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_loans_isSettled` ON `debts_loans` (`isSettled`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_loans_dueDate` ON `debts_loans` (`dueDate`)")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `alarms` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `hour` INTEGER NOT NULL,
                        `minute` INTEGER NOT NULL,
                        `daysOfWeekMask` INTEGER NOT NULL,
                        `label` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `ringtoneUri` TEXT,
                        `vibrate` INTEGER NOT NULL,
                        `challengeType` TEXT NOT NULL,
                        `challengeDifficulty` TEXT NOT NULL,
                        `challengeCount` INTEGER NOT NULL,
                        `wakeUpCheckDelayMinutes` INTEGER NOT NULL,
                        `wakeUpCheckTimeoutSeconds` INTEGER NOT NULL,
                        `linkedHabitId` INTEGER
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pomodoro_timers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `soundUri` TEXT,
                        `vibrate` INTEGER NOT NULL,
                        `linkedHabitId` INTEGER,
                        `sortOrder` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Rebuild habit_daily_notes with ForeignKey CASCADE on habitId (dropping orphaned rows)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `habit_daily_notes_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `habitId` INTEGER NOT NULL,
                        `dateMillis` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR REPLACE INTO `habit_daily_notes_new` (`id`, `habitId`, `dateMillis`, `note`, `updatedAt`)
                    SELECT `id`, `habitId`, `dateMillis`, `note`, `updatedAt`
                    FROM `habit_daily_notes`
                    WHERE `habitId` IN (SELECT `id` FROM `habits`)
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `habit_daily_notes`")
                db.execSQL("ALTER TABLE `habit_daily_notes_new` RENAME TO `habit_daily_notes`")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_daily_notes_habitId_dateMillis` ON `habit_daily_notes` (`habitId`, `dateMillis`)"
                )

                // 2. Deduplicate habit_logs per (habitId, dateTimestamp) and enforce unique composite index
                db.execSQL(
                    """
                    DELETE FROM `habit_logs`
                    WHERE `id` NOT IN (
                        SELECT MAX(`id`) FROM `habit_logs` GROUP BY `habitId`, `dateTimestamp`
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_logs_habitId_dateTimestamp` ON `habit_logs` (`habitId`, `dateTimestamp`)"
                )

                // 3. Rebuild transactions with ForeignKey SET_NULL on toAccountId while preserving transaction_tags
                db.execSQL("CREATE TEMP TABLE `_backup_transaction_tags` AS SELECT `transactionId`, `tagId` FROM `transaction_tags`")
                db.execSQL("DELETE FROM `transaction_tags`")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transactions_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `accountId` INTEGER NOT NULL,
                        `toAccountId` INTEGER,
                        `categoryId` INTEGER,
                        `amount` REAL NOT NULL,
                        `type` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `note` TEXT,
                        `status` TEXT NOT NULL,
                        `isExcludedFromBudget` INTEGER NOT NULL,
                        `name` TEXT,
                        `receiptUri` TEXT,
                        `isRecurring` INTEGER NOT NULL DEFAULT 0,
                        `tagIds` TEXT NOT NULL DEFAULT '',
                        FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`toAccountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `transactions_new` (
                        `id`, `accountId`, `toAccountId`, `categoryId`, `amount`, `type`, `timestamp`,
                        `note`, `status`, `isExcludedFromBudget`, `name`, `receiptUri`, `isRecurring`, `tagIds`
                    )
                    SELECT
                        `id`,
                        `accountId`,
                        CASE WHEN `toAccountId` IN (SELECT `id` FROM `accounts`) THEN `toAccountId` ELSE NULL END,
                        `categoryId`,
                        `amount`,
                        `type`,
                        `timestamp`,
                        `note`,
                        `status`,
                        `isExcludedFromBudget`,
                        `name`,
                        `receiptUri`,
                        `isRecurring`,
                        `tagIds`
                    FROM `transactions`
                    WHERE `accountId` IN (SELECT `id` FROM `accounts`)
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `transactions`")
                db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_toAccountId` ON `transactions` (`toAccountId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_categoryId` ON `transactions` (`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_timestamp` ON `transactions` (`timestamp`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type` ON `transactions` (`type`)")
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `transaction_tags` (`transactionId`, `tagId`)
                    SELECT `transactionId`, `tagId`
                    FROM `_backup_transaction_tags`
                    WHERE `transactionId` IN (SELECT `id` FROM `transactions`)
                      AND `tagId` IN (SELECT `id` FROM `tags`)
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `_backup_transaction_tags`")
            }
        }

        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `recurrenceIntervalValue` INTEGER")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `recurrenceIntervalUnit` TEXT")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `recurrenceAnchorTimestamp` INTEGER")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `nextRecurrenceTriggerAt` INTEGER")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `parentRecurringTransactionId` INTEGER")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_transactions_nextRecurrenceTriggerAt` ON `transactions` (`nextRecurrenceTriggerAt`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_transactions_parentRecurringTransactionId` ON `transactions` (`parentRecurringTransactionId`)"
                )
            }
        }

        val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `evaluationType` TEXT NOT NULL DEFAULT 'YES_NO'")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `targetNumericValue` REAL")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `targetUnit` TEXT")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `goalType` TEXT")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `timerDurationMinutes` INTEGER")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `timerCompletionGoal` TEXT")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `timerCustomGoalMinutes` INTEGER")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `stopwatchGoalType` TEXT")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `stopwatchTargetValue` REAL")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `checklistItemsJson` TEXT")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `loggedValue` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `completedDateTimestamp` INTEGER")

                db.execSQL("ALTER TABLE `habit_logs` ADD COLUMN `completedChecklistItemIdsJson` TEXT")
            }
        }

        private val SEED_DEFAULT_CATEGORIES_CALLBACK = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                val seedRows = listOf(
                    // Default Money Expense categories
                    Triple("Bills", "ReceiptCheck", 0xFFF59E0B),
                    Triple("Groceries", "ShoppingCart", 0xFF2ECC71),
                    Triple("Transport", "CarAuto", 0xFF38BDF8),
                    Triple("Fun", "GamepadController", 0xFFA855F7),
                    Triple("Dining", "CoffeeCup", 0xFFFF5A5F),
                    Triple("Shopping", "CreditCard", 0xFFEC4899),
                    Triple("Health", "Health", 0xFFF43F5E),
                    Triple("Education", "Study", 0xFF6366F1),
                    // Default Money Income categories
                    Triple("Salary", "BankBuilding", 0xFF32D7C0),
                    Triple("Freelance", "LaptopComputer", 0xFF14B8A6),
                    Triple("Allowance", "WalletMoney", 0xFF22C55E),
                    Triple("Gifts", "SparklesStar", 0xFFF97316),
                    Triple("Other", "Other", 0xFF8E92A2),
                    // Default Habit & Task categories (deduplicated)
                    Triple("Study", "Study", 0xFFE11D48),
                    Triple("Work", "Work", 0xFFA855F7),
                    Triple("Home", "Home", 0xFF8B5CF6),
                    Triple("Art", "Art", 0xFF818CF8),
                    Triple("Gym", "Gym", 0xFF38BDF8),
                    Triple("Outdoor", "Outdoor", 0xFF14B8A6),
                    Triple("Mental health", "Mental health", 0xFF10B981)
                )
                seedRows.forEachIndexed { index, (name, iconName, colorHex) ->
                    db.execSQL(
                        """
                        INSERT INTO `categories` (`name`, `iconName`, `colorHex`, `isDefault`, `orderIndex`)
                        SELECT ?, ?, ?, 1, ?
                        WHERE NOT EXISTS (SELECT 1 FROM `categories` WHERE LOWER(`name`) = LOWER(?))
                        """.trimIndent(),
                        arrayOf(name, iconName, colorHex, index, name)
                    )
                }
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "personal_vault.db"
                )
                    .addMigrations(
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14,
                        MIGRATION_14_15,
                        MIGRATION_15_16,
                        MIGRATION_16_17,
                        MIGRATION_17_18
                    )
                    .addCallback(SEED_DEFAULT_CATEGORIES_CALLBACK)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
