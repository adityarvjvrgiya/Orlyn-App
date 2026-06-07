package com.example.orlyn.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.orlyn.data.*
import com.example.orlyn.theme.*
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDialog(
    repository: DataRepository,
    editingTransaction: Transaction? = null,
    lockedType: TransactionType? = null,
    onDismiss: () -> Unit
) {
    val accounts by repository.accounts.collectAsState()
    val categories by repository.categories.collectAsState()
    val goals by repository.goals.collectAsState()

    var transactionType by remember { mutableStateOf(lockedType ?: editingTransaction?.type ?: TransactionType.EXPENSE) }
    val isTypeLocked = lockedType != null || editingTransaction != null
    var title by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    var selectedAccountId by remember { mutableStateOf<UUID?>(null) }
    var selectedCategoryId by remember { mutableStateOf<UUID?>(null) }
    var toAccountId by remember { mutableStateOf<UUID?>(null) } 

    // Expense toggles
    var isSplit by remember { mutableStateOf(false) }
    var participantsCsv by remember { mutableStateOf("") }

    var isLentOut by remember { mutableStateOf(false) }
    var lentToPerson by remember { mutableStateOf("") }
    var lentReason by remember { mutableStateOf("") }

    // Income toggles
    var isBorrowed by remember { mutableStateOf(false) }
    var borrowedFromPerson by remember { mutableStateOf("") }
    var borrowedReason by remember { mutableStateOf("") }

    // Goal savings transfer link
    var selectedGoalId by remember { mutableStateOf<UUID?>(null) }

    val filteredCategories = remember(categories, transactionType) {
        val catType = if (transactionType == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
        categories.filter { it.type == catType }
    }

    // Filter accounts: show Goal savings only for transfers
    val visibleAccounts = remember(accounts, transactionType) {
        if (transactionType == TransactionType.TRANSFER) {
            accounts.filter { !it.isArchived } // Show Goal savings
        } else {
            accounts.filter { !it.isArchived && !it.isHidden } // Hide Goal savings
        }
    }

    // Initialize selections if empty
    LaunchedEffect(visibleAccounts, filteredCategories) {
        if (selectedAccountId == null && visibleAccounts.isNotEmpty()) {
            selectedAccountId = visibleAccounts.firstOrNull { !it.isArchived && !it.isHidden }?.id ?: visibleAccounts.firstOrNull()?.id
        }
        if (selectedCategoryId == null && filteredCategories.isNotEmpty()) {
            selectedCategoryId = filteredCategories.firstOrNull()?.id
        }
        if (toAccountId == null && visibleAccounts.size > 1) {
            toAccountId = visibleAccounts.firstOrNull { it.id != selectedAccountId && !it.isArchived && !it.isHidden }?.id 
                ?: visibleAccounts.firstOrNull { it.id != selectedAccountId }?.id
        }
    }

    // Pre-populate if editing
    LaunchedEffect(editingTransaction) {
        if (editingTransaction != null) {
            title = editingTransaction.title
            amountStr = editingTransaction.amount.toString()
            note = editingTransaction.note
            selectedAccountId = editingTransaction.accountId
            selectedCategoryId = editingTransaction.categoryId
            toAccountId = editingTransaction.toAccountId
            transactionType = editingTransaction.type
            selectedGoalId = editingTransaction.linkedGoalId

            if (editingTransaction.isSplit && editingTransaction.splitGroupId != null) {
                isSplit = true
                val pts = repository.getSplitParticipants(editingTransaction.splitGroupId)
                participantsCsv = pts.map { it.name }.joinToString(", ")
            }

            if (editingTransaction.isDebtLinked && editingTransaction.linkedDebtEntryId != null) {
                val debt = repository.debts.value.firstOrNull { it.id == editingTransaction.linkedDebtEntryId }
                if (debt != null) {
                    if (debt.type == DebtType.LENT_OUT) {
                        isLentOut = true
                        lentToPerson = debt.personName
                        lentReason = debt.reason
                    } else {
                        isBorrowed = true
                        borrowedFromPerson = debt.personName
                        borrowedReason = debt.reason
                    }
                }
            }
        }
    }

    // Goal savings display check
    val showGoalSelector = remember(transactionType, selectedAccountId, toAccountId, accounts) {
        if (transactionType != TransactionType.TRANSFER) false else {
            val fromAcc = accounts.firstOrNull { it.id == selectedAccountId }
            val toAcc = accounts.firstOrNull { it.id == toAccountId }
            fromAcc?.isHidden == true || toAcc?.isHidden == true
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(cornerRadius = 24.dp)
                .background(Color(0xE00A0A0C))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val dialogTitle = when {
                    editingTransaction != null -> when (transactionType) {
                        TransactionType.EXPENSE -> "Edit Expense"
                        TransactionType.INCOME -> "Edit Income"
                        TransactionType.TRANSFER -> "Edit Transfer"
                    }
                    else -> when (transactionType) {
                        TransactionType.EXPENSE -> "Log Expense"
                        TransactionType.INCOME -> "Log Income"
                        TransactionType.TRANSFER -> "Log Transfer"
                    }
                }
                Text(
                    text = dialogTitle,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                // 1. Transaction Type Selector Segment (only if type is not locked)
                if (!isTypeLocked) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .padding(4.dp)
                    ) {
                        listOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER).forEach { type ->
                            val isSel = transactionType == type
                            val color = if (isSel) when (type) {
                                TransactionType.EXPENSE -> AccentRed
                                TransactionType.INCOME -> AccentGreen
                                TransactionType.TRANSFER -> AccentBlue
                            } else Color.Transparent

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(color)
                                    .clickable {
                                        transactionType = type
                                        isSplit = false
                                        isLentOut = false
                                        isBorrowed = false
                                        selectedGoalId = null
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(type.rawValue, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // 2. Form Inputs
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title", color = Color.White.copy(alpha = 0.6f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = AccentBlue,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Amount", color = Color.White.copy(alpha = 0.6f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = AccentBlue,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Account Selector
                Column {
                    Text(
                        text = if (transactionType == TransactionType.TRANSFER) "From Account" else "Account",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        visibleAccounts.forEach { acc ->
                            val isSel = selectedAccountId == acc.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) AccentBlue else Color.White.copy(alpha = 0.05f))
                                    .clickable { selectedAccountId = acc.id }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(acc.name, color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Destination Account (If transfer)
                if (transactionType == TransactionType.TRANSFER) {
                    Column {
                        Text("To Account", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            visibleAccounts.filter { it.id != selectedAccountId }.forEach { acc ->
                                val isSel = toAccountId == acc.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) AccentBlue else Color.White.copy(alpha = 0.05f))
                                        .clickable { toAccountId = acc.id }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(acc.name, color = Color.White, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Goal Selector (If transfer linked to Goal savings)
                if (showGoalSelector) {
                    Column {
                        val isWithdraw = accounts.firstOrNull { it.id == selectedAccountId }?.isHidden == true
                        Text(
                            text = if (isWithdraw) "Withdraw from Goal" else "Fund Goal",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            goals.filter { !it.isCompleted || it.id == selectedGoalId }.forEach { goal ->
                                val isSel = selectedGoalId == goal.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) AccentGreen else Color.White.copy(alpha = 0.05f))
                                        .clickable { selectedGoalId = goal.id }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(goal.title, color = Color.White, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Category Selector (If not a transfer)
                if (transactionType != TransactionType.TRANSFER) {
                    Column {
                        Text("Category", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            filteredCategories.forEach { cat ->
                                val isSel = selectedCategoryId == cat.id
                                val catColor = cat.colorHex.toColor()
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) catColor else Color.White.copy(alpha = 0.05f))
                                        .clickable { selectedCategoryId = cat.id }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(cat.name, color = Color.White, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note", color = Color.White.copy(alpha = 0.6f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = AccentBlue,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // 3. Expense Toggles
                if (transactionType == TransactionType.EXPENSE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Split this bill", color = Color.White, fontSize = 14.sp)
                        Switch(checked = isSplit, onCheckedChange = { isSplit = it })
                    }

                    if (isSplit) {
                        OutlinedTextField(
                            value = participantsCsv,
                            onValueChange = { participantsCsv = it },
                            label = { Text("Participants (e.g. Mike, John, Lisa)", color = Color.White.copy(alpha = 0.6f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = AccentBlue,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Lent out money", color = Color.White, fontSize = 14.sp)
                        Switch(checked = isLentOut, onCheckedChange = { isLentOut = it })
                    }

                    if (isLentOut) {
                        OutlinedTextField(
                            value = lentToPerson,
                            onValueChange = { lentToPerson = it },
                            label = { Text("Lent To (Person Name)", color = Color.White.copy(alpha = 0.6f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = AccentBlue,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = lentReason,
                            onValueChange = { lentReason = it },
                            label = { Text("Reason / Item", color = Color.White.copy(alpha = 0.6f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = AccentBlue,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 4. Income Toggles
                if (transactionType == TransactionType.INCOME) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Borrowed money", color = Color.White, fontSize = 14.sp)
                        Switch(checked = isBorrowed, onCheckedChange = { isBorrowed = it })
                    }

                    if (isBorrowed) {
                        OutlinedTextField(
                            value = borrowedFromPerson,
                            onValueChange = { borrowedFromPerson = it },
                            label = { Text("Borrowed From (Person Name)", color = Color.White.copy(alpha = 0.6f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = AccentBlue,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = borrowedReason,
                            onValueChange = { borrowedReason = it },
                            label = { Text("Reason / Item", color = Color.White.copy(alpha = 0.6f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = AccentBlue,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = Color.White.copy(alpha = 0.6f))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            val amount = amountStr.toDoubleOrNull() ?: 0.0

                            // Edit Mode Reversion
                            if (editingTransaction != null) {
                                repository.deleteTransaction(editingTransaction)
                                if (editingTransaction.isDebtLinked && editingTransaction.linkedDebtEntryId != null) {
                                    repository.deleteDebt(editingTransaction.linkedDebtEntryId)
                                }
                                if (editingTransaction.isSplit && editingTransaction.splitGroupId != null) {
                                    repository.deleteSplitGroup(editingTransaction.splitGroupId)
                                }
                            }

                            val txId = UUID.randomUUID()
                            var debtId: UUID? = null
                            var splitId: UUID? = null

                            // 1. Debt Entry creation
                            if (transactionType == TransactionType.EXPENSE && isLentOut && lentToPerson.isNotEmpty()) {
                                val dId = UUID.randomUUID()
                                val debt = DebtEntry(
                                    id = dId,
                                    personName = lentToPerson,
                                    amount = amount,
                                    type = DebtType.LENT_OUT,
                                    reason = lentReason,
                                    linkedAccountId = selectedAccountId,
                                    linkedTransactionId = txId
                                )
                                repository.addDebt(debt)
                                debtId = dId
                            } else if (transactionType == TransactionType.INCOME && isBorrowed && borrowedFromPerson.isNotEmpty()) {
                                val dId = UUID.randomUUID()
                                val debt = DebtEntry(
                                    id = dId,
                                    personName = borrowedFromPerson,
                                    amount = amount,
                                    type = DebtType.BORROWED,
                                    reason = borrowedReason,
                                    linkedAccountId = selectedAccountId,
                                    linkedTransactionId = txId
                                )
                                repository.addDebt(debt)
                                debtId = dId
                            }

                            // 2. Split Group creation
                            if (transactionType == TransactionType.EXPENSE && isSplit && participantsCsv.isNotEmpty()) {
                                val sId = UUID.randomUUID()
                                val names = participantsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                val divisor = names.size + 1 
                                val share = amount / divisor

                                val splitGroup = SplitGroup(
                                    id = sId,
                                    title = title,
                                    totalAmount = amount,
                                    paidByAccountId = selectedAccountId,
                                    linkedTransactionId = txId
                                )

                                val participants = names.map { name ->
                                    SplitParticipant(
                                        splitGroupId = sId,
                                        name = name,
                                        shareAmount = share
                                    )
                                }
                                repository.addSplitGroup(splitGroup, participants)
                                splitId = sId
                            }

                            // 3. Save Transaction
                            val transaction = Transaction(
                                id = txId,
                                title = title,
                                amount = amount,
                                type = transactionType,
                                note = note,
                                accountId = selectedAccountId,
                                categoryId = selectedCategoryId,
                                toAccountId = toAccountId,
                                isSplit = isSplit,
                                splitGroupId = splitId,
                                isDebtLinked = isLentOut || isBorrowed,
                                linkedDebtEntryId = debtId,
                                isGoalLinked = showGoalSelector && selectedGoalId != null,
                                linkedGoalId = if (showGoalSelector) selectedGoalId else null
                            )
                            repository.addTransaction(transaction)

                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
                    ) {
                        Text(if (editingTransaction != null) "Save Changes" else "Save Transaction")
                    }
                }
            }
        }
    }
}
