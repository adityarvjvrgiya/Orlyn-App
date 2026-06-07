package com.example.orlyn.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orlyn.data.*
import com.example.orlyn.theme.*
import java.util.Calendar

@Composable
fun AnalyticsScreen(
    repository: DataRepository,
    modifier: Modifier = Modifier
) {
    val transactions by repository.transactions.collectAsState()
    val categories by repository.categories.collectAsState()
    val userSettings by repository.userSettings.collectAsState()

    var timeRangeIndex by remember { mutableStateOf(1) } // 0 = Week, 1 = Month, 2 = Year
    val timeRanges = listOf("Week", "Month", "Year")

    // Filter transactions based on selected range
    val rangeTransactions = remember(transactions, timeRangeIndex) {
        val calendar = Calendar.getInstance()
        val limit = when (timeRangeIndex) {
            0 -> calendar.apply { add(Calendar.DAY_OF_YEAR, -7) }.timeInMillis
            1 -> calendar.apply { add(Calendar.MONTH, -1) }.timeInMillis
            else -> calendar.apply { add(Calendar.YEAR, -1) }.timeInMillis
        }
        transactions.filter { it.date >= limit }
    }

    // Expense breakdown by category
    val expenseBreakdown = remember(rangeTransactions, categories) {
        val expenses = rangeTransactions.filter { it.type == TransactionType.EXPENSE }
        val categoryTotals = mutableMapOf<Category?, Double>()
        for (tx in expenses) {
            val cat = categories.firstOrNull { it.id == tx.categoryId }
            categoryTotals[cat] = (categoryTotals[cat] ?: 0.0) + tx.amount
        }
        categoryTotals.entries.sortedByDescending { it.value }
    }

    val totalExpenses = remember(rangeTransactions) {
        rangeTransactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    }
    val totalIncome = remember(rangeTransactions) {
        rangeTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    }
    val savingsRate = remember(totalExpenses, totalIncome) {
        if (totalIncome <= 0.0) 0 else {
            val rate = ((totalIncome - totalExpenses) / totalIncome) * 100
            Math.max(rate.toInt(), 0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 90.dp) // Space for bottom bar
    ) {
        Text(
            text = "Analytics",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // 1. Time Range Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            timeRanges.forEachIndexed { index, label ->
                val isSelected = timeRangeIndex == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) AccentBlue else Color.Transparent)
                        .clickable { timeRangeIndex = index }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Summary Metric Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .frostedGlass(cornerRadius = 16.dp)
                    .padding(14.dp)
            ) {
                Text("TOTAL SPENT", color = Color.White.copy(alpha = 0.5f), fontSize = 9.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(formatCurrency(totalExpenses, userSettings.defaultCurrency), color = AccentRed, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .frostedGlass(cornerRadius = 16.dp)
                    .padding(14.dp)
            ) {
                Text("SAVINGS RATE", color = Color.White.copy(alpha = 0.5f), fontSize = 9.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text("$savingsRate %", color = AccentGreen, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3. Custom Donut Chart
        if (totalExpenses > 0) {
            Text(
                text = "Expense Breakdown",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(cornerRadius = 20.dp)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DonutChart(
                    breakdown = expenseBreakdown,
                    total = totalExpenses,
                    modifier = Modifier
                        .size(160.dp)
                        .padding(12.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Mini legend matching segment colors
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    expenseBreakdown.take(4).forEach { (cat, amt) ->
                        val color = cat?.colorHex?.toColor() ?: Color.Gray
                        val pct = ((amt / totalExpenses) * 100).toInt()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = cat?.name ?: "Other",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$pct% (${formatCurrency(amt, userSettings.defaultCurrency)})",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 4. Top Burn Categories List
        Text(
            text = "Top Burn Categories",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (expenseBreakdown.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No expense logs for this period.", color = Color.White.copy(alpha = 0.4f), fontSize = 14.sp)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                expenseBreakdown.forEachIndexed { rank, entry ->
                    val cat = entry.key
                    val amt = entry.value
                    val ratio = (amt / totalExpenses).toFloat()
                    val color = cat?.colorHex?.toColor() ?: Color.Gray

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .frostedGlass(cornerRadius = 16.dp)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${rank + 1}",
                            color = Color.White.copy(alpha = 0.3f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(20.dp)
                        )

                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = cat?.name,
                                tint = color,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = cat?.name ?: "Other",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = formatCurrency(amt, userSettings.defaultCurrency),
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))

                            // Proportional Bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.05f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(color)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DonutChart(
    breakdown: List<Map.Entry<Category?, Double>>,
    total: Double,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        var startAngle = -90f
        val diameter = Math.min(size.width, size.height)

        for (entry in breakdown) {
            val sweepAngle = ((entry.value / total) * 360f).toFloat()
            val color = entry.key?.colorHex?.toColor() ?: Color.Gray

            drawArc(
                color = color,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = true,
                size = Size(diameter, diameter)
            )
            startAngle += sweepAngle
        }

        // Draw inner cutout to form a Donut Chart
        val innerRadius = diameter * 0.72f
        val offset = (diameter - innerRadius) / 2f
        drawCircle(
            color = SystemBackground,
            radius = innerRadius / 2f,
            center = Offset(offset + innerRadius / 2f, offset + innerRadius / 2f)
        )
    }
}
