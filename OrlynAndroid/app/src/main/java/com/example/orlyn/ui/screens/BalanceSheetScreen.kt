package com.example.orlyn.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Dialog
import com.example.orlyn.data.*
import com.example.orlyn.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun BalanceSheetScreen(
    repository: DataRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val debts by repository.debts.collectAsState()
    val accounts by repository.accounts.collectAsState()
    val categories by repository.categories.collectAsState()
    val userSettings by repository.userSettings.collectAsState()

    var activeTab by remember { mutableStateOf(0) } // 0 = Active, 1 = Settled
    var showingAddDebt by remember { mutableStateOf(false) }
    var editingDebt by remember { mutableStateOf<DebtEntry?>(null) }
    var selectedDebtForSettlement by remember { mutableStateOf<DebtEntry?>(null) }

    // Net metrics
    val totalLent = remember(debts) {
        debts.filter { it.type == DebtType.LENT_OUT && !it.isSettled }.sumOf { it.amount }
    }
    val totalBorrowed = remember(debts) {
        debts.filter { it.type == DebtType.BORROWED && !it.isSettled }.sumOf { it.amount }
    }
    val netPosition = totalLent - totalBorrowed

    val filteredDebts = remember(debts, activeTab) {
        debts.filter { if (activeTab == 0) !it.isSettled else it.isSettled }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SystemBackground)
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        // Sleek Custom Header (Replaces thick TopAppBar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = "Balance Sheet",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = {
                editingDebt = null
                showingAddDebt = true
            }) {
                Icon(Icons.Default.Add, contentDescription = "Add Debt", tint = AccentGreen)
            }
        }

        // 1. Net Position Hero Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .frostedGlass(cornerRadius = 24.dp)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "NET POSITION",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 10.sp,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            val netColor = if (netPosition >= 0) AccentGreen else AccentRed
            Text(
                formatCurrency(netPosition, userSettings.defaultCurrency),
                color = netColor,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("LENT OUT", color = Color.White.copy(alpha = 0.4f), fontSize = 9.sp)
                    Text(formatCurrency(totalLent, userSettings.defaultCurrency), color = AccentRed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color.White.copy(alpha = 0.1f)))
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("BORROWED", color = Color.White.copy(alpha = 0.4f), fontSize = 9.sp)
                    Text(formatCurrency(totalBorrowed, userSettings.defaultCurrency), color = AccentGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2. Segmented tab Active | Settled
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .padding(4.dp)
        ) {
            listOf("Active", "Settled").forEachIndexed { idx, label ->
                val isSel = activeTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSel) AccentBlue else Color.Transparent)
                        .clickable { activeTab = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = Color.White, fontSize = 13.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3. List
        if (filteredDebts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("No entries in this section.", color = Color.White.copy(alpha = 0.4f), fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredDebts) { debt ->
                    DebtRow(
                        debt = debt,
                        currencyCode = userSettings.defaultCurrency,
                        onSettleClick = { selectedDebtForSettlement = debt },
                        onLongClick = {
                            editingDebt = debt
                            showingAddDebt = true
                        },
                        onDelete = { repository.deleteDebt(debt.id) }
                    )
                }
            }
        }
    }

    if (showingAddDebt) {
        AddDebtDialog(
            accounts = accounts,
            editingDebt = editingDebt,
            onDismiss = { showingAddDebt = false },
            onSave = { person, amount, type, reason, accountId ->
                if (editingDebt != null) {
                    repository.deleteDebt(editingDebt!!.id)
                    val updatedDebt = editingDebt!!.copy(
                        personName = person,
                        amount = amount,
                        type = type,
                        reason = reason,
                        linkedAccountId = accountId
                    )
                    repository.addDebt(updatedDebt)
                } else {
                    val newDebt = DebtEntry(
                        personName = person,
                        amount = amount,
                        type = type,
                        reason = reason,
                        linkedAccountId = accountId
                    )
                    repository.addDebt(newDebt)
                }
                showingAddDebt = false
            }
        )
    }

    if (selectedDebtForSettlement != null) {
        val currentDebt = selectedDebtForSettlement!!
        SettleDebtConfirmationDialog(
            debt = currentDebt,
            accounts = accounts,
            categories = categories,
            onDismiss = { selectedDebtForSettlement = null },
            onConfirm = { accountId, categoryId ->
                repository.settleDebt(currentDebt.id, accountId, categoryId)
                selectedDebtForSettlement = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DebtRow(
    debt: DebtEntry,
    currencyCode: String,
    onSettleClick: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit
) {
    val color = remember(debt.type) { debt.type.colorHex.toColor() }

    val swipeOffset = remember { Animatable(0f) }
    val density = LocalDensity.current
    val maxRevealPx = remember { with(density) { 80.dp.toPx() } }
    val scope = rememberCoroutineScope()
    val revealRatio = (kotlin.math.abs(swipeOffset.value) / maxRevealPx).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(16.dp))
    ) {
        val swipeWidth = with(density) { kotlin.math.abs(swipeOffset.value).toDp() }
        // Red delete button revealed behind the sliding row
        if (swipeWidth > 1.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(swipeWidth)
                    .background(AccentRed)
                    .clickable {
                        scope.launch {
                            swipeOffset.snapTo(0f)
                        }
                        onDelete()
                    },
                contentAlignment = Alignment.Center
            ) {
                if (swipeWidth > 30.dp) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = Color.White,
                        modifier = Modifier.graphicsLayer {
                            alpha = ((swipeWidth.value - 30f) / 50f).coerceIn(0f, 1f)
                        }
                    )
                }
            }
        }

        // Foreground content sliding left
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(swipeOffset.value.roundToInt(), 0) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val targetOffset = (swipeOffset.value + dragAmount).coerceIn(-maxRevealPx * 1.2f, 0f)
                            scope.launch {
                                swipeOffset.snapTo(targetOffset)
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                if (swipeOffset.value < -maxRevealPx / 2f) {
                                    swipeOffset.animateTo(-maxRevealPx, spring(stiffness = Spring.StiffnessMedium))
                                } else {
                                    swipeOffset.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                swipeOffset.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                            }
                        }
                    )
                }
                .frostedGlass(cornerRadius = 16.dp)
                .combinedClickable(
                    onClick = {
                        if (swipeOffset.value != 0f) {
                            scope.launch {
                                swipeOffset.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                            }
                        }
                    },
                    onLongClick = onLongClick
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (debt.type == DebtType.LENT_OUT) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${debt.personName} (${debt.type.rawValue})",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = if (debt.reason.isNotEmpty()) debt.reason else "No description",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = formatCurrency(debt.amount, currencyCode),
                    color = color,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                if (!debt.isSettled) {
                    IconButton(
                        onClick = onSettleClick,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(AccentGreen.copy(alpha = 0.15f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Settle",
                            tint = AccentGreen,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDebtDialog(
    accounts: List<Account>,
    editingDebt: DebtEntry? = null,
    onDismiss: () -> Unit,
    onSave: (String, Double, DebtType, String, UUID?) -> Unit
) {
    var person by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(DebtType.LENT_OUT) }
    var reason by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf<UUID?>(null) }

    LaunchedEffect(editingDebt) {
        if (editingDebt != null) {
            person = editingDebt.personName
            amountStr = editingDebt.amount.toString()
            selectedType = editingDebt.type
            reason = editingDebt.reason
            selectedAccountId = editingDebt.linkedAccountId
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(cornerRadius = 24.dp)
                .background(Color(0xE00A0A0C))
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (editingDebt != null) "Edit Asset / Liability" else "Log Asset / Liability",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .padding(4.dp)
                ) {
                    listOf(DebtType.LENT_OUT, DebtType.BORROWED).forEach { type ->
                        val isSel = selectedType == type
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) AccentBlue else Color.Transparent)
                                .clickable { selectedType = type }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(type.rawValue, color = Color.White, fontSize = 12.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = person,
                    onValueChange = { person = it },
                    label = { Text("Person's Name", color = Color.White.copy(alpha = 0.6f)) },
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

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (e.g. Lunch, Ticket)", color = Color.White.copy(alpha = 0.6f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = AccentBlue,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Column {
                    Text("Link Account", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        accounts.filter { !it.isArchived && !it.isHidden }.forEach { acc ->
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
                            val amt = amountStr.toDoubleOrNull() ?: 0.0
                            onSave(person, amt, selectedType, reason, selectedAccountId)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
fun SettleDebtConfirmationDialog(
    debt: DebtEntry,
    accounts: List<Account>,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onConfirm: (UUID?, UUID?) -> Unit
) {
    var selectedAccountId by remember { mutableStateOf<UUID?>(null) }
    var selectedCategoryId by remember { mutableStateOf<UUID?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(cornerRadius = 24.dp)
                .background(Color(0xE00A0A0C))
                .padding(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Confirm Settlement", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "You are marking settlement with ${debt.personName} for ${debt.amount} INR. A matching ledger transaction will be logged.",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp
                )

                // Account Selection
                Column {
                    Text("Select Settlement Account", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        accounts.filter { !it.isArchived && !it.isHidden }.forEach { acc ->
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

                // Category Selection
                val defaultSettleType = if (debt.type == DebtType.LENT_OUT) CategoryType.INCOME else CategoryType.EXPENSE
                Column {
                    Text("Select Transaction Category", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.filter { it.type == defaultSettleType }.forEach { cat ->
                            val isSel = selectedCategoryId == cat.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) AccentBlue else Color.White.copy(alpha = 0.05f))
                                    .clickable { selectedCategoryId = cat.id }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(cat.name, color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = Color.White.copy(alpha = 0.6f))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = { onConfirm(selectedAccountId, selectedCategoryId) },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
                    ) {
                        Text("Confirm Settle")
                    }
                }
            }
        }
    }
}
