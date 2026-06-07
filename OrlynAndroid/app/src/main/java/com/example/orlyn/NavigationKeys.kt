package com.example.orlyn

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object Main : NavKey

@Serializable
data object Renewals : NavKey

@Serializable
data object Goals : NavKey

@Serializable
data object BalanceSheet : NavKey

@Serializable
data object Settings : NavKey

@Serializable
data class SplitTicket(val splitGroupId: String) : NavKey
