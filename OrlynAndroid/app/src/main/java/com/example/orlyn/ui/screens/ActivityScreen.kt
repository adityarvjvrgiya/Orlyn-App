package com.example.orlyn.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.IntOffset
import com.example.orlyn.data.DataRepository
import com.example.orlyn.data.Transaction
import com.example.orlyn.data.TransactionType
import com.example.orlyn.data.Category
import com.example.orlyn.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun ActivityScreen(
    repository: DataRepository,
    onEditTransaction: (Transaction) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val transactions by repository.transactions.collectAsState()
    val categories by repository.categories.collectAsState()
    val userSettings by repository.userSettings.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<TransactionType?>(null) } // null = All
    var editingTransaction by remember { mutableStateOf<Transaction?>(null) }

    // Compute monthly aggregation
    val totalIn = remember(transactions) {
        transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    }
    val totalOut = remember(transactions) {
        transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    }
    val netAmount = totalIn - totalOut

    // Filter transactions
    val filteredTransactions = remember(transactions, searchQuery, selectedTypeFilter) {
        transactions.filter { tx ->
            val matchesSearch = tx.title.contains(searchQuery, ignoreCase = true) ||
                    tx.note.contains(searchQuery, ignoreCase = true)
            val matchesFilter = selectedTypeFilter == null || tx.type == selectedTypeFilter
            matchesSearch && matchesFilter
        }
    }

    // Group transactions by date string
    val groupedTransactions = remember(filteredTransactions) {
        filteredTransactions.groupBy { tx ->
            SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date(tx.date))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(bottom = 12.dp) // Padded correctly without excessive double padding
    ) {
        Text(
            text = "Activity",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // 1. Summary Bar
        SummaryBar(
            totalIn = totalIn,
            totalOut = totalOut,
            net = netAmount,
            currencyCode = userSettings.defaultCurrency
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Search Box
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search transactions...", color = Color.White.copy(alpha = 0.4f)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = Color.White.copy(alpha = 0.6f)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = Color.White.copy(alpha = 0.04f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
                focusedBorderColor = AccentBlue.copy(alpha = 0.4f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 3. Filter Toggle Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                label = "All",
                isSelected = selectedTypeFilter == null,
                onClick = { selectedTypeFilter = null }
            )
            FilterChip(
                label = "Expenses",
                isSelected = selectedTypeFilter == TransactionType.EXPENSE,
                onClick = { selectedTypeFilter = TransactionType.EXPENSE }
            )
            FilterChip(
                label = "Incomes",
                isSelected = selectedTypeFilter == TransactionType.INCOME,
                onClick = { selectedTypeFilter = TransactionType.INCOME }
            )
            FilterChip(
                label = "Transfers",
                isSelected = selectedTypeFilter == TransactionType.TRANSFER,
                onClick = { selectedTypeFilter = TransactionType.TRANSFER }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4. Ledger list grouped by day headers
        if (groupedTransactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No matching transactions found.",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                groupedTransactions.forEach { (dateHeader, txs) ->
                    item {
                        Text(
                            text = dateHeader,
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    items(txs) { tx ->
                        LedgerRow(
                            tx = tx,
                            categories = categories,
                            currencyCode = userSettings.defaultCurrency,
                            onLongClick = { editingTransaction = tx },
                            onDelete = { repository.deleteTransaction(tx) }
                        )
                    }
                }
            }
        }
    }

    if (editingTransaction != null) {
        TransactionDialog(
            repository = repository,
            editingTransaction = editingTransaction,
            onDismiss = { editingTransaction = null }
        )
    }
}

@Composable
fun SummaryBar(
    totalIn: Double,
    totalOut: Double,
    net: Double,
    currencyCode: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(cornerRadius = 20.dp)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Text("TOTAL IN", color = Color.White.copy(alpha = 0.5f), fontSize = 9.sp, letterSpacing = 1.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(formatCurrency(totalIn, currencyCode), color = AccentGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Box(modifier = Modifier.width(1.dp).height(30.dp).background(Color.White.copy(alpha = 0.1f)))
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Text("TOTAL OUT", color = Color.White.copy(alpha = 0.5f), fontSize = 9.sp, letterSpacing = 1.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(formatCurrency(totalOut, currencyCode), color = AccentRed, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Box(modifier = Modifier.width(1.dp).height(30.dp).background(Color.White.copy(alpha = 0.1f)))
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Text("NET POSITION", color = Color.White.copy(alpha = 0.5f), fontSize = 9.sp, letterSpacing = 1.sp)
            Spacer(modifier = Modifier.height(2.dp))
            val netColor = if (net >= 0) AccentGreen else AccentRed
            Text(formatCurrency(net, currencyCode), color = netColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun FilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) AccentBlue else Color.White.copy(alpha = 0.05f))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LedgerRow(
    tx: Transaction,
    categories: List<Category>,
    currencyCode: String,
    onLongClick: () -> Unit,
    onDelete: () -> Unit
) {
    val category = remember(categories, tx.categoryId) {
        categories.firstOrNull { it.id == tx.categoryId }
    }
    val color = remember(category, tx.type) {
        category?.colorHex?.toColor() ?: tx.type.colorHex.toColor()
    }
    val iconVec = remember(category) {
        getIconVector(category?.icon ?: tx.type.icon)
    }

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
                        imageVector = iconVec,
                        contentDescription = tx.title,
                        tint = color,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tx.title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    if (tx.note.isNotEmpty()) {
                        Text(
                            text = tx.note,
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sign = when (tx.type) {
                    TransactionType.EXPENSE -> "-"
                    TransactionType.INCOME -> "+"
                    TransactionType.TRANSFER -> ""
                }
                val amountColor = when (tx.type) {
                    TransactionType.EXPENSE -> AccentRed
                    TransactionType.INCOME -> AccentGreen
                    TransactionType.TRANSFER -> AccentBlue
                }
                Text(
                    text = "$sign${formatCurrency(tx.amount, currencyCode)}",
                    color = amountColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
