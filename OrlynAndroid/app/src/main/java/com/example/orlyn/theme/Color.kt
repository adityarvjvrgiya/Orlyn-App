package com.example.orlyn.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*

// Base theme colors
val SystemBackground = Color(0xFF0A0A0C)
val CardBackground = Color(0x1F2C2C2E)
val CardBorder = Color(0x2BFFFFFF)
val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFF8E8E93)

// Brand accents
val AccentBlue = Color(0xFF007AFF)
val AccentGreen = Color(0xFF34C759)
val AccentRed = Color(0xFFFF3B30)
val AccentOrange = Color(0xFFFF9500)
val AccentPurple = Color(0xFFAF52DE)
val AccentYellow = Color(0xFFFFCC00)
val AccentIndigo = Color(0xFF5856D6)
val AccentCyan = Color(0xFF00C7BE)
val AccentPink = Color(0xFFFF375F)

/**
 * Utility to parse hex color string into Jetpack Compose Color
 */
fun String.toColor(): Color {
    val clean = this.replace("#", "").trim()
    return try {
        if (clean.length == 6) {
            Color(android.graphics.Color.parseColor("#$clean"))
        } else if (clean.length == 8) {
            Color(android.graphics.Color.parseColor("#$clean"))
        } else {
            Color.Gray
        }
    } catch (e: Exception) {
        Color.Gray
    }
}

/**
 * Maps standard iOS-inspired string icons to Android Material ImageVectors
 */
fun getIconVector(iconName: String): ImageVector {
    return when (iconName) {
        // Accounts
        "banknote" -> Icons.Default.AccountBalanceWallet
        "building_columns" -> Icons.Default.Home
        "credit_card" -> Icons.Default.CreditCard
        "wallet" -> Icons.Default.AccountBalanceWallet
        "iphone" -> Icons.Default.Send
        
        // Categories
        "fork_knife" -> Icons.Default.ShoppingCart
        "car" -> Icons.Default.PlayArrow
        "bag" -> Icons.Default.ShoppingCart
        "tv" -> Icons.Default.List
        "bolt" -> Icons.Default.Warning
        "heart" -> Icons.Default.Favorite
        "book" -> Icons.Default.Info
        "cart" -> Icons.Default.ShoppingCart
        "house" -> Icons.Default.Home
        "airplane" -> Icons.Default.Send
        "arrow_2_squarepath" -> Icons.Default.Refresh
        "briefcase" -> Icons.Default.Star
        "laptopcomputer" -> Icons.Default.Settings
        "chart_line" -> Icons.Default.Refresh
        "gift" -> Icons.Default.Star
        "arrow_uturn" -> Icons.Default.ArrowBack
        
        else -> Icons.Default.Star
    }
}
