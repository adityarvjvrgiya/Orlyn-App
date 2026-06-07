package com.example.orlyn.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class DbHelper(private val context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "orlyn.db"
        const val DATABASE_VERSION = 1

        const val PREFS_NAME = "OrlynPrefs"
        const val KEY_DUMMY_DATA_CLEARED = "dummyDataCleared"
    }

    override fun onCreate(db: SQLiteDatabase) {
        // Accounts
        db.execSQL("""
            CREATE TABLE accounts (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                type TEXT NOT NULL,
                balance REAL NOT NULL,
                currency_code TEXT NOT NULL,
                icon TEXT NOT NULL,
                color_hex TEXT NOT NULL,
                is_archived INTEGER NOT NULL,
                is_hidden INTEGER NOT NULL,
                created_at INTEGER NOT NULL
            )
        """)

        // Categories
        db.execSQL("""
            CREATE TABLE categories (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                icon TEXT NOT NULL,
                color_hex TEXT NOT NULL,
                type TEXT NOT NULL,
                is_default INTEGER NOT NULL,
                sort_order INTEGER NOT NULL
            )
        """)

        // Transactions
        db.execSQL("""
            CREATE TABLE transactions (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                amount REAL NOT NULL,
                type TEXT NOT NULL,
                date INTEGER NOT NULL,
                note TEXT NOT NULL,
                account_id TEXT,
                category_id TEXT,
                to_account_id TEXT,
                is_split INTEGER NOT NULL,
                split_group_id TEXT,
                is_debt_linked INTEGER NOT NULL,
                linked_debt_entry_id TEXT,
                is_goal_linked INTEGER NOT NULL,
                linked_goal_id TEXT
            )
        """)

        // Debt Entries
        db.execSQL("""
            CREATE TABLE debt_entries (
                id TEXT PRIMARY KEY,
                person_name TEXT NOT NULL,
                phone_number TEXT NOT NULL,
                contact_identifier TEXT NOT NULL,
                amount REAL NOT NULL,
                type TEXT NOT NULL,
                reason TEXT NOT NULL,
                date INTEGER NOT NULL,
                due_date INTEGER,
                linked_account_id TEXT,
                linked_transaction_id TEXT,
                is_settled INTEGER NOT NULL,
                settled_date INTEGER,
                created_at INTEGER NOT NULL
            )
        """)

        // Goals
        db.execSQL("""
            CREATE TABLE goals (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                target_amount REAL NOT NULL,
                saved_amount REAL NOT NULL,
                deadline INTEGER NOT NULL,
                icon TEXT NOT NULL,
                color_hex TEXT NOT NULL,
                is_completed INTEGER NOT NULL,
                created_at INTEGER NOT NULL
            )
        """)

        // Split Groups
        db.execSQL("""
            CREATE TABLE split_groups (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                total_amount REAL NOT NULL,
                date INTEGER NOT NULL,
                paid_by_account_id TEXT,
                linked_transaction_id TEXT,
                created_at INTEGER NOT NULL
            )
        """)

        // Split Participants
        db.execSQL("""
            CREATE TABLE split_participants (
                id TEXT PRIMARY KEY,
                split_group_id TEXT NOT NULL,
                name TEXT NOT NULL,
                phone_number TEXT NOT NULL,
                contact_identifier TEXT NOT NULL,
                share_amount REAL NOT NULL,
                has_paid INTEGER NOT NULL,
                paid_date INTEGER
            )
        """)

        // Subscriptions
        db.execSQL("""
            CREATE TABLE subscriptions (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                amount REAL NOT NULL,
                billing_cycle TEXT NOT NULL,
                renewal_date INTEGER NOT NULL,
                account_id TEXT,
                is_trial INTEGER NOT NULL,
                trial_end_date INTEGER,
                url TEXT NOT NULL,
                notes TEXT NOT NULL,
                is_active INTEGER NOT NULL,
                reminder_days_before INTEGER NOT NULL,
                icon TEXT NOT NULL,
                color_hex TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
        """)

        // User Settings
        db.execSQL("""
            CREATE TABLE user_settings (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                country TEXT NOT NULL,
                avatar_asset TEXT NOT NULL,
                photo_data BLOB,
                default_currency TEXT NOT NULL,
                nav_bar_tabs TEXT NOT NULL,
                has_completed_onboarding INTEGER NOT NULL,
                created_at INTEGER NOT NULL
            )
        """)

        // Seed default categories
        seedDefaultCategories(db)
        // Seed default user settings
        seedDefaultSettings(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS accounts")
        db.execSQL("DROP TABLE IF EXISTS categories")
        db.execSQL("DROP TABLE IF EXISTS transactions")
        db.execSQL("DROP TABLE IF EXISTS debt_entries")
        db.execSQL("DROP TABLE IF EXISTS goals")
        db.execSQL("DROP TABLE IF EXISTS split_groups")
        db.execSQL("DROP TABLE IF EXISTS split_participants")
        db.execSQL("DROP TABLE IF EXISTS subscriptions")
        db.execSQL("DROP TABLE IF EXISTS user_settings")
        onCreate(db)
    }

    private fun seedDefaultCategories(db: SQLiteDatabase) {
        for ((index, cat) in Category.defaultExpenseCategories.withIndex()) {
            val cv = ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("name", cat.first)
                put("icon", cat.second)
                put("color_hex", cat.third)
                put("type", CategoryType.EXPENSE.rawValue)
                put("is_default", 1)
                put("sort_order", index)
            }
            db.insert("categories", null, cv)
        }

        for ((index, cat) in Category.defaultIncomeCategories.withIndex()) {
            val cv = ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("name", cat.first)
                put("icon", cat.second)
                put("color_hex", cat.third)
                put("type", CategoryType.INCOME.rawValue)
                put("is_default", 1)
                put("sort_order", index)
            }
            db.insert("categories", null, cv)
        }
    }

    private fun seedDefaultSettings(db: SQLiteDatabase) {
        val cv = ContentValues().apply {
            put("id", UUID.randomUUID().toString())
            put("name", "")
            put("country", "United States")
            put("avatar_asset", "memoji_1")
            put("photo_data", null as ByteArray?)
            put("default_currency", "INR")
            put("nav_bar_tabs", "home,activity,analytics,profile")
            put("has_completed_onboarding", 0)
            put("created_at", System.currentTimeMillis())
        }
        db.insert("user_settings", null, cv)
    }

    fun seedDummyDataIfEmpty() {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (sp.getBoolean(KEY_DUMMY_DATA_CLEARED, false)) {
            return
        }

        val db = writableDatabase
        val cursor = db.rawQuery("SELECT count(*) FROM accounts", null)
        cursor.moveToFirst()
        val count = cursor.getInt(0)
        cursor.close()

        if (count == 0) {
            // Seed exactly like PreviewDataGenerator on iOS
            val checkingId = UUID.randomUUID()
            val savingsId = UUID.randomUUID()
            val creditCardId = UUID.randomUUID()

            // 1. Accounts
            db.insert("accounts", null, ContentValues().apply {
                put("id", checkingId.toString())
                put("name", "Checking")
                put("type", AccountType.BANK.rawValue)
                put("balance", 4250.0)
                put("currency_code", "INR")
                put("icon", "building_columns")
                put("color_hex", "#007AFF")
                put("is_archived", 0)
                put("is_hidden", 0)
                put("created_at", System.currentTimeMillis())
            })
            db.insert("accounts", null, ContentValues().apply {
                put("id", savingsId.toString())
                put("name", "Savings")
                put("type", AccountType.BANK.rawValue)
                put("balance", 12500.0)
                put("currency_code", "INR")
                put("icon", "leaf")
                put("color_hex", "#34C759")
                put("is_archived", 0)
                put("is_hidden", 0)
                put("created_at", System.currentTimeMillis())
            })
            db.insert("accounts", null, ContentValues().apply {
                put("id", creditCardId.toString())
                put("name", "Credit Card")
                put("type", AccountType.CREDIT_CARD.rawValue)
                put("balance", -1450.0)
                put("currency_code", "INR")
                put("icon", "credit_card")
                put("color_hex", "#FF9500")
                put("is_archived", 0)
                put("is_hidden", 0)
                put("created_at", System.currentTimeMillis())
            })

            // 2. Fetch Category IDs to link
            var foodCatId = ""
            var housingCatId = ""
            var incomeCatId = ""
            var subsCatId = ""

            val catCursor = db.rawQuery("SELECT id, name FROM categories", null)
            while (catCursor.moveToNext()) {
                val id = catCursor.getString(0)
                val name = catCursor.getString(1)
                when (name) {
                    "Food & Dining" -> foodCatId = id
                    "Rent", "Housing" -> housingCatId = id
                    "Salary" -> incomeCatId = id
                    "Subscriptions" -> subsCatId = id
                }
            }
            catCursor.close()

            // If some defaults are missing (shouldn't be, but as safeguard)
            if (foodCatId.isEmpty()) foodCatId = UUID.randomUUID().toString()
            if (housingCatId.isEmpty()) housingCatId = UUID.randomUUID().toString()
            if (incomeCatId.isEmpty()) incomeCatId = UUID.randomUUID().toString()
            if (subsCatId.isEmpty()) subsCatId = UUID.randomUUID().toString()

            // 3. Transactions
            val today = System.currentTimeMillis()
            val oneDayMs = 24 * 60 * 60 * 1000L

            db.insert("transactions", null, ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("title", "Monthly Salary")
                put("amount", 5500.0)
                put("type", TransactionType.INCOME.rawValue)
                put("date", today - (2 * oneDayMs))
                put("note", "")
                put("account_id", checkingId.toString())
                put("category_id", incomeCatId)
                put("is_split", 0)
                put("is_debt_linked", 0)
                put("is_goal_linked", 0)
            })

            db.insert("transactions", null, ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("title", "Apartment Rent")
                put("amount", 1800.0)
                put("type", TransactionType.EXPENSE.rawValue)
                put("date", today - (1 * oneDayMs))
                put("note", "")
                put("account_id", checkingId.toString())
                put("category_id", housingCatId)
                put("is_split", 0)
                put("is_debt_linked", 0)
                put("is_goal_linked", 0)
            })

            db.insert("transactions", null, ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("title", "Whole Foods Market")
                put("amount", 65.50)
                put("type", TransactionType.EXPENSE.rawValue)
                put("date", today)
                put("note", "")
                put("account_id", creditCardId.toString())
                put("category_id", foodCatId)
                put("is_split", 0)
                put("is_debt_linked", 0)
                put("is_goal_linked", 0)
            })

            db.insert("transactions", null, ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("title", "Netflix Subscription")
                put("amount", 15.99)
                put("type", TransactionType.EXPENSE.rawValue)
                put("date", today - (3 * oneDayMs))
                put("note", "")
                put("account_id", creditCardId.toString())
                put("category_id", subsCatId)
                put("is_split", 0)
                put("is_debt_linked", 0)
                put("is_goal_linked", 0)
            })

            db.insert("transactions", null, ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("title", "Starbucks Coffee")
                put("amount", 4.50)
                put("type", TransactionType.EXPENSE.rawValue)
                put("date", today)
                put("note", "")
                put("account_id", checkingId.toString())
                put("category_id", foodCatId)
                put("is_split", 0)
                put("is_debt_linked", 0)
                put("is_goal_linked", 0)
            })

            // 4. Goals
            db.insert("goals", null, ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("title", "Japan Trip 🇯🇵")
                put("target_amount", 5000.0)
                put("saved_amount", 1200.0)
                put("deadline", today + (180 * oneDayMs))
                put("icon", "airplane")
                put("color_hex", "#FF2D55")
                put("is_completed", 0)
                put("created_at", today)
            })

            db.insert("goals", null, ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("title", "Emergency Fund")
                put("target_amount", 10000.0)
                put("saved_amount", 8500.0)
                put("deadline", today + (365 * oneDayMs))
                put("icon", "shield")
                put("color_hex", "#34C759")
                put("is_completed", 0)
                put("created_at", today)
            })

            // 5. Subscriptions
            db.insert("subscriptions", null, ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("name", "Netflix")
                put("amount", 15.99)
                put("billing_cycle", BillingCycle.MONTHLY.rawValue)
                put("renewal_date", today + (5 * oneDayMs))
                put("account_id", creditCardId.toString())
                put("is_trial", 0)
                put("url", "")
                put("notes", "")
                put("is_active", 1)
                put("reminder_days_before", 10)
                put("icon", "arrow_2_squarepath")
                put("color_hex", "#FF375F")
                put("created_at", today)
            })

            db.insert("subscriptions", null, ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("name", "Spotify")
                put("amount", 10.99)
                put("billing_cycle", BillingCycle.MONTHLY.rawValue)
                put("renewal_date", today + (12 * oneDayMs))
                put("account_id", creditCardId.toString())
                put("is_trial", 0)
                put("url", "")
                put("notes", "")
                put("is_active", 1)
                put("reminder_days_before", 10)
                put("icon", "arrow_2_squarepath")
                put("color_hex", "#FF375F")
                put("created_at", today)
            })

            // 6. Debt
            db.insert("debt_entries", null, ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("person_name", "Mike")
                put("phone_number", "")
                put("contact_identifier", "")
                put("amount", 150.0)
                put("type", DebtType.LENT_OUT.rawValue)
                put("reason", "Concert Tickets")
                put("date", today - (4 * oneDayMs))
                put("is_settled", 0)
                put("created_at", today)
            })

            db.insert("debt_entries", null, ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("person_name", "John")
                put("phone_number", "")
                put("contact_identifier", "")
                put("amount", 50.0)
                put("type", DebtType.BORROWED.rawValue)
                put("reason", "Lunch")
                put("date", today - (1 * oneDayMs))
                put("is_settled", 0)
                put("created_at", today)
            })
        }
    }

    // CRUD ACCOUNTS
    fun getAccounts(): List<Account> {
        val list = mutableListOf<Account>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM accounts ORDER BY created_at ASC", null)
        while (cursor.moveToNext()) {
            list.add(cursorToAccount(cursor))
        }
        cursor.close()
        return list
    }

    private fun cursorToAccount(cursor: Cursor): Account {
        return Account(
            id = UUID.fromString(cursor.getString(cursor.getColumnIndexOrThrow("id"))),
            name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
            type = AccountType.fromRaw(cursor.getString(cursor.getColumnIndexOrThrow("type"))),
            balance = cursor.getDouble(cursor.getColumnIndexOrThrow("balance")),
            currencyCode = cursor.getString(cursor.getColumnIndexOrThrow("currency_code")),
            icon = cursor.getString(cursor.getColumnIndexOrThrow("icon")),
            colorHex = cursor.getString(cursor.getColumnIndexOrThrow("color_hex")),
            isArchived = cursor.getInt(cursor.getColumnIndexOrThrow("is_archived")) == 1,
            isHidden = cursor.getInt(cursor.getColumnIndexOrThrow("is_hidden")) == 1,
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at"))
        )
    }

    fun insertAccount(account: Account) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", account.id.toString())
            put("name", account.name)
            put("type", account.type.rawValue)
            put("balance", account.balance)
            put("currency_code", account.currencyCode)
            put("icon", account.icon)
            put("color_hex", account.colorHex)
            put("is_archived", if (account.isArchived) 1 else 0)
            put("is_hidden", if (account.isHidden) 1 else 0)
            put("created_at", account.createdAt)
        }
        db.insert("accounts", null, cv)
    }

    fun updateAccount(account: Account) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("name", account.name)
            put("type", account.type.rawValue)
            put("balance", account.balance)
            put("currency_code", account.currencyCode)
            put("icon", account.icon)
            put("color_hex", account.colorHex)
            put("is_archived", if (account.isArchived) 1 else 0)
            put("is_hidden", if (account.isHidden) 1 else 0)
        }
        db.update("accounts", cv, "id = ?", arrayOf(account.id.toString()))
    }

    fun updateAccountBalance(accountId: UUID, delta: Double) {
        val db = writableDatabase
        db.execSQL("UPDATE accounts SET balance = balance + ? WHERE id = ?", arrayOf<Any>(delta, accountId.toString()))
    }

    fun deleteAccount(id: UUID) {
        val db = writableDatabase
        db.delete("accounts", "id = ?", arrayOf(id.toString()))
        db.delete("transactions", "account_id = ? OR to_account_id = ?", arrayOf(id.toString(), id.toString()))
    }

    // CRUD CATEGORIES
    fun getCategories(): List<Category> {
        val list = mutableListOf<Category>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM categories ORDER BY sort_order ASC, name ASC", null)
        while (cursor.moveToNext()) {
            list.add(cursorToCategory(cursor))
        }
        cursor.close()
        return list
    }

    private fun cursorToCategory(cursor: Cursor): Category {
        return Category(
            id = UUID.fromString(cursor.getString(cursor.getColumnIndexOrThrow("id"))),
            name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
            icon = cursor.getString(cursor.getColumnIndexOrThrow("icon")),
            colorHex = cursor.getString(cursor.getColumnIndexOrThrow("color_hex")),
            type = CategoryType.fromRaw(cursor.getString(cursor.getColumnIndexOrThrow("type"))),
            isDefault = cursor.getInt(cursor.getColumnIndexOrThrow("is_default")) == 1,
            sortOrder = cursor.getInt(cursor.getColumnIndexOrThrow("sort_order"))
        )
    }

    fun insertCategory(category: Category) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", category.id.toString())
            put("name", category.name)
            put("icon", category.icon)
            put("color_hex", category.colorHex)
            put("type", category.type.rawValue)
            put("is_default", if (category.isDefault) 1 else 0)
            put("sort_order", category.sortOrder)
        }
        db.insert("categories", null, cv)
    }

    fun deleteCategory(id: UUID) {
        val db = writableDatabase
        db.delete("categories", "id = ?", arrayOf(id.toString()))
        db.execSQL("UPDATE transactions SET category_id = NULL WHERE category_id = ?", arrayOf(id.toString()))
    }

    // CRUD TRANSACTIONS
    fun getTransactions(): List<Transaction> {
        val list = mutableListOf<Transaction>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM transactions ORDER BY date DESC, id DESC", null)
        while (cursor.moveToNext()) {
            list.add(cursorToTransaction(cursor))
        }
        cursor.close()
        return list
    }

    private fun cursorToTransaction(cursor: Cursor): Transaction {
        return Transaction(
            id = UUID.fromString(cursor.getString(cursor.getColumnIndexOrThrow("id"))),
            title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
            amount = cursor.getDouble(cursor.getColumnIndexOrThrow("amount")),
            type = TransactionType.fromRaw(cursor.getString(cursor.getColumnIndexOrThrow("type"))),
            date = cursor.getLong(cursor.getColumnIndexOrThrow("date")),
            note = cursor.getString(cursor.getColumnIndexOrThrow("note")),
            accountId = cursor.getString(cursor.getColumnIndexOrThrow("account_id"))?.let { UUID.fromString(it) },
            categoryId = cursor.getString(cursor.getColumnIndexOrThrow("category_id"))?.let { UUID.fromString(it) },
            toAccountId = cursor.getString(cursor.getColumnIndexOrThrow("to_account_id"))?.let { UUID.fromString(it) },
            isSplit = cursor.getInt(cursor.getColumnIndexOrThrow("is_split")) == 1,
            splitGroupId = cursor.getString(cursor.getColumnIndexOrThrow("split_group_id"))?.let { UUID.fromString(it) },
            isDebtLinked = cursor.getInt(cursor.getColumnIndexOrThrow("is_debt_linked")) == 1,
            linkedDebtEntryId = cursor.getString(cursor.getColumnIndexOrThrow("linked_debt_entry_id"))?.let { UUID.fromString(it) },
            isGoalLinked = cursor.getInt(cursor.getColumnIndexOrThrow("is_goal_linked")) == 1,
            linkedGoalId = cursor.getString(cursor.getColumnIndexOrThrow("linked_goal_id"))?.let { UUID.fromString(it) }
        )
    }

    fun insertTransaction(tx: Transaction) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", tx.id.toString())
            put("title", tx.title)
            put("amount", tx.amount)
            put("type", tx.type.rawValue)
            put("date", tx.date)
            put("note", tx.note)
            put("account_id", tx.accountId?.toString())
            put("category_id", tx.categoryId?.toString())
            put("to_account_id", tx.toAccountId?.toString())
            put("is_split", if (tx.isSplit) 1 else 0)
            put("split_group_id", tx.splitGroupId?.toString())
            put("is_debt_linked", if (tx.isDebtLinked) 1 else 0)
            put("linked_debt_entry_id", tx.linkedDebtEntryId?.toString())
            put("is_goal_linked", if (tx.isGoalLinked) 1 else 0)
            put("linked_goal_id", tx.linkedGoalId?.toString())
        }
        db.insert("transactions", null, cv)

        // Adjust Account Balances
        if (tx.accountId != null) {
            when (tx.type) {
                TransactionType.EXPENSE -> updateAccountBalance(tx.accountId, -tx.amount)
                TransactionType.INCOME -> updateAccountBalance(tx.accountId, tx.amount)
                TransactionType.TRANSFER -> updateAccountBalance(tx.accountId, -tx.amount)
            }
        }
        if (tx.type == TransactionType.TRANSFER && tx.toAccountId != null) {
            updateAccountBalance(tx.toAccountId, tx.amount)
        }

        // Adjust Goal Saved Amount
        if (tx.isGoalLinked && tx.linkedGoalId != null) {
            val isFunding = tx.toAccountId != null && isGoalSavingsAccount(tx.toAccountId)
            val isIncome = tx.type == TransactionType.INCOME
            val delta = if (isIncome || isFunding) tx.amount else -tx.amount
            updateGoalSavedAmount(tx.linkedGoalId, delta)
        }
    }

    private fun isGoalSavingsAccount(accountId: UUID): Boolean {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT name FROM accounts WHERE id = ?", arrayOf(accountId.toString()))
        var name = ""
        if (cursor.moveToFirst()) {
            name = cursor.getString(0)
        }
        cursor.close()
        return name == "Goal savings"
    }

    fun deleteTransaction(tx: Transaction) {
        val db = writableDatabase
        db.delete("transactions", "id = ?", arrayOf(tx.id.toString()))

        // Revert Account Balances
        if (tx.accountId != null) {
            when (tx.type) {
                TransactionType.EXPENSE -> updateAccountBalance(tx.accountId, tx.amount)
                TransactionType.INCOME -> updateAccountBalance(tx.accountId, -tx.amount)
                TransactionType.TRANSFER -> updateAccountBalance(tx.accountId, tx.amount)
            }
        }
        if (tx.type == TransactionType.TRANSFER && tx.toAccountId != null) {
            updateAccountBalance(tx.toAccountId, -tx.amount)
        }

        // Revert Goal Saved Amount
        if (tx.isGoalLinked && tx.linkedGoalId != null) {
            val isFunding = tx.toAccountId != null && isGoalSavingsAccount(tx.toAccountId)
            val isIncome = tx.type == TransactionType.INCOME
            val delta = if (isIncome || isFunding) -tx.amount else tx.amount
            updateGoalSavedAmount(tx.linkedGoalId, delta)
        }
    }

    // CRUD DEBTS
    fun getDebts(): List<DebtEntry> {
        val list = mutableListOf<DebtEntry>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM debt_entries ORDER BY date DESC, id DESC", null)
        while (cursor.moveToNext()) {
            list.add(cursorToDebt(cursor))
        }
        cursor.close()
        return list
    }

    private fun cursorToDebt(cursor: Cursor): DebtEntry {
        return DebtEntry(
            id = UUID.fromString(cursor.getString(cursor.getColumnIndexOrThrow("id"))),
            personName = cursor.getString(cursor.getColumnIndexOrThrow("person_name")),
            phoneNumber = cursor.getString(cursor.getColumnIndexOrThrow("phone_number")),
            contactIdentifier = cursor.getString(cursor.getColumnIndexOrThrow("contact_identifier")),
            amount = cursor.getDouble(cursor.getColumnIndexOrThrow("amount")),
            type = DebtType.fromRaw(cursor.getString(cursor.getColumnIndexOrThrow("type"))),
            reason = cursor.getString(cursor.getColumnIndexOrThrow("reason")),
            date = cursor.getLong(cursor.getColumnIndexOrThrow("date")),
            dueDate = if (cursor.isNull(cursor.getColumnIndexOrThrow("due_date"))) null else cursor.getLong(cursor.getColumnIndexOrThrow("due_date")),
            linkedAccountId = cursor.getString(cursor.getColumnIndexOrThrow("linked_account_id"))?.let { UUID.fromString(it) },
            linkedTransactionId = cursor.getString(cursor.getColumnIndexOrThrow("linked_transaction_id"))?.let { UUID.fromString(it) },
            isSettled = cursor.getInt(cursor.getColumnIndexOrThrow("is_settled")) == 1,
            settledDate = if (cursor.isNull(cursor.getColumnIndexOrThrow("settled_date"))) null else cursor.getLong(cursor.getColumnIndexOrThrow("settled_date")),
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at"))
        )
    }

    fun insertDebt(debt: DebtEntry) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", debt.id.toString())
            put("person_name", debt.personName)
            put("phone_number", debt.phoneNumber)
            put("contact_identifier", debt.contactIdentifier)
            put("amount", debt.amount)
            put("type", debt.type.rawValue)
            put("reason", debt.reason)
            put("date", debt.date)
            put("due_date", debt.dueDate)
            put("linked_account_id", debt.linkedAccountId?.toString())
            put("linked_transaction_id", debt.linkedTransactionId?.toString())
            put("is_settled", if (debt.isSettled) 1 else 0)
            put("settled_date", debt.settledDate)
            put("created_at", debt.createdAt)
        }
        db.insert("debt_entries", null, cv)
    }

    fun settleDebt(debtId: UUID, accountId: UUID?, categoryId: UUID?) {
        val db = writableDatabase
        val cursor = db.rawQuery("SELECT * FROM debt_entries WHERE id = ?", arrayOf(debtId.toString()))
        if (cursor.moveToFirst()) {
            val debt = cursorToDebt(cursor)
            cursor.close()
            if (debt.isSettled) return

            // Mark as settled
            val now = System.currentTimeMillis()
            db.execSQL("UPDATE debt_entries SET is_settled = 1, settled_date = ? WHERE id = ?", arrayOf<Any>(now, debtId.toString()))

            // Create settlement transaction to balance accounts
            val txTitle = "Settlement with ${debt.personName}"
            val txType = if (debt.type == DebtType.LENT_OUT) TransactionType.INCOME else TransactionType.EXPENSE
            val tx = Transaction(
                title = txTitle,
                amount = debt.amount,
                type = txType,
                date = now,
                note = "Debt Settlement: ${debt.reason}",
                accountId = accountId,
                categoryId = categoryId,
                isDebtLinked = true,
                linkedDebtEntryId = debtId
            )
            insertTransaction(tx)
        } else {
            cursor.close()
        }
    }

    fun deleteDebt(id: UUID) {
        val db = writableDatabase
        db.delete("debt_entries", "id = ?", arrayOf(id.toString()))
    }

    // CRUD GOALS
    fun getGoals(): List<Goal> {
        val list = mutableListOf<Goal>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM goals ORDER BY created_at ASC", null)
        while (cursor.moveToNext()) {
            list.add(cursorToGoal(cursor))
        }
        cursor.close()
        return list
    }

    private fun cursorToGoal(cursor: Cursor): Goal {
        return Goal(
            id = UUID.fromString(cursor.getString(cursor.getColumnIndexOrThrow("id"))),
            title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
            targetAmount = cursor.getDouble(cursor.getColumnIndexOrThrow("target_amount")),
            savedAmount = cursor.getDouble(cursor.getColumnIndexOrThrow("saved_amount")),
            deadline = cursor.getLong(cursor.getColumnIndexOrThrow("deadline")),
            icon = cursor.getString(cursor.getColumnIndexOrThrow("icon")),
            colorHex = cursor.getString(cursor.getColumnIndexOrThrow("color_hex")),
            isCompleted = cursor.getInt(cursor.getColumnIndexOrThrow("is_completed")) == 1,
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at"))
        )
    }

    fun insertGoal(goal: Goal) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", goal.id.toString())
            put("title", goal.title)
            put("target_amount", goal.targetAmount)
            put("saved_amount", goal.savedAmount)
            put("deadline", goal.deadline)
            put("icon", goal.icon)
            put("color_hex", goal.colorHex)
            put("is_completed", if (goal.isCompleted) 1 else 0)
            put("created_at", goal.createdAt)
        }
        db.insert("goals", null, cv)
    }

    fun updateGoal(goal: Goal) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("title", goal.title)
            put("target_amount", goal.targetAmount)
            put("saved_amount", goal.savedAmount)
            put("deadline", goal.deadline)
            put("icon", goal.icon)
            put("color_hex", goal.colorHex)
            put("is_completed", if (goal.isCompleted) 1 else 0)
        }
        db.update("goals", cv, "id = ?", arrayOf(goal.id.toString()))
    }

    fun updateGoalSavedAmount(goalId: UUID, delta: Double) {
        val db = writableDatabase
        db.execSQL("UPDATE goals SET saved_amount = saved_amount + ? WHERE id = ?", arrayOf<Any>(delta, goalId.toString()))
        db.execSQL("UPDATE goals SET is_completed = CASE WHEN saved_amount >= target_amount THEN 1 ELSE 0 END WHERE id = ?", arrayOf(goalId.toString()))
    }

    fun deleteGoal(id: UUID) {
        val db = writableDatabase
        db.delete("goals", "id = ?", arrayOf(id.toString()))
        db.execSQL("UPDATE transactions SET is_goal_linked = 0, linked_goal_id = NULL WHERE linked_goal_id = ?", arrayOf(id.toString()))
    }

    // CRUD SPLITWISE
    fun getSplitGroups(): List<SplitGroup> {
        val list = mutableListOf<SplitGroup>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM split_groups ORDER BY date DESC, id DESC", null)
        while (cursor.moveToNext()) {
            list.add(cursorToSplitGroup(cursor))
        }
        cursor.close()
        return list
    }

    private fun cursorToSplitGroup(cursor: Cursor): SplitGroup {
        return SplitGroup(
            id = UUID.fromString(cursor.getString(cursor.getColumnIndexOrThrow("id"))),
            title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
            totalAmount = cursor.getDouble(cursor.getColumnIndexOrThrow("total_amount")),
            date = cursor.getLong(cursor.getColumnIndexOrThrow("date")),
            paidByAccountId = cursor.getString(cursor.getColumnIndexOrThrow("paid_by_account_id"))?.let { UUID.fromString(it) },
            linkedTransactionId = cursor.getString(cursor.getColumnIndexOrThrow("linked_transaction_id"))?.let { UUID.fromString(it) },
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at"))
        )
    }

    fun getSplitParticipants(groupId: UUID): List<SplitParticipant> {
        val list = mutableListOf<SplitParticipant>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM split_participants WHERE split_group_id = ?", arrayOf(groupId.toString()))
        while (cursor.moveToNext()) {
            list.add(cursorToSplitParticipant(cursor))
        }
        cursor.close()
        return list
    }

    private fun cursorToSplitParticipant(cursor: Cursor): SplitParticipant {
        return SplitParticipant(
            id = UUID.fromString(cursor.getString(cursor.getColumnIndexOrThrow("id"))),
            splitGroupId = UUID.fromString(cursor.getString(cursor.getColumnIndexOrThrow("split_group_id"))),
            name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
            phoneNumber = cursor.getString(cursor.getColumnIndexOrThrow("phone_number")),
            contactIdentifier = cursor.getString(cursor.getColumnIndexOrThrow("contact_identifier")),
            shareAmount = cursor.getDouble(cursor.getColumnIndexOrThrow("share_amount")),
            hasPaid = cursor.getInt(cursor.getColumnIndexOrThrow("has_paid")) == 1,
            paidDate = if (cursor.isNull(cursor.getColumnIndexOrThrow("paid_date"))) null else cursor.getLong(cursor.getColumnIndexOrThrow("paid_date"))
        )
    }

    fun insertSplitGroup(group: SplitGroup, participants: List<SplitParticipant>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.insert("split_groups", null, ContentValues().apply {
                put("id", group.id.toString())
                put("title", group.title)
                put("total_amount", group.totalAmount)
                put("date", group.date)
                put("paid_by_account_id", group.paidByAccountId?.toString())
                put("linked_transaction_id", group.linkedTransactionId?.toString())
                put("created_at", group.createdAt)
            })

            for (p in participants) {
                db.insert("split_participants", null, ContentValues().apply {
                    put("id", p.id.toString())
                    put("split_group_id", group.id.toString())
                    put("name", p.name)
                    put("phone_number", p.phoneNumber)
                    put("contact_identifier", p.contactIdentifier)
                    put("share_amount", p.shareAmount)
                    put("has_paid", if (p.hasPaid) 1 else 0)
                    put("paid_date", p.paidDate)
                })
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun updateSplitParticipantPaidStatus(participantId: UUID, hasPaid: Boolean) {
        val db = writableDatabase
        val paidDate = if (hasPaid) System.currentTimeMillis() else null
        db.execSQL(
            "UPDATE split_participants SET has_paid = ?, paid_date = ? WHERE id = ?",
            arrayOf<Any?>(if (hasPaid) 1 else 0, paidDate, participantId.toString())
        )
    }

    fun deleteSplitGroup(id: UUID) {
        val db = writableDatabase
        db.delete("split_groups", "id = ?", arrayOf(id.toString()))
        db.delete("split_participants", "split_group_id = ?", arrayOf(id.toString()))
        db.execSQL("UPDATE transactions SET is_split = 0, split_group_id = NULL WHERE split_group_id = ?", arrayOf(id.toString()))
    }

    // CRUD SUBSCRIPTIONS
    fun getSubscriptions(): List<Subscription> {
        val list = mutableListOf<Subscription>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM subscriptions ORDER BY name ASC", null)
        while (cursor.moveToNext()) {
            list.add(cursorToSubscription(cursor))
        }
        cursor.close()
        return list
    }

    private fun cursorToSubscription(cursor: Cursor): Subscription {
        return Subscription(
            id = UUID.fromString(cursor.getString(cursor.getColumnIndexOrThrow("id"))),
            name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
            amount = cursor.getDouble(cursor.getColumnIndexOrThrow("amount")),
            billingCycle = BillingCycle.fromRaw(cursor.getString(cursor.getColumnIndexOrThrow("billing_cycle"))),
            renewalDate = cursor.getLong(cursor.getColumnIndexOrThrow("renewal_date")),
            accountId = cursor.getString(cursor.getColumnIndexOrThrow("account_id"))?.let { UUID.fromString(it) },
            isTrial = cursor.getInt(cursor.getColumnIndexOrThrow("is_trial")) == 1,
            trialEndDate = if (cursor.isNull(cursor.getColumnIndexOrThrow("trial_end_date"))) null else cursor.getLong(cursor.getColumnIndexOrThrow("trial_end_date")),
            url = cursor.getString(cursor.getColumnIndexOrThrow("url")),
            notes = cursor.getString(cursor.getColumnIndexOrThrow("notes")),
            isActive = cursor.getInt(cursor.getColumnIndexOrThrow("is_active")) == 1,
            reminderDaysBefore = cursor.getInt(cursor.getColumnIndexOrThrow("reminder_days_before")),
            icon = cursor.getString(cursor.getColumnIndexOrThrow("icon")),
            colorHex = cursor.getString(cursor.getColumnIndexOrThrow("color_hex")),
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at"))
        )
    }

    fun insertSubscription(sub: Subscription) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", sub.id.toString())
            put("name", sub.name)
            put("amount", sub.amount)
            put("billing_cycle", sub.billingCycle.rawValue)
            put("renewal_date", sub.renewalDate)
            put("account_id", sub.accountId?.toString())
            put("is_trial", if (sub.isTrial) 1 else 0)
            put("trial_end_date", sub.trialEndDate)
            put("url", sub.url)
            put("notes", sub.notes)
            put("is_active", if (sub.isActive) 1 else 0)
            put("reminder_days_before", sub.reminderDaysBefore)
            put("icon", sub.icon)
            put("color_hex", sub.colorHex)
            put("created_at", sub.createdAt)
        }
        db.insert("subscriptions", null, cv)
    }

    fun updateSubscription(sub: Subscription) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("name", sub.name)
            put("amount", sub.amount)
            put("billing_cycle", sub.billingCycle.rawValue)
            put("renewal_date", sub.renewalDate)
            put("account_id", sub.accountId?.toString())
            put("is_trial", if (sub.isTrial) 1 else 0)
            put("trial_end_date", sub.trialEndDate)
            put("url", sub.url)
            put("notes", sub.notes)
            put("is_active", if (sub.isActive) 1 else 0)
            put("reminder_days_before", sub.reminderDaysBefore)
            put("icon", sub.icon)
            put("color_hex", sub.colorHex)
        }
        db.update("subscriptions", cv, "id = ?", arrayOf(sub.id.toString()))
    }

    fun deleteSubscription(id: UUID) {
        val db = writableDatabase
        db.delete("subscriptions", "id = ?", arrayOf(id.toString()))
    }

    // USER SETTINGS
    fun getUserSettings(): UserSettings {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM user_settings LIMIT 1", null)
        val settings = if (cursor.moveToFirst()) {
            val tabsStr = cursor.getString(cursor.getColumnIndexOrThrow("nav_bar_tabs"))
            UserSettings(
                id = UUID.fromString(cursor.getString(cursor.getColumnIndexOrThrow("id"))),
                name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                country = cursor.getString(cursor.getColumnIndexOrThrow("country")),
                avatarAsset = cursor.getString(cursor.getColumnIndexOrThrow("avatar_asset")),
                photoData = cursor.getBlob(cursor.getColumnIndexOrThrow("photo_data")),
                defaultCurrency = cursor.getString(cursor.getColumnIndexOrThrow("default_currency")),
                navBarTabs = if (tabsStr.isEmpty()) emptyList() else tabsStr.split(","),
                hasCompletedOnboarding = cursor.getInt(cursor.getColumnIndexOrThrow("has_completed_onboarding")) == 1,
                createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at"))
            )
        } else {
            UserSettings()
        }
        cursor.close()
        return settings
    }

    fun updateUserSettings(settings: UserSettings) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("name", settings.name)
            put("country", settings.country)
            put("avatar_asset", settings.avatarAsset)
            put("photo_data", settings.photoData)
            put("default_currency", settings.defaultCurrency)
            put("nav_bar_tabs", settings.navBarTabs.joinToString(","))
            put("has_completed_onboarding", if (settings.hasCompletedOnboarding) 1 else 0)
        }
        db.update("user_settings", cv, "id = ?", arrayOf(settings.id.toString()))
    }

    // CLEAR ALL PRE-FILLED DUMMY DATA
    fun clearAllData() {
        // Set the shared pref to mark that user explicitly cleared the dummy data
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit().putBoolean(KEY_DUMMY_DATA_CLEARED, true).apply()

        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("transactions", null, null)
            db.delete("accounts", null, null)
            db.delete("debt_entries", null, null)
            db.delete("goals", null, null)
            db.delete("split_groups", null, null)
            db.delete("split_participants", null, null)
            db.delete("subscriptions", null, null)

            // Recreate clean Goal savings system account with 0 balance
            val cleanGoalSavings = Account(
                name = "Goal savings",
                type = AccountType.CUSTOM,
                balance = 0.0,
                icon = "archivebox",
                colorHex = "#34C759",
                isHidden = true
            )
            db.insert("accounts", null, ContentValues().apply {
                put("id", cleanGoalSavings.id.toString())
                put("name", cleanGoalSavings.name)
                put("type", cleanGoalSavings.type.rawValue)
                put("balance", cleanGoalSavings.balance)
                put("currency_code", cleanGoalSavings.currencyCode)
                put("icon", cleanGoalSavings.icon)
                put("color_hex", cleanGoalSavings.colorHex)
                put("is_archived", 0)
                put("is_hidden", 1)
                put("created_at", cleanGoalSavings.createdAt)
            })

            // Reset user settings name
            db.execSQL("UPDATE user_settings SET name = '', has_completed_onboarding = 0")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun clearDummyData() {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit().putBoolean(KEY_DUMMY_DATA_CLEARED, true).apply()

        val db = writableDatabase
        db.beginTransaction()
        try {
            // Delete dummy accounts
            db.delete("accounts", "name IN ('Checking', 'Savings', 'Credit Card', 'Goal savings')", null)

            // Recreate clean Goal savings system account with 0 balance
            val cleanGoalSavings = Account(
                name = "Goal savings",
                type = AccountType.CUSTOM,
                balance = 0.0,
                icon = "archivebox",
                colorHex = "#34C759",
                isHidden = true
            )
            db.insert("accounts", null, ContentValues().apply {
                put("id", cleanGoalSavings.id.toString())
                put("name", cleanGoalSavings.name)
                put("type", cleanGoalSavings.type.rawValue)
                put("balance", cleanGoalSavings.balance)
                put("currency_code", cleanGoalSavings.currencyCode)
                put("icon", cleanGoalSavings.icon)
                put("color_hex", cleanGoalSavings.colorHex)
                put("is_archived", 0)
                put("is_hidden", 1)
                put("created_at", cleanGoalSavings.createdAt)
            })

            // Delete dummy transactions
            db.delete("transactions", "title IN ('Monthly Salary', 'Apartment Rent', 'Whole Foods Market', 'Netflix Subscription', 'Starbucks Coffee')", null)

            // Delete dummy goals
            db.delete("goals", "title IN ('Japan Trip \uD83C\uDDEF\uD83C\uDDF5', 'Emergency Fund')", null)

            // Delete dummy subscriptions
            db.delete("subscriptions", "name IN ('Netflix', 'Spotify')", null)

            // Delete dummy debts
            db.delete("debt_entries", "person_name IN ('Mike', 'John')", null)

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun exportBackupJson(): String {
        val db = readableDatabase
        val backup = JSONObject()

        fun dumpTable(tableName: String): JSONArray {
            val array = JSONArray()
            val cursor = db.rawQuery("SELECT * FROM $tableName", null)
            val columnNames = cursor.columnNames
            while (cursor.moveToNext()) {
                val obj = JSONObject()
                for (i in 0 until cursor.columnCount) {
                    val name = columnNames[i]
                    if (cursor.isNull(i)) {
                        obj.put(name, JSONObject.NULL)
                    } else {
                        when (cursor.getType(i)) {
                            Cursor.FIELD_TYPE_INTEGER -> obj.put(name, cursor.getLong(i))
                            Cursor.FIELD_TYPE_FLOAT -> obj.put(name, cursor.getDouble(i))
                            Cursor.FIELD_TYPE_STRING -> obj.put(name, cursor.getString(i))
                            Cursor.FIELD_TYPE_BLOB -> {
                                val blob = cursor.getBlob(i)
                                val base64 = Base64.encodeToString(blob, Base64.DEFAULT)
                                obj.put(name, base64)
                            }
                        }
                    }
                }
                array.put(obj)
            }
            cursor.close()
            return array
        }

        backup.put("accounts", dumpTable("accounts"))
        backup.put("categories", dumpTable("categories"))
        backup.put("transactions", dumpTable("transactions"))
        backup.put("debt_entries", dumpTable("debt_entries"))
        backup.put("goals", dumpTable("goals"))
        backup.put("split_groups", dumpTable("split_groups"))
        backup.put("split_participants", dumpTable("split_participants"))
        backup.put("subscriptions", dumpTable("subscriptions"))
        backup.put("user_settings", dumpTable("user_settings"))

        return backup.toString()
    }

    fun importBackupJson(jsonStr: String): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val backup = JSONObject(jsonStr)

            val tables = listOf(
                "accounts",
                "categories",
                "transactions",
                "debt_entries",
                "goals",
                "split_groups",
                "split_participants",
                "subscriptions",
                "user_settings"
            )

            if (!backup.has("accounts") || !backup.has("user_settings")) {
                throw Exception("Invalid backup file: missing tables.")
            }

            for (table in tables) {
                db.delete(table, null, null)
            }

            for (table in tables) {
                if (!backup.has(table)) continue
                val array = backup.getJSONArray(table)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val cv = ContentValues()
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val value = obj.get(key)
                        if (value == JSONObject.NULL) {
                            cv.putNull(key)
                        } else if (value is Boolean) {
                            cv.put(key, if (value) 1 else 0)
                        } else if (value is Int) {
                            cv.put(key, value)
                        } else if (value is Long) {
                            cv.put(key, value)
                        } else if (value is Double) {
                            cv.put(key, value)
                        } else if (value is String) {
                            if (key == "photo_data") {
                                val bytes = Base64.decode(value, Base64.DEFAULT)
                                cv.put(key, bytes)
                            } else {
                                cv.put(key, value)
                            }
                        }
                    }
                    db.insert(table, null, cv)
                }
            }

            db.setTransactionSuccessful()
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        } finally {
            db.endTransaction()
        }
    }
}

