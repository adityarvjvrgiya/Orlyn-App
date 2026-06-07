package com.example.orlyn.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Dialog
import com.example.orlyn.BalanceSheet
import com.example.orlyn.Goals
import androidx.navigation3.runtime.NavKey
import com.example.orlyn.Renewals
import com.example.orlyn.Settings
import com.example.orlyn.data.*
import com.example.orlyn.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    repository: DataRepository,
    onNavigateTo: (NavKey) -> Unit,
    onAddTransaction: (TransactionType) -> Unit,
    onEditTransaction: (Transaction) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accounts by repository.accounts.collectAsState()
    val transactions by repository.transactions.collectAsState()
    val debts by repository.debts.collectAsState()
    val userSettings by repository.userSettings.collectAsState()
    val goals by repository.goals.collectAsState()
    val categories by repository.categories.collectAsState()

    var showingInsights by remember { mutableStateOf(false) }

    // Net worth computation matching iOS
    val netWorth = remember(accounts, debts) {
        val accountsBalance = accounts.sumOf { it.balance }
        val unsettledLentOut = debts.filter { it.type == DebtType.LENT_OUT && !it.isSettled }.sumOf { it.amount }
        val unsettledBorrowed = debts.filter { it.type == DebtType.BORROWED && !it.isSettled }.sumOf { it.amount }
        accountsBalance + unsettledLentOut - unsettledBorrowed
    }

    val recentTransactions = remember(transactions) {
        transactions.take(5)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 90.dp) // Leave room for floating tab bar
    ) {
        // 1. Header Section
        HeaderSection(
            userSettings = userSettings,
            onProfileClick = { onNavigateTo(Settings) },
            onInsightsClick = { showingInsights = true }
        )

        // 2. Net Worth Card
        BalanceCard(
            netWorth = netWorth,
            transactions = transactions,
            currencyCode = userSettings.defaultCurrency
        )

        // 3. Quick Action Pills
        QuickLogSection(onAddClick = onAddTransaction)

        // 4. Accounts Horizontal list
        AccountsSection(
            accounts = accounts,
            onManageClick = { onNavigateTo(Settings) },
            currencyCode = userSettings.defaultCurrency
        )

        // 5. Finance Hub Grid
        FinanceHubSection(onNavigateTo = onNavigateTo)

        // 6. Recent ledger
        RecentSection(
            transactions = recentTransactions,
            categories = categories,
            currencyCode = userSettings.defaultCurrency,
            onSeeAllClick = {}, // Tab switching handled in MainScreen
            onEditTransaction = onEditTransaction,
            onDeleteTransaction = { repository.deleteTransaction(it) }
        )
    }

    if (showingInsights) {
        InsightsDialog(
            transactions = transactions,
            accounts = accounts,
            goals = goals,
            onDismiss = { showingInsights = false }
        )
    }
}

@Composable
fun HeaderSection(
    userSettings: UserSettings,
    onProfileClick: () -> Unit,
    onInsightsClick: () -> Unit
) {
    val calendar = Calendar.getInstance()
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour in 0..11 -> "Good Morning"
        hour in 12..16 -> "Good Afternoon"
        else -> "Good Evening"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Sparkles AI Button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AccentPurple.copy(alpha = 0.15f))
                    .clickable { onInsightsClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "AI Insights",
                    tint = AccentPurple,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = "$greeting,",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 13.sp
                )
                Text(
                    text = "${userSettings.name.ifEmpty { "User" }} 👋",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Profile settings avatar representation
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .clickable { onProfileClick() },
            contentAlignment = Alignment.Center
        ) {
            val emoji = when (userSettings.avatarAsset) {
                "memoji_1" -> "🦊"
                "memoji_2" -> "🐵"
                "memoji_3" -> "🧔"
                "memoji_4" -> "👱‍♀️"
                "memoji_5" -> "🧕"
                else -> ""
            }
            if (emoji.isNotEmpty()) {
                Text(
                    text = emoji,
                    fontSize = 22.sp
                )
            } else {
                Text(
                    text = userSettings.name.take(1).uppercase(Locale.ROOT).ifEmpty { "U" },
                    color = AccentBlue,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun BalanceCard(
    netWorth: Double,
    transactions: List<Transaction>,
    currencyCode: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .frostedGlass(cornerRadius = 24.dp)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "NET WORTH",
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 11.sp,
            letterSpacing = 1.5.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = formatCurrency(netWorth, currencyCode),
            color = Color.White,
            fontSize = 38.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Custom Sparkline Chart representing historical net worth
        SparklineChart(
            netWorth = netWorth,
            transactions = transactions,
            modifier = Modifier
                .fillMaxWidth()
                .height(65.dp)
        )
    }
}

@Composable
fun SparklineChart(
    netWorth: Double,
    transactions: List<Transaction>,
    modifier: Modifier = Modifier
) {
    // Generate past 7 days historical net worth
    val historicalData = remember(netWorth, transactions) {
        val data = mutableListOf<Double>()
        var currentNW = netWorth
        val calendar = Calendar.getInstance()
        
        for (i in 0 until 7) {
            data.add(currentNW)
            val dayStart = calendar.apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            // Net change for this day
            val netChange = transactions.filter { tx ->
                val txCal = Calendar.getInstance().apply { timeInMillis = tx.date }
                txCal.get(Calendar.YEAR) == calendar.get(Calendar.YEAR) &&
                txCal.get(Calendar.DAY_OF_YEAR) == calendar.get(Calendar.DAY_OF_YEAR)
            }.sumOf { tx ->
                if (tx.type == TransactionType.TRANSFER || tx.isDebtLinked) 0.0
                else if (tx.type == TransactionType.INCOME) tx.amount
                else -tx.amount
            }

            currentNW -= netChange
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        data.reversed()
    }

    Canvas(modifier = modifier) {
        if (historicalData.size < 2) return@Canvas
        val minVal = historicalData.minOrNull() ?: 0.0
        val maxVal = historicalData.maxOrNull() ?: 1.0
        val range = if (maxVal - minVal == 0.0) 1.0 else maxVal - minVal

        val points = historicalData.mapIndexed { idx, valOf ->
            val x = (size.width / 6f) * idx
            val y = size.height - ((valOf - minVal) / range * size.height).toFloat()
            Offset(x, y)
        }

        // Draw Area Gradient
        val areaPath = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val cpX = prev.x + (curr.x - prev.x) / 2f
                cubicTo(cpX, prev.y, cpX, curr.y, curr.x, curr.y)
            }
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
                colors = listOf(AccentGreen.copy(alpha = 0.45f), Color.Transparent)
            )
        )

        // Draw Bezier Line
        val linePath = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val cpX = prev.x + (curr.x - prev.x) / 2f
                cubicTo(cpX, prev.y, cpX, curr.y, curr.x, curr.y)
            }
        }
        drawPath(
            path = linePath,
            brush = Brush.linearGradient(
                colors = listOf(Color.White, AccentGreen, AccentGreen.copy(alpha = 0.5f))
            ),
            style = Stroke(
                width = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun QuickLogSection(onAddClick: (TransactionType) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Quick Log",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionPill(
                icon = Icons.Default.Add,
                label = "Expense",
                isAccent = true,
                onClick = { onAddClick(TransactionType.EXPENSE) },
                modifier = Modifier.weight(1f)
            )
            QuickActionPill(
                icon = Icons.Default.KeyboardArrowDown,
                label = "Income",
                isAccent = false,
                onClick = { onAddClick(TransactionType.INCOME) },
                modifier = Modifier.weight(1f)
            )
            QuickActionPill(
                icon = Icons.Default.Refresh,
                label = "Transfer",
                isAccent = false,
                onClick = { onAddClick(TransactionType.TRANSFER) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun QuickActionPill(
    icon: ImageVector,
    label: String,
    isAccent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (isAccent) AccentGreen else Color.White.copy(alpha = 0.08f))
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun AccountsSection(
    accounts: List<Account>,
    onManageClick: () -> Unit,
    currencyCode: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "My Accounts",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Manage",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 13.sp,
                modifier = Modifier.clickable { onManageClick() }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        val visibleAccounts = accounts.filter { !it.isArchived && !it.isHidden }
        if (visibleAccounts.isEmpty()) {
            Text(
                text = "No accounts configured.",
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(visibleAccounts) { account ->
                    AccountCard(account = account, currencyCode = currencyCode)
                }
            }
        }
    }
}

@Composable
fun AccountCard(account: Account, currencyCode: String) {
    val parsedColor = remember(account.colorHex) { account.colorHex.toColor() }

    Column(
        modifier = Modifier
            .width(120.dp)
            .frostedGlass(cornerRadius = 18.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Icon Badge matching iOS GlassIconBadge
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(parsedColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = getIconVector(account.icon),
                contentDescription = account.name,
                tint = parsedColor,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column {
            Text(
                text = account.name,
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp,
                maxLines = 1
            )
            Text(
                text = formatCurrency(account.balance, currencyCode),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun FinanceHubSection(onNavigateTo: (NavKey) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Text(
            text = "Finance Hub",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                HubCard(
                    title = "Renewals",
                    icon = Icons.Default.Refresh,
                    color = AccentPurple,
                    onClick = { onNavigateTo(Renewals) }
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                HubCard(
                    title = "Goals",
                    icon = Icons.Default.Star,
                    color = AccentGreen,
                    onClick = { onNavigateTo(Goals) }
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                HubCard(
                    title = "Balance",
                    icon = Icons.Default.AccountBalanceWallet,
                    color = AccentOrange,
                    onClick = { onNavigateTo(BalanceSheet) }
                )
            }
        }
    }
}

@Composable
fun HubCard(
    title: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .frostedGlass(cornerRadius = 18.dp)
            .clickable { onClick() }
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
        }

        Text(
            text = title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun RecentSection(
    transactions: List<Transaction>,
    categories: List<Category>,
    currencyCode: String,
    onSeeAllClick: () -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onDeleteTransaction: (Transaction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recent",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "See all",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 13.sp,
                modifier = Modifier.clickable { onSeeAllClick() }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (transactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No transactions yet.",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 13.sp
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                transactions.forEach { tx ->
                    TransactionRow(
                        tx = tx,
                        categories = categories,
                        currencyCode = currencyCode,
                        onLongClick = { onEditTransaction(tx) },
                        onDelete = { onDeleteTransaction(tx) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionRow(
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
            Row(verticalAlignment = Alignment.CenterVertically) {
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

                Column {
                    Text(
                        text = tx.title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(tx.date)),
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 11.sp
                    )
                }
            }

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

@Composable
fun InsightsDialog(
    transactions: List<Transaction>,
    accounts: List<Account>,
    goals: List<Goal>,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(cornerRadius = 24.dp)
                .background(Color(0xE00A0A0C)) // Dynamic blur fallback
                .padding(24.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Insights",
                            tint = AccentPurple,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Orlyn Intelligence",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Build a few rule-based mock insights matching OrlynIntelligence on iOS
                val insights = remember(transactions, accounts, goals) {
                    val list = mutableListOf<Triple<String, String, Color>>()
                    if (accounts.isNotEmpty()) {
                        val maxAcc = accounts.maxByOrNull { it.balance }
                        if (maxAcc != null && maxAcc.balance > 5000) {
                            list.add(Triple("High Liquidity", "Your account '${maxAcc.name}' has surplus reserves. Consider sweeping it into savings goals.", AccentBlue))
                        }
                    }
                    if (goals.any { !it.isCompleted }) {
                        val active = goals.first { !it.isCompleted }
                        list.add(Triple("Savings Goal Tracker", "You need ${String.format("%.1f", active.dailySavingsNeeded)} INR daily savings to achieve '${active.title}' on schedule.", AccentGreen))
                    }
                    if (transactions.filter { it.type == TransactionType.EXPENSE }.size > 3) {
                        list.add(Triple("Spending Frequency", "Expense patterns show frequent coffee/food logs. Consolidation could save up to 12% monthly.", AccentYellow))
                    }
                    if (list.isEmpty()) {
                        list.add(Triple("Insights Seeded", "Start logging daily transactions to train the Orlyn smart rules framework and unlock analytics alerts.", AccentPurple))
                    }
                    list
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    insights.forEach { ins ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tintedGlass(ins.third, cornerRadius = 14.dp)
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(ins.third.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = ins.first,
                                    tint = ins.third,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = ins.first,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = ins.second,
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Common formatting helper supporting user currency configurations
 */
fun formatCurrency(amount: Double, code: String): String {
    val symbol = when (code) {
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        else -> "₹" // Default INR
    }
    return "$symbol " + String.format("%,.2f", amount)
}
