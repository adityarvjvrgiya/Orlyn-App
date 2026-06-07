package com.example.orlyn.ui.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavKey
import com.example.orlyn.data.DataRepository
import com.example.orlyn.data.Transaction
import com.example.orlyn.data.TransactionType
import com.example.orlyn.theme.SystemBackground
import com.example.orlyn.theme.frostedGlass
import com.example.orlyn.ui.screens.*

@Composable
fun MainScreen(
    repository: DataRepository,
    onNavigateTo: (NavKey) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }
    var showingAddTransactionType by remember { mutableStateOf<TransactionType?>(null) }
    var editingTransaction by remember { mutableStateOf<Transaction?>(null) }

    Scaffold(
        bottomBar = {
            GlassTabBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )
        },
        containerColor = SystemBackground,
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> HomeScreen(
                    repository = repository,
                    onNavigateTo = onNavigateTo,
                    onAddTransaction = { type -> showingAddTransactionType = type },
                    onEditTransaction = { tx -> editingTransaction = tx }
                )
                1 -> ActivityScreen(
                    repository = repository,
                    onEditTransaction = { tx -> editingTransaction = tx }
                )
                2 -> SharedScreen(
                    repository = repository,
                    onNavigateTo = onNavigateTo
                )
                3 -> AnalyticsScreen(
                    repository = repository
                )
                4 -> BalanceSheetScreen(
                    repository = repository,
                    onBack = { selectedTab = 0 }
                )
            }
        }
    }

    if (showingAddTransactionType != null || editingTransaction != null) {
        TransactionDialog(
            repository = repository,
            editingTransaction = editingTransaction,
            lockedType = showingAddTransactionType,
            onDismiss = {
                showingAddTransactionType = null
                editingTransaction = null
            }
        )
    }
}

@Composable
fun GlassTabBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(64.dp)
            .frostedGlass(cornerRadius = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            TabItem(
                icon = Icons.Default.Home,
                label = "Home",
                isSelected = selectedTab == 0,
                onClick = { onTabSelected(0) }
            )
            TabItem(
                icon = Icons.AutoMirrored.Filled.List,
                label = "Activity",
                isSelected = selectedTab == 1,
                onClick = { onTabSelected(1) }
            )
            TabItem(
                icon = Icons.Default.Share,
                label = "Shared",
                isSelected = selectedTab == 2,
                onClick = { onTabSelected(2) }
            )
            TabItem(
                icon = Icons.Default.ShowChart,
                label = "Statistics",
                isSelected = selectedTab == 3,
                onClick = { onTabSelected(3) }
            )
            TabItem(
                icon = Icons.Default.AccountBalanceWallet,
                label = "Balance",
                isSelected = selectedTab == 4,
                onClick = { onTabSelected(4) }
            )
        }
    }
}

@Composable
fun TabItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) Color.White else Color.White.copy(alpha = 0.4f),
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = label,
            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.4f),
            fontSize = 9.sp
        )
    }
}
