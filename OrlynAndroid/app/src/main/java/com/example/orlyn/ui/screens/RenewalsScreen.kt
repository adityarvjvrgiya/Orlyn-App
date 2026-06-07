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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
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
import com.example.orlyn.data.Account
import com.example.orlyn.data.BillingCycle
import com.example.orlyn.data.DataRepository
import com.example.orlyn.data.Subscription
import com.example.orlyn.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun RenewalsScreen(
    repository: DataRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subscriptions by repository.subscriptions.collectAsState()
    val accounts by repository.accounts.collectAsState()
    val userSettings by repository.userSettings.collectAsState()

    var showingAddSub by remember { mutableStateOf(false) }
    var editingSubscription by remember { mutableStateOf<Subscription?>(null) }

    // Total monthly cost aggregation
    val totalMonthlyCost = remember(subscriptions) {
        subscriptions.filter { it.isActive }.sumOf { sub ->
            val amt = sub.amount
            when (sub.billingCycle) {
                BillingCycle.WEEKLY -> amt * 4.33
                BillingCycle.MONTHLY -> amt
                BillingCycle.QUARTERLY -> amt / 3.0
                BillingCycle.YEARLY -> amt / 12.0
                BillingCycle.CUSTOM -> amt // Fallback
            }
        }
    }

    val upcomingRenewals = remember(subscriptions) {
        subscriptions.filter { it.isActive && it.isRenewalApproaching }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SystemBackground)
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 40.dp)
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
                text = "Subscriptions",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = {
                editingSubscription = null
                showingAddSub = true
            }) {
                Icon(Icons.Default.Add, contentDescription = "Add Subscription", tint = AccentGreen)
            }
        }

        // 1. Monthly Cost Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .frostedGlass(cornerRadius = 24.dp)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "ESTIMATED MONTHLY COST",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 10.sp,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                formatCurrency(totalMonthlyCost, userSettings.defaultCurrency),
                color = AccentPurple,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // 2. Upcoming alerts section
        if (upcomingRenewals.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Upcoming Renewals",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                upcomingRenewals.forEach { sub ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tintedGlass(AccentPink, cornerRadius = 16.dp)
                            .padding(12.dp)
                            .clickable {
                                editingSubscription = sub
                                showingAddSub = true
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(AccentPink.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = AccentPink,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(sub.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Renews in ${sub.daysUntilRenewal} days", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                            }
                        }

                        Text(
                            formatCurrency(sub.amount, userSettings.defaultCurrency),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 3. Active subscription list
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            "Active Subscriptions",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (subscriptions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No subscriptions registered.", color = Color.White.copy(alpha = 0.4f), fontSize = 14.sp)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                subscriptions.forEach { sub ->
                    SubscriptionRow(
                        sub = sub,
                        currencyCode = userSettings.defaultCurrency,
                        onLongClick = {
                            editingSubscription = sub
                            showingAddSub = true
                        },
                        onDelete = { repository.deleteSubscription(sub.id) }
                    )
                }
            }
        }
    }

    if (showingAddSub) {
        AddSubscriptionDialog(
            accounts = accounts,
            editingSubscription = editingSubscription,
            onDismiss = { showingAddSub = false },
            onSave = { name, amount, cycle, date, accountId, isTrial, trialDate ->
                if (editingSubscription != null) {
                    val updatedSub = editingSubscription!!.copy(
                        name = name,
                        amount = amount,
                        billingCycle = cycle,
                        renewalDate = date,
                        accountId = accountId,
                        isTrial = isTrial,
                        trialEndDate = trialDate
                    )
                    repository.updateSubscription(updatedSub)
                } else {
                    val newSub = Subscription(
                        name = name,
                        amount = amount,
                        billingCycle = cycle,
                        renewalDate = date,
                        accountId = accountId,
                        isTrial = isTrial,
                        trialEndDate = trialDate
                    )
                    repository.addSubscription(newSub)
                }
                showingAddSub = false
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SubscriptionRow(
    sub: Subscription,
    currencyCode: String,
    onLongClick: () -> Unit,
    onDelete: () -> Unit
) {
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
                val color = remember(sub.colorHex) { sub.colorHex.toColor() }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = sub.name,
                        tint = color,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(sub.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    val renewalLabel = if (sub.isTrial && sub.trialEndDate != null) {
                        "Trial ends ${SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(sub.trialEndDate))}"
                    } else {
                        "${sub.billingCycle.rawValue} • Renews ${SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(sub.renewalDate))}"
                    }
                    Text(
                        text = renewalLabel,
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 11.sp
                    )
                }
            }

            Text(
                formatCurrency(sub.amount, currencyCode),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSubscriptionDialog(
    accounts: List<Account>,
    editingSubscription: Subscription? = null,
    onDismiss: () -> Unit,
    onSave: (String, Double, BillingCycle, Long, UUID?, Boolean, Long?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var selectedCycle by remember { mutableStateOf(BillingCycle.MONTHLY) }
    var selectedAccountId by remember { mutableStateOf<UUID?>(null) }

    // Start / Renewal Date fields
    var startDay by remember { mutableStateOf("1") }
    var startMonth by remember { mutableStateOf("6") }
    var startYear by remember { mutableStateOf("2026") }

    // Trial Mode Toggles
    var isTrial by remember { mutableStateOf(false) }
    var trialDay by remember { mutableStateOf("1") }
    var trialMonth by remember { mutableStateOf("7") }
    var trialYear by remember { mutableStateOf("2026") }

    LaunchedEffect(editingSubscription) {
        if (editingSubscription != null) {
            name = editingSubscription.name
            amountStr = editingSubscription.amount.toString()
            selectedCycle = editingSubscription.billingCycle
            selectedAccountId = editingSubscription.accountId
            isTrial = editingSubscription.isTrial

            val cal = Calendar.getInstance().apply { timeInMillis = editingSubscription.renewalDate }
            startDay = cal.get(Calendar.DAY_OF_MONTH).toString()
            startMonth = (cal.get(Calendar.MONTH) + 1).toString()
            startYear = cal.get(Calendar.YEAR).toString()

            editingSubscription.trialEndDate?.let {
                val tCal = Calendar.getInstance().apply { timeInMillis = it }
                trialDay = tCal.get(Calendar.DAY_OF_MONTH).toString()
                trialMonth = (tCal.get(Calendar.MONTH) + 1).toString()
                trialYear = tCal.get(Calendar.YEAR).toString()
            }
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
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (editingSubscription != null) "Edit Subscription" else "New Subscription",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Subscription Name", color = Color.White.copy(alpha = 0.6f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = AccentPurple,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Billing Cost", color = Color.White.copy(alpha = 0.6f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = AccentPurple,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Billing Cycle horizontal selection
                Column {
                    Text("Billing Cycle", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(BillingCycle.WEEKLY, BillingCycle.MONTHLY, BillingCycle.QUARTERLY, BillingCycle.YEARLY).forEach { cycle ->
                            val isSel = selectedCycle == cycle
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) AccentPurple else Color.White.copy(alpha = 0.05f))
                                    .clickable { selectedCycle = cycle }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(cycle.rawValue, color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Start/Renewal Date input
                Column {
                    Text("Start / Renewal Date", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startDay,
                            onValueChange = { startDay = it },
                            label = { Text("DD", color = Color.White.copy(alpha = 0.4f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = startMonth,
                            onValueChange = { startMonth = it },
                            label = { Text("MM", color = Color.White.copy(alpha = 0.4f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = startYear,
                            onValueChange = { startYear = it },
                            label = { Text("YYYY", color = Color.White.copy(alpha = 0.4f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.weight(1.5f)
                        )
                    }
                }

                // Trial option Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("This is a Free Trial", color = Color.White, fontSize = 14.sp)
                    Switch(checked = isTrial, onCheckedChange = { isTrial = it })
                }

                // Trial end date input
                if (isTrial) {
                    Column {
                        Text("Trial Ending Date", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = trialDay,
                                onValueChange = { trialDay = it },
                                label = { Text("DD", color = Color.White.copy(alpha = 0.4f)) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = trialMonth,
                                onValueChange = { trialMonth = it },
                                label = { Text("MM", color = Color.White.copy(alpha = 0.4f)) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = trialYear,
                                onValueChange = { trialYear = it },
                                label = { Text("YYYY", color = Color.White.copy(alpha = 0.4f)) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                modifier = Modifier.weight(1.5f)
                            )
                        }
                    }
                }

                // Account Selection
                Column {
                    Text("Pay From Account", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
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

                            // Calculate renewal date
                            val cal = Calendar.getInstance().apply {
                                set(Calendar.YEAR, startYear.toIntOrNull() ?: 2026)
                                set(Calendar.MONTH, (startMonth.toIntOrNull() ?: 6) - 1)
                                set(Calendar.DAY_OF_MONTH, startDay.toIntOrNull() ?: 1)
                            }
                            val date = cal.timeInMillis

                            // Calculate trial date
                            val trialDate = if (isTrial) {
                                val tCal = Calendar.getInstance().apply {
                                    set(Calendar.YEAR, trialYear.toIntOrNull() ?: 2026)
                                    set(Calendar.MONTH, (trialMonth.toIntOrNull() ?: 7) - 1)
                                    set(Calendar.DAY_OF_MONTH, trialDay.toIntOrNull() ?: 1)
                                }
                                tCal.timeInMillis
                            } else null

                            onSave(name, amt, selectedCycle, date, selectedAccountId, isTrial, trialDate)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentPurple)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}
