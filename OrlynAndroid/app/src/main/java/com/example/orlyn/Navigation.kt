package com.example.orlyn

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.orlyn.data.DbHelper
import com.example.orlyn.data.DefaultDataRepository
import com.example.orlyn.ui.main.MainScreen
import com.example.orlyn.ui.screens.BalanceSheetScreen
import com.example.orlyn.ui.screens.GoalsScreen
import com.example.orlyn.ui.screens.RenewalsScreen
import com.example.orlyn.ui.screens.SettingsScreen
import com.example.orlyn.ui.screens.SplitTicketScreen
import java.util.UUID

@Composable
fun MainNavigation() {
    val context = LocalContext.current
    val dbHelper = remember { DbHelper(context) }
    val repository = remember { DefaultDataRepository(dbHelper) }
    val backStack = rememberNavBackStack(Main)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<Main> {
                MainScreen(
                    repository = repository,
                    onNavigateTo = { navKey -> backStack.add(navKey) },
                    modifier = Modifier.fillMaxSize()
                )
            }
            entry<Renewals> {
                RenewalsScreen(
                    repository = repository,
                    onBack = { backStack.removeLastOrNull() }
                )
            }
            entry<Goals> {
                GoalsScreen(
                    repository = repository,
                    onBack = { backStack.removeLastOrNull() }
                )
            }
            entry<BalanceSheet> {
                BalanceSheetScreen(
                    repository = repository,
                    onBack = { backStack.removeLastOrNull() }
                )
            }
            entry<Settings> {
                SettingsScreen(
                    repository = repository,
                    onBack = { backStack.removeLastOrNull() }
                )
            }
            entry<SplitTicket> { key ->
                SplitTicketScreen(
                    repository = repository,
                    groupId = UUID.fromString(key.splitGroupId),
                    onBack = { backStack.removeLastOrNull() }
                )
            }
        },
    )
}
