package com.example.orlyn.data

import java.util.UUID

enum class AccountType(val rawValue: String) {
    CASH("Cash"),
    BANK("Bank"),
    CREDIT_CARD("Credit Card"),
    UPI_WALLET("UPI / Wallet"),
    CUSTOM("Custom");

    val defaultIcon: String
        get() = when (this) {
            CASH -> "banknote"
            BANK -> "building_columns"
            CREDIT_CARD -> "credit_card"
            UPI_WALLET -> "iphone"
            CUSTOM -> "wallet"
        }

    companion object {
        fun fromRaw(raw: String): AccountType =
            values().firstOrNull { it.rawValue.lowercase() == raw.lowercase() } ?: CUSTOM
    }
}

data class Account(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val type: AccountType,
    val balance: Double = 0.0,
    val currencyCode: String = "INR",
    val icon: String = type.defaultIcon,
    val colorHex: String = "#007AFF",
    val isArchived: Boolean = false,
    val isHidden: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

enum class CategoryType(val rawValue: String) {
    EXPENSE("Expense"),
    INCOME("Income");

    companion object {
        fun fromRaw(raw: String): CategoryType =
            values().firstOrNull { it.rawValue.lowercase() == raw.lowercase() } ?: EXPENSE
    }
}

data class Category(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val icon: String = "tag",
    val colorHex: String = "#007AFF",
    val type: CategoryType,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
) {
    companion object {
        val defaultExpenseCategories = listOf(
            Triple("Food & Dining", "fork_knife", "#FF9500"),
            Triple("Transport", "car", "#007AFF"),
            Triple("Shopping", "bag", "#FF2D55"),
            Triple("Entertainment", "tv", "#AF52DE"),
            Triple("Bills & Utilities", "bolt", "#FFCC00"),
            Triple("Health", "heart", "#FF3B30"),
            Triple("Education", "book", "#5856D6"),
            Triple("Groceries", "cart", "#34C759"),
            Triple("Rent", "house", "#FF6B35"),
            Triple("Travel", "airplane", "#00C7BE"),
            Triple("Subscriptions", "arrow_2_squarepath", "#FF375F"),
            Triple("Other", "ellipsis", "#8E8E93")
        )

        val defaultIncomeCategories = listOf(
            Triple("Salary", "briefcase", "#34C759"),
            Triple("Freelance", "laptopcomputer", "#007AFF"),
            Triple("Investment", "chart_line", "#AF52DE"),
            Triple("Gift", "gift", "#FF9500"),
            Triple("Refund", "arrow_uturn", "#00C7BE"),
            Triple("Other", "ellipsis", "#8E8E93")
        )
    }
}

enum class TransactionType(val rawValue: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    TRANSFER("Transfer");

    val icon: String
        get() = when (this) {
            EXPENSE -> "arrow_up_right"
            INCOME -> "arrow_down_left"
            TRANSFER -> "arrow_left_right"
        }

    val colorHex: String
        get() = when (this) {
            EXPENSE -> "#FF3B30"
            INCOME -> "#34C759"
            TRANSFER -> "#007AFF"
        }

    companion object {
        fun fromRaw(raw: String): TransactionType =
            values().firstOrNull { it.rawValue.lowercase() == raw.lowercase() } ?: EXPENSE
    }
}

data class Transaction(
    val id: UUID = UUID.randomUUID(),
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val date: Long = System.currentTimeMillis(),
    val note: String = "",
    val accountId: UUID?,
    val categoryId: UUID?,
    val toAccountId: UUID? = null, // For transfers
    val isSplit: Boolean = false,
    val splitGroupId: UUID? = null,
    val isDebtLinked: Boolean = false,
    val linkedDebtEntryId: UUID? = null,
    val isGoalLinked: Boolean = false,
    val linkedGoalId: UUID? = null
)

enum class DebtType(val rawValue: String) {
    LENT_OUT("Lent Out"),
    BORROWED("Borrowed");

    val icon: String
        get() = when (this) {
            LENT_OUT -> "arrow_up_forward_circle"
            BORROWED -> "arrow_down_backward_circle"
        }

    val colorHex: String
        get() = when (this) {
            LENT_OUT -> "#FF3B30"
            BORROWED -> "#34C759"
        }

    companion object {
        fun fromRaw(raw: String): DebtType =
            values().firstOrNull { it.rawValue.lowercase() == raw.lowercase() } ?: LENT_OUT
    }
}

data class DebtEntry(
    val id: UUID = UUID.randomUUID(),
    val personName: String,
    val phoneNumber: String = "",
    val contactIdentifier: String = "",
    val amount: Double,
    val type: DebtType,
    val reason: String = "",
    val date: Long = System.currentTimeMillis(),
    val dueDate: Long? = null,
    val linkedAccountId: UUID? = null,
    val linkedTransactionId: UUID? = null,
    val isSettled: Boolean = false,
    val settledDate: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class Goal(
    val id: UUID = UUID.randomUUID(),
    val title: String,
    val targetAmount: Double,
    val savedAmount: Double = 0.0,
    val deadline: Long,
    val icon: String = "target",
    val colorHex: String = "#34C759",
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val progress: Double
        get() = if (targetAmount > 0) Math.min(savedAmount / targetAmount, 1.0) else 0.0

    val remainingAmount: Double
        get() = Math.max(targetAmount - savedAmount, 0.0)

    val daysRemaining: Int
        get() {
            val diff = deadline - System.currentTimeMillis()
            return Math.max((diff / (1000 * 60 * 60 * 24)).toInt(), 0)
        }

    val dailySavingsNeeded: Double
        get() {
            val days = daysRemaining
            return if (days > 0) remainingAmount / days else remainingAmount
        }
}

data class SplitGroup(
    val id: UUID = UUID.randomUUID(),
    val title: String,
    val totalAmount: Double,
    val date: Long = System.currentTimeMillis(),
    val paidByAccountId: UUID? = null,
    val linkedTransactionId: UUID? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class SplitParticipant(
    val id: UUID = UUID.randomUUID(),
    val splitGroupId: UUID,
    val name: String,
    val phoneNumber: String = "",
    val contactIdentifier: String = "",
    val shareAmount: Double,
    val hasPaid: Boolean = false,
    val paidDate: Long? = null
)

enum class BillingCycle(val rawValue: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    YEARLY("Yearly"),
    CUSTOM("Custom");

    companion object {
        fun fromRaw(raw: String): BillingCycle =
            values().firstOrNull { it.rawValue.lowercase() == raw.lowercase() } ?: MONTHLY
    }
}

data class Subscription(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val amount: Double,
    val billingCycle: BillingCycle,
    val renewalDate: Long,
    val accountId: UUID?,
    val isTrial: Boolean = false,
    val trialEndDate: Long? = null,
    val url: String = "",
    val notes: String = "",
    val isActive: Boolean = true,
    val reminderDaysBefore: Int = 10,
    val icon: String = "arrow_2_squarepath",
    val colorHex: String = "#FF375F",
    val createdAt: Long = System.currentTimeMillis()
) {
    val daysUntilRenewal: Int
        get() {
            val diff = renewalDate - System.currentTimeMillis()
            return (diff / (1000 * 60 * 60 * 24)).toInt()
        }

    val isRenewalApproaching: Boolean
        get() {
            val days = daysUntilRenewal
            return days in 0..reminderDaysBefore
        }

    val daysUntilTrialEnd: Int?
        get() {
            if (!isTrial || trialEndDate == null) return null
            val diff = trialEndDate - System.currentTimeMillis()
            return (diff / (1000 * 60 * 60 * 24)).toInt()
        }
}

data class UserSettings(
    val id: UUID = UUID.randomUUID(),
    val name: String = "",
    val country: String = "United States",
    val avatarAsset: String = "memoji_1",
    val photoData: ByteArray? = null,
    val defaultCurrency: String = "INR",
    val navBarTabs: List<String> = listOf("home", "activity", "analytics", "profile"),
    val hasCompletedOnboarding: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
