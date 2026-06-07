package com.example.orlyn.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

interface DataRepository {
    val accounts: StateFlow<List<Account>>
    val transactions: StateFlow<List<Transaction>>
    val categories: StateFlow<List<Category>>
    val goals: StateFlow<List<Goal>>
    val subscriptions: StateFlow<List<Subscription>>
    val debts: StateFlow<List<DebtEntry>>
    val splitGroups: StateFlow<List<SplitGroup>>
    val userSettings: StateFlow<UserSettings>

    fun refreshAll()
    fun clearAll()
    fun clearDummyData()
    fun addAccount(account: Account)
    fun updateAccount(account: Account)
    fun deleteAccount(id: UUID)
    fun addTransaction(tx: Transaction)
    fun deleteTransaction(tx: Transaction)
    fun addCategory(category: Category)
    fun deleteCategory(id: UUID)
    fun addGoal(goal: Goal)
    fun updateGoal(goal: Goal)
    fun deleteGoal(id: UUID)
    fun addSubscription(sub: Subscription)
    fun updateSubscription(sub: Subscription)
    fun deleteSubscription(id: UUID)
    fun addDebt(debt: DebtEntry)
    fun settleDebt(debtId: UUID, accountId: UUID?, categoryId: UUID?)
    fun deleteDebt(id: UUID)
    fun addSplitGroup(group: SplitGroup, participants: List<SplitParticipant>)
    fun getSplitParticipants(groupId: UUID): List<SplitParticipant>
    fun markSplitParticipantPaid(participantId: UUID, hasPaid: Boolean, groupId: UUID)
    fun deleteSplitGroup(id: UUID)
    fun updateUserSettings(settings: UserSettings)
    fun backupData(): String
    fun restoreData(jsonStr: String): Boolean
}

class DefaultDataRepository(private val dbHelper: DbHelper) : DataRepository {

    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    override val accounts = _accounts.asStateFlow()

    private val _transactions = MutableStateFlow<List<Transaction>>(emptyList())
    override val transactions = _transactions.asStateFlow()

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    override val categories = _categories.asStateFlow()

    private val _goals = MutableStateFlow<List<Goal>>(emptyList())
    override val goals = _goals.asStateFlow()

    private val _subscriptions = MutableStateFlow<List<Subscription>>(emptyList())
    override val subscriptions = _subscriptions.asStateFlow()

    private val _debts = MutableStateFlow<List<DebtEntry>>(emptyList())
    override val debts = _debts.asStateFlow()

    private val _splitGroups = MutableStateFlow<List<SplitGroup>>(emptyList())
    override val splitGroups = _splitGroups.asStateFlow()

    private val _userSettings = MutableStateFlow<UserSettings>(UserSettings())
    override val userSettings = _userSettings.asStateFlow()

    init {
        dbHelper.seedDummyDataIfEmpty()
        refreshAll()
    }

    override fun refreshAll() {
        _accounts.value = dbHelper.getAccounts()
        _transactions.value = dbHelper.getTransactions()
        _categories.value = dbHelper.getCategories()
        _goals.value = dbHelper.getGoals()
        _subscriptions.value = dbHelper.getSubscriptions()
        _debts.value = dbHelper.getDebts()
        _splitGroups.value = dbHelper.getSplitGroups()
        _userSettings.value = dbHelper.getUserSettings()
    }

    override fun clearAll() {
        dbHelper.clearAllData()
        refreshAll()
    }

    override fun clearDummyData() {
        dbHelper.clearDummyData()
        refreshAll()
    }

    override fun addAccount(account: Account) {
        dbHelper.insertAccount(account)
        refreshAll()
    }

    override fun updateAccount(account: Account) {
        dbHelper.updateAccount(account)
        refreshAll()
    }

    override fun deleteAccount(id: UUID) {
        dbHelper.deleteAccount(id)
        refreshAll()
    }

    override fun addTransaction(tx: Transaction) {
        dbHelper.insertTransaction(tx)
        refreshAll()
    }

    override fun deleteTransaction(tx: Transaction) {
        dbHelper.deleteTransaction(tx)
        refreshAll()
    }

    override fun addCategory(category: Category) {
        dbHelper.insertCategory(category)
        refreshAll()
    }

    override fun deleteCategory(id: UUID) {
        dbHelper.deleteCategory(id)
        refreshAll()
    }

    override fun addGoal(goal: Goal) {
        dbHelper.insertGoal(goal)
        refreshAll()
    }

    override fun updateGoal(goal: Goal) {
        dbHelper.updateGoal(goal)
        refreshAll()
    }

    override fun deleteGoal(id: UUID) {
        dbHelper.deleteGoal(id)
        refreshAll()
    }

    override fun addSubscription(sub: Subscription) {
        dbHelper.insertSubscription(sub)
        refreshAll()
    }

    override fun updateSubscription(sub: Subscription) {
        dbHelper.updateSubscription(sub)
        refreshAll()
    }

    override fun deleteSubscription(id: UUID) {
        dbHelper.deleteSubscription(id)
        refreshAll()
    }

    override fun addDebt(debt: DebtEntry) {
        dbHelper.insertDebt(debt)
        refreshAll()
    }

    override fun settleDebt(debtId: UUID, accountId: UUID?, categoryId: UUID?) {
        dbHelper.settleDebt(debtId, accountId, categoryId)
        refreshAll()
    }

    override fun deleteDebt(id: UUID) {
        dbHelper.deleteDebt(id)
        refreshAll()
    }

    override fun addSplitGroup(group: SplitGroup, participants: List<SplitParticipant>) {
        dbHelper.insertSplitGroup(group, participants)
        refreshAll()
    }

    override fun getSplitParticipants(groupId: UUID): List<SplitParticipant> {
        return dbHelper.getSplitParticipants(groupId)
    }

    override fun markSplitParticipantPaid(participantId: UUID, hasPaid: Boolean, groupId: UUID) {
        dbHelper.updateSplitParticipantPaidStatus(participantId, hasPaid)
        refreshAll()
    }

    override fun deleteSplitGroup(id: UUID) {
        dbHelper.deleteSplitGroup(id)
        refreshAll()
    }

    override fun updateUserSettings(settings: UserSettings) {
        dbHelper.updateUserSettings(settings)
        refreshAll()
    }

    override fun backupData(): String {
        return dbHelper.exportBackupJson()
    }

    override fun restoreData(jsonStr: String): Boolean {
        val success = dbHelper.importBackupJson(jsonStr)
        if (success) {
            refreshAll()
        }
        return success
    }
}
