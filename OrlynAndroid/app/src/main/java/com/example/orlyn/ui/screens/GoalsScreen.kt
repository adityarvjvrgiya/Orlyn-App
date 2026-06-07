package com.example.orlyn.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.orlyn.data.DataRepository
import com.example.orlyn.data.Goal
import com.example.orlyn.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun GoalsScreen(
    repository: DataRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val goals by repository.goals.collectAsState()
    val userSettings by repository.userSettings.collectAsState()

    var showingAddGoal by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<Goal?>(null) }
    var selectedGoalForDeposit by remember { mutableStateOf<Goal?>(null) }

    val activeGoals = remember(goals) { goals.filter { !it.isCompleted } }
    val completedGoals = remember(goals) { goals.filter { it.isCompleted } }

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
                text = "Savings Goals",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = {
                editingGoal = null
                showingAddGoal = true
            }) {
                Icon(Icons.Default.Add, contentDescription = "Add Goal", tint = AccentGreen)
            }
        }

        if (activeGoals.isEmpty() && completedGoals.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No active savings goals. Tap + to create one.",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 14.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(activeGoals) { goal ->
                    GoalCard(
                        goal = goal,
                        currencyCode = userSettings.defaultCurrency,
                        onClick = { selectedGoalForDeposit = goal },
                        onEdit = {
                            editingGoal = goal
                            showingAddGoal = true
                        },
                        onDelete = { repository.deleteGoal(goal.id) }
                    )
                }

                if (completedGoals.isNotEmpty()) {
                    item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
                        Text(
                            text = "Completed Goals",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                        )
                    }

                    items(completedGoals) { goal ->
                        GoalCard(
                            goal = goal,
                            currencyCode = userSettings.defaultCurrency,
                            onClick = {},
                            onEdit = {
                                editingGoal = goal
                                showingAddGoal = true
                            },
                            onDelete = { repository.deleteGoal(goal.id) }
                        )
                    }
                }
            }
        }
    }

    if (showingAddGoal) {
        AddGoalDialog(
            editingGoal = editingGoal,
            onDismiss = { showingAddGoal = false },
            onSave = { title, target, deadline ->
                if (editingGoal != null) {
                    val updatedGoal = editingGoal!!.copy(
                        title = title,
                        targetAmount = target,
                        deadline = deadline,
                        isCompleted = editingGoal!!.savedAmount >= target
                    )
                    repository.updateGoal(updatedGoal)
                } else {
                    val newGoal = Goal(
                        title = title,
                        targetAmount = target,
                        deadline = deadline
                    )
                    repository.addGoal(newGoal)
                }
                showingAddGoal = false
            }
        )
    }

    if (selectedGoalForDeposit != null) {
        val currentGoal = selectedGoalForDeposit!!
        DepositDialog(
            goal = currentGoal,
            currencyCode = userSettings.defaultCurrency,
            onDismiss = { selectedGoalForDeposit = null },
            onSave = { amount ->
                val updated = currentGoal.copy(
                    savedAmount = currentGoal.savedAmount + amount,
                    isCompleted = (currentGoal.savedAmount + amount) >= currentGoal.targetAmount
                )
                repository.updateGoal(updated)
                selectedGoalForDeposit = null
            }
        )
    }
}

@Composable
fun GoalCard(
    goal: Goal,
    currencyCode: String,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val color = remember(goal.colorHex) { goal.colorHex.toColor() }
    val progressPercent = (goal.progress * 100).toInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(cornerRadius = 20.dp)
            .clickable { onClick() }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(14.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onEdit, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = AccentRed.copy(alpha = 0.4f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Custom progress ring
        Box(
            modifier = Modifier.size(76.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = Color.White.copy(alpha = 0.05f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = (goal.progress * 360f).toFloat(),
                    useCenter = false,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Text(
                text = "$progressPercent%",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = goal.title,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = "${formatCurrency(goal.savedAmount, currencyCode)} / ${formatCurrency(goal.targetAmount, currencyCode)}",
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 10.sp,
            maxLines = 1
        )

        if (!goal.isCompleted && goal.daysRemaining > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Need ${formatCurrency(goal.dailySavingsNeeded, currencyCode)}/day",
                    color = AccentGreen,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddGoalDialog(
    editingGoal: Goal? = null,
    onDismiss: () -> Unit,
    onSave: (String, Double, Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var targetStr by remember { mutableStateOf("") }

    var endDay by remember { mutableStateOf("1") }
    var endMonth by remember { mutableStateOf("12") }
    var endYear by remember { mutableStateOf("2026") }

    LaunchedEffect(editingGoal) {
        if (editingGoal != null) {
            title = editingGoal.title
            targetStr = editingGoal.targetAmount.toString()

            val cal = Calendar.getInstance().apply { timeInMillis = editingGoal.deadline }
            endDay = cal.get(Calendar.DAY_OF_MONTH).toString()
            endMonth = (cal.get(Calendar.MONTH) + 1).toString()
            endYear = cal.get(Calendar.YEAR).toString()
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
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = if (editingGoal != null) "Edit Savings Goal" else "Create Savings Goal",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal Title (e.g. Japan Trip 🇯🇵)", color = Color.White.copy(alpha = 0.6f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = AccentGreen,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = targetStr,
                    onValueChange = { targetStr = it },
                    label = { Text("Target Amount", color = Color.White.copy(alpha = 0.6f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = AccentGreen,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Goal Target Deadline Date Input
                Column {
                    Text("Goal Target Date", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = endDay,
                            onValueChange = { endDay = it },
                            label = { Text("DD", color = Color.White.copy(alpha = 0.4f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endMonth,
                            onValueChange = { endMonth = it },
                            label = { Text("MM", color = Color.White.copy(alpha = 0.4f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endYear,
                            onValueChange = { endYear = it },
                            label = { Text("YYYY", color = Color.White.copy(alpha = 0.4f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.weight(1.5f)
                        )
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
                            val target = targetStr.toDoubleOrNull() ?: 0.0

                            val cal = Calendar.getInstance().apply {
                                set(Calendar.YEAR, endYear.toIntOrNull() ?: 2026)
                                set(Calendar.MONTH, (endMonth.toIntOrNull() ?: 12) - 1)
                                set(Calendar.DAY_OF_MONTH, endDay.toIntOrNull() ?: 1)
                            }
                            val deadline = cal.timeInMillis

                            onSave(title, target, deadline)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
fun DepositDialog(
    goal: Goal,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var amountStr by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(cornerRadius = 24.dp)
                .background(Color(0xE00A0A0C))
                .padding(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Add Funds to '${goal.title}'", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)

                Text(
                    text = "Goal Target: ${formatCurrency(goal.targetAmount, currencyCode)}\nRemaining: ${formatCurrency(goal.remainingAmount, currencyCode)}",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp
                )

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Amount to Deposit", color = Color.White.copy(alpha = 0.6f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = AccentGreen,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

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
                            onSave(amt)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
                    ) {
                        Text("Deposit")
                    }
                }
            }
        }
    }
}
