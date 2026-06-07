package com.example.orlyn.ui.screens

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.orlyn.data.*
import com.example.orlyn.theme.*
import java.util.*

enum class SettingsSubScreen {
    MAIN,
    PROFILE,
    CUSTOMIZATION,
    NOTIFICATIONS,
    ACCOUNTS,
    CATEGORIES,
    DATA_PRIVACY,
    BACKUP_RESTORE
}

@Composable
fun SettingsMenuRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (badgeText != null) {
                Text(text = badgeText, color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
            }
            Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun SettingsScreen(
    repository: DataRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val userSettings by repository.userSettings.collectAsState()
    val accounts by repository.accounts.collectAsState()
    val categories by repository.categories.collectAsState()

    var activeScreen by remember { mutableStateOf(SettingsSubScreen.MAIN) }

    var userName by remember { mutableStateOf("") }
    var selectedCurrency by remember { mutableStateOf("INR") }

    var showingAddAccount by remember { mutableStateOf(false) }
    var showClearDummyAlert by remember { mutableStateOf(false) }
    var showWipeAlert by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(userSettings) {
        userName = userSettings.name
        selectedCurrency = userSettings.defaultCurrency
    }

    val activeTitle = when (activeScreen) {
        SettingsSubScreen.MAIN -> "Settings"
        SettingsSubScreen.PROFILE -> "Profile Details"
        SettingsSubScreen.CUSTOMIZATION -> "Customization"
        SettingsSubScreen.NOTIFICATIONS -> "Notifications"
        SettingsSubScreen.ACCOUNTS -> "Accounts"
        SettingsSubScreen.CATEGORIES -> "Categories"
        SettingsSubScreen.DATA_PRIVACY -> "Data & Privacy"
        SettingsSubScreen.BACKUP_RESTORE -> "Backup & Restore"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SystemBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 40.dp)
    ) {
        // Custom Header with back/close logic matching iOS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (activeScreen != SettingsSubScreen.MAIN) {
                    IconButton(
                        onClick = {
                            activeScreen = if (activeScreen == SettingsSubScreen.BACKUP_RESTORE) {
                                SettingsSubScreen.DATA_PRIVACY
                            } else {
                                SettingsSubScreen.MAIN
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = activeTitle,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (activeScreen == SettingsSubScreen.MAIN) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.8f))
                }
            } else if (activeScreen == SettingsSubScreen.ACCOUNTS) {
                IconButton(
                    onClick = { showingAddAccount = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Account", tint = AccentGreen)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Switch panel based on the active screen state
        when (activeScreen) {
            SettingsSubScreen.MAIN -> {
                // Profile Banner (Card)
                val emoji = when (userSettings.avatarAsset) {
                    "memoji_1" -> "🦊"
                    "memoji_2" -> "🐵"
                    "memoji_3" -> "🧔"
                    "memoji_4" -> "👱‍♀️"
                    "memoji_5" -> "🧕"
                    else -> "🦊"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(cornerRadius = 20.dp)
                        .clickable { activeScreen = SettingsSubScreen.PROFILE }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 28.sp)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userSettings.name.ifEmpty { "Your Name" },
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Account info, preferences and settings",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp
                        )
                    }
                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.4f))
                }

                // SETTINGS Section
                Text(
                    "SETTINGS",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(cornerRadius = 20.dp)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SettingsMenuRow(
                        title = "Customization",
                        icon = Icons.Default.Palette,
                        iconColor = AccentBlue,
                        onClick = { activeScreen = SettingsSubScreen.CUSTOMIZATION }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    SettingsMenuRow(
                        title = "Notifications",
                        icon = Icons.Default.Notifications,
                        iconColor = AccentPurple,
                        onClick = { activeScreen = SettingsSubScreen.NOTIFICATIONS }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    SettingsMenuRow(
                        title = "Accounts",
                        badgeText = "${accounts.filter { !it.isHidden }.size}",
                        icon = Icons.Default.AccountBalance,
                        iconColor = AccentGreen,
                        onClick = { activeScreen = SettingsSubScreen.ACCOUNTS }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    SettingsMenuRow(
                        title = "Categories",
                        badgeText = "${categories.size}",
                        icon = Icons.Default.Category,
                        iconColor = AccentOrange,
                        onClick = { activeScreen = SettingsSubScreen.CATEGORIES }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    SettingsMenuRow(
                        title = "Data & Privacy",
                        icon = Icons.Default.Security,
                        iconColor = AccentRed,
                        onClick = { activeScreen = SettingsSubScreen.DATA_PRIVACY }
                    )
                }

                // ABOUT Section
                Text(
                    "ABOUT",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(cornerRadius = 20.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Version", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
                        Text("1.0.0", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Built with", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
                        Text("Compose + SQLite", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("THANK YOU! ❤️", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "For using Orlyn.\nCrafted with love by ARV Developers.",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            SettingsSubScreen.PROFILE -> {
                Text(
                    "Choose Avatar",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(cornerRadius = 20.dp)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val avatars = listOf(
                        Pair("memoji_1", "🦊"),
                        Pair("memoji_2", "🐵"),
                        Pair("memoji_3", "🧔"),
                        Pair("memoji_4", "👱‍♀️"),
                        Pair("memoji_5", "🧕")
                    )
                    avatars.forEach { (assetName, emoji) ->
                        val isSel = userSettings.avatarAsset == assetName
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isSel) AccentBlue.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f))
                                .border(
                                    width = if (isSel) 2.dp else 0.dp,
                                    color = if (isSel) AccentBlue else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable {
                                    repository.updateUserSettings(userSettings.copy(avatarAsset = assetName))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emoji, fontSize = 24.sp)
                        }
                    }
                }

                Text(
                    "Profile Info",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(cornerRadius = 20.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = userName,
                        onValueChange = {
                            userName = it
                            repository.updateUserSettings(userSettings.copy(name = it))
                        },
                        label = { Text("Profile Name", color = Color.White.copy(alpha = 0.6f)) },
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
                        Text("Currency", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("INR", "USD", "EUR").forEach { curr ->
                                val isSel = selectedCurrency == curr
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) AccentBlue else Color.White.copy(alpha = 0.05f))
                                        .clickable {
                                            selectedCurrency = curr
                                            repository.updateUserSettings(userSettings.copy(defaultCurrency = curr))
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(curr, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            SettingsSubScreen.CUSTOMIZATION -> {
                Text(
                    "Appearance",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(cornerRadius = 20.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    var appearanceMode by remember { mutableStateOf("dark") }
                    listOf(
                        Triple("system", "System", Icons.Default.PhoneAndroid),
                        Triple("light", "Light", Icons.Default.LightMode),
                        Triple("dark", "Dark (Recommended)", Icons.Default.DarkMode)
                    ).forEach { (mode, label, icon) ->
                        val isSel = appearanceMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) Color.White.copy(alpha = 0.05f) else Color.Transparent)
                                .clickable { appearanceMode = mode }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = icon, contentDescription = null, tint = if (isSel) AccentBlue else Color.White.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(text = label, color = Color.White, fontSize = 14.sp)
                            }
                            if (isSel) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            SettingsSubScreen.NOTIFICATIONS -> {
                Text(
                    "Global Notifications",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
                )
                var pushEnabled by remember { mutableStateOf(true) }
                var logReminderEnabled by remember { mutableStateOf(true) }
                var logReminderFrequency by remember { mutableStateOf("daily") }
                var logReminderTimeStr by remember { mutableStateOf("20:00") }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(cornerRadius = 20.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Push Notifications", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("Alerts and updates", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                            }
                        }
                        Switch(
                            checked = pushEnabled,
                            onCheckedChange = { pushEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AccentBlue)
                        )
                    }
                }

                Text(
                    "Logging Reminders",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(cornerRadius = 20.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Alarm, contentDescription = null, tint = AccentPurple, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Remind Me to Log", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("Prompt to record transactions", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                            }
                        }
                        Switch(
                            checked = logReminderEnabled,
                            onCheckedChange = { logReminderEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AccentBlue)
                        )
                    }

                    if (logReminderEnabled) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Time", color = Color.White, fontSize = 14.sp)
                            var showTimePicker by remember { mutableStateOf(false) }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .clickable { showTimePicker = true }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(logReminderTimeStr, color = AccentBlue, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }

                            if (showTimePicker) {
                                var hoursInput by remember { mutableStateOf(logReminderTimeStr.split(":")[0]) }
                                var minsInput by remember { mutableStateOf(logReminderTimeStr.split(":")[1]) }
                                AlertDialog(
                                    onDismissRequest = { showTimePicker = false },
                                    title = { Text("Select Time", color = Color.White) },
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = hoursInput,
                                                onValueChange = { if (it.length <= 2) hoursInput = it },
                                                label = { Text("HH", color = Color.White.copy(alpha = 0.6f)) },
                                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                                modifier = Modifier.width(60.dp)
                                            )
                                            Text(" : ", color = Color.White, fontSize = 24.sp, modifier = Modifier.padding(horizontal = 8.dp))
                                            OutlinedTextField(
                                                value = minsInput,
                                                onValueChange = { if (it.length <= 2) minsInput = it },
                                                label = { Text("MM", color = Color.White.copy(alpha = 0.6f)) },
                                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                                modifier = Modifier.width(60.dp)
                                            )
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            val h = hoursInput.toIntOrNull() ?: 20
                                            val m = minsInput.toIntOrNull() ?: 0
                                            logReminderTimeStr = String.format("%02d:%02d", h.coerceIn(0, 23), m.coerceIn(0, 59))
                                            showTimePicker = false
                                        }) {
                                            Text("Set", color = AccentBlue)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showTimePicker = false }) {
                                            Text("Cancel", color = Color.White.copy(alpha = 0.6f))
                                        }
                                    },
                                    containerColor = Color(0xFF0F0F12)
                                )
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Frequency", color = Color.White, fontSize = 14.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("daily" to "Daily", "weekly" to "Weekly", "monthly" to "Monthly").forEach { (freqKey, label) ->
                                    val isSel = logReminderFrequency == freqKey
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSel) AccentBlue else Color.White.copy(alpha = 0.05f))
                                            .clickable { logReminderFrequency = freqKey }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SettingsSubScreen.ACCOUNTS -> {
                Text(
                    "Manage Accounts",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val visibleAccounts = accounts.filter { !it.isHidden }
                    visibleAccounts.forEach { acc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .frostedGlass(cornerRadius = 16.dp)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val color = remember(acc.colorHex) { acc.colorHex.toColor() }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(color.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = getIconVector(acc.icon),
                                        contentDescription = null,
                                        tint = color,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(acc.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(acc.type.rawValue, color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp)
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    formatCurrency(acc.balance, userSettings.defaultCurrency),
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { repository.deleteAccount(acc.id) }, modifier = Modifier.size(24.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = AccentRed.copy(alpha = 0.6f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SettingsSubScreen.CATEGORIES -> {
                var selectedTab by remember { mutableStateOf(0) }
                var showingAddCategory by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Categories Management",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { showingAddCategory = true },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Category", tint = AccentGreen)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Expenses", "Income").forEachIndexed { idx, label ->
                        val isSel = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) AccentBlue else Color.White.copy(alpha = 0.05f))
                                .clickable { selectedTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val filteredCats = categories.filter {
                    if (selectedTab == 0) it.type == CategoryType.EXPENSE else it.type == CategoryType.INCOME
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredCats.forEach { cat ->
                        val color = remember(cat.colorHex) { cat.colorHex.toColor() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .frostedGlass(cornerRadius = 12.dp)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(color.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = getIconVector(cat.icon),
                                        contentDescription = cat.name,
                                        tint = color,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(cat.name, color = Color.White, fontSize = 13.sp)
                            }

                            if (!cat.isDefault) {
                                IconButton(
                                    onClick = { repository.deleteCategory(cat.id) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = AccentRed.copy(alpha = 0.8f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                Text(
                                    "Default",
                                    color = Color.White.copy(alpha = 0.3f),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                if (showingAddCategory) {
                    AddCategoryDialog(
                        type = if (selectedTab == 0) CategoryType.EXPENSE else CategoryType.INCOME,
                        onDismiss = { showingAddCategory = false },
                        onSave = { name, colorHex, icon ->
                            val newCat = Category(
                                name = name,
                                type = if (selectedTab == 0) CategoryType.EXPENSE else CategoryType.INCOME,
                                colorHex = colorHex,
                                icon = icon,
                                isDefault = false
                            )
                            repository.addCategory(newCat)
                            showingAddCategory = false
                        }
                    )
                }
            }

            SettingsSubScreen.DATA_PRIVACY -> {
                Text(
                    "Data Management",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(cornerRadius = 20.dp)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activeScreen = SettingsSubScreen.BACKUP_RESTORE }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Backup & Restore", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("JSON export and restore settings", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                            }
                        }
                        Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.4f))
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showClearDummyAlert = true }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Clear Pre-filled Dummy Data", color = AccentOrange, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Wipes demo categories & details", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showWipeAlert = true }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = AccentRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Delete Profile & App Data", color = AccentRed, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Irreversible complete wipe", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            SettingsSubScreen.BACKUP_RESTORE -> {
                Text(
                    "Export",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(cornerRadius = 20.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { showExportDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export All Data (JSON)")
                    }
                    Text(
                        "Exports accounts, transactions, and categories as a JSON backup string.",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 11.sp
                    )
                }

                Text(
                    "Import",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(cornerRadius = 20.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { showImportDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import from Backup")
                    }
                    Text(
                        "Import data from a previously exported JSON backup string. Warning: this replaces all current local data.",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 11.sp
                    )
                }

                Text(
                    "Database Status",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
                )
                val transactions by repository.transactions.collectAsState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(cornerRadius = 20.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Accounts", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
                        Text("${accounts.size}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Transactions", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
                        Text("${transactions.size}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Categories", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
                        Text("${categories.size}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }

    if (showingAddAccount) {
        AddAccountDialog(
            onDismiss = { showingAddAccount = false },
            onSave = { name, type, balance ->
                val newAcc = Account(
                    name = name,
                    type = type,
                    balance = balance
                )
                repository.addAccount(newAcc)
                showingAddAccount = false
            }
        )
    }

    if (showClearDummyAlert) {
        AlertDialog(
            onDismissRequest = { showClearDummyAlert = false },
            title = { Text("Clear Dummy Data?", color = Color.White) },
            text = { Text("This will remove the sample accounts, transactions, goals, debts, and subscriptions that were pre-loaded. Your custom data will remain.", color = Color.White.copy(alpha = 0.7f)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        repository.clearDummyData()
                        showClearDummyAlert = false
                    }
                ) {
                    Text("Clear", color = AccentRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDummyAlert = false }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.6f))
                }
            },
            containerColor = Color(0xFF0F0F12)
        )
    }

    if (showWipeAlert) {
        AlertDialog(
            onDismissRequest = { showWipeAlert = false },
            title = { Text("Wipe All Data?", color = Color.White) },
            text = { Text("This will permanently delete your profile, all accounts, transactions, goals, and subscriptions. This cannot be undone.", color = Color.White.copy(alpha = 0.7f)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        repository.clearAll()
                        showWipeAlert = false
                    }
                ) {
                    Text("Wipe All", color = AccentRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeAlert = false }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.6f))
                }
            },
            containerColor = Color(0xFF0F0F12)
        )
    }

    if (showExportDialog) {
        val backupJson = remember { repository.backupData() }
        val context = androidx.compose.ui.platform.LocalContext.current

        Dialog(onDismissRequest = { showExportDialog = false }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(cornerRadius = 24.dp)
                    .background(Color(0xE00A0A0C))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Export Backup", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Copy the code below or share it. You can use this code to restore all your accounts, transactions, goals, and categories on any device.",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )

                    OutlinedTextField(
                        value = backupJson,
                        onValueChange = {},
                        readOnly = true,
                        maxLines = 6,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White.copy(alpha = 0.8f),
                            focusedBorderColor = AccentBlue,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Button(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                val clip = android.content.ClipData.newPlainText("Orlyn Backup", backupJson)
                                clipboard.setPrimaryClip(clip)
                                android.widget.Toast.makeText(context, "Backup copied to clipboard", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Code", fontSize = 12.sp)
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Button(
                            onClick = {
                                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_SUBJECT, "Orlyn Backup")
                                    putExtra(android.content.Intent.EXTRA_TEXT, backupJson)
                                }
                                context.startActivity(android.content.Intent.createChooser(intent, "Share Backup Via"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Backup", fontSize = 12.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showExportDialog = false }) {
                            Text("Close", color = Color.White.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        var importJson by remember { mutableStateOf("") }
        val context = androidx.compose.ui.platform.LocalContext.current
        var importError by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { showImportDialog = false }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(cornerRadius = 24.dp)
                    .background(Color(0xE00A0A0C))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Import Backup", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Paste your Orlyn backup JSON code below. Wiping existing data and importing the backup cannot be undone.",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )

                    OutlinedTextField(
                        value = importJson,
                        onValueChange = {
                            importJson = it
                            importError = null
                        },
                        placeholder = { Text("Paste JSON code here...", color = Color.White.copy(alpha = 0.4f)) },
                        maxLines = 6,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = AccentBlue,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (importError != null) {
                        Text(importError!!, color = AccentRed, fontSize = 11.sp)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                val clip = clipboard.primaryClip
                                if (clip != null && clip.itemCount > 0) {
                                    val text = clip.getItemAt(0).text
                                    if (text != null) {
                                        importJson = text.toString()
                                        importError = null
                                    }
                                } else {
                                    android.widget.Toast.makeText(context, "Clipboard is empty", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.08f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Paste Clipboard", color = Color.White, fontSize = 11.sp)
                        }

                        Button(
                            onClick = {
                                if (importJson.trim().isEmpty()) {
                                    importError = "Please paste a backup code."
                                    return@Button
                                }
                                val success = repository.restoreData(importJson.trim())
                                if (success) {
                                    android.widget.Toast.makeText(context, "Restore completed successfully!", android.widget.Toast.LENGTH_LONG).show()
                                    showImportDialog = false
                                } else {
                                    importError = "Invalid backup code format or database error."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore Data", fontSize = 11.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showImportDialog = false }) {
                            Text("Cancel", color = Color.White.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAccountDialog(
    onDismiss: () -> Unit,
    onSave: (String, AccountType, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AccountType.BANK) }
    var balanceStr by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(cornerRadius = 24.dp)
                .background(Color(0xE00A0A0C))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("New Account", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Account Name (e.g. Chase Bank)", color = Color.White.copy(alpha = 0.6f)) },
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
                    value = balanceStr,
                    onValueChange = { balanceStr = it },
                    label = { Text("Initial Balance", color = Color.White.copy(alpha = 0.6f)) },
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
                    Text("Account Type", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(AccountType.BANK, AccountType.CREDIT_CARD, AccountType.CASH, AccountType.UPI_WALLET).forEach { accType ->
                            val isSel = type == accType
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) AccentBlue else Color.White.copy(alpha = 0.05f))
                                    .clickable { type = accType }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(accType.rawValue, color = Color.White, fontSize = 12.sp)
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
                            val bal = balanceStr.toDoubleOrNull() ?: 0.0
                            onSave(name, type, bal)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                    ) {
                        Text("Save Account")
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryManagerDialog(
    repository: DataRepository,
    categories: List<Category>,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Expense, 1 = Income
    var showingAddCategory by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .frostedGlass(cornerRadius = 24.dp)
                .background(Color(0xE00A0A0C))
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Manage Categories", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    IconButton(
                        onClick = { showingAddCategory = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add", tint = AccentGreen)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Expenses", "Income").forEachIndexed { idx, label ->
                        val isSel = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) AccentBlue else Color.White.copy(alpha = 0.05f))
                                .clickable { selectedTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val filteredCats = categories.filter {
                    if (selectedTab == 0) it.type == CategoryType.EXPENSE else it.type == CategoryType.INCOME
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredCats.forEach { cat ->
                        val color = remember(cat.colorHex) { cat.colorHex.toColor() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .frostedGlass(cornerRadius = 12.dp)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(color.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = getIconVector(cat.icon),
                                        contentDescription = cat.name,
                                        tint = color,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(cat.name, color = Color.White, fontSize = 13.sp)
                            }

                            if (!cat.isDefault) {
                                IconButton(
                                    onClick = { repository.deleteCategory(cat.id) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = AccentRed.copy(alpha = 0.8f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                Text(
                                    "Default",
                                    color = Color.White.copy(alpha = 0.3f),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = Color.White.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }

    if (showingAddCategory) {
        AddCategoryDialog(
            type = if (selectedTab == 0) CategoryType.EXPENSE else CategoryType.INCOME,
            onDismiss = { showingAddCategory = false },
            onSave = { name, colorHex, icon ->
                val newCat = Category(
                    name = name,
                    type = if (selectedTab == 0) CategoryType.EXPENSE else CategoryType.INCOME,
                    colorHex = colorHex,
                    icon = icon,
                    isDefault = false
                )
                repository.addCategory(newCat)
                showingAddCategory = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCategoryDialog(
    type: CategoryType,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedColorIndex by remember { mutableStateOf(0) }
    var selectedIconIndex by remember { mutableStateOf(0) }

    val colors = listOf(
        "#007AFF" to AccentBlue,
        "#34C759" to AccentGreen,
        "#FF3B30" to AccentRed,
        "#FF9500" to AccentOrange,
        "#AF52DE" to AccentPurple,
        "#FFCC00" to AccentYellow,
        "#5856D6" to AccentIndigo,
        "#00C7BE" to AccentCyan,
        "#FF375F" to AccentPink
    )

    val icons = listOf(
        "fork_knife", "car", "bag", "tv", "bolt", "heart", "book", "cart", "house", "airplane", "briefcase", "gift"
    )

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(cornerRadius = 24.dp)
                .background(Color(0xE00A0A0C))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("New Category", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category Name", color = Color.White.copy(alpha = 0.6f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = AccentBlue,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Color selection
                Column {
                    Text("Color", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        colors.forEachIndexed { idx, (_, clr) ->
                            val isSel = selectedColorIndex == idx
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(clr)
                                    .border(
                                        width = if (isSel) 2.dp else 0.dp,
                                        color = if (isSel) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColorIndex = idx }
                            )
                        }
                    }
                }

                // Icon selection
                Column {
                    Text("Icon", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        icons.forEachIndexed { idx, iconName ->
                            val isSel = selectedIconIndex == idx
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isSel) AccentBlue.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.05f))
                                    .clickable { selectedIconIndex = idx },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = getIconVector(iconName),
                                    contentDescription = null,
                                    tint = if (isSel) AccentBlue else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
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
                            if (name.isNotEmpty()) {
                                onSave(name, colors[selectedColorIndex].first, icons[selectedIconIndex])
                            }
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
