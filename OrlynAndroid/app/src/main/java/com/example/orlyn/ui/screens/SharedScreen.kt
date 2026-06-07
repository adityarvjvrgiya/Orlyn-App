package com.example.orlyn.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavKey
import com.example.orlyn.SplitTicket
import com.example.orlyn.data.DataRepository
import com.example.orlyn.data.SplitGroup
import com.example.orlyn.data.SplitParticipant
import com.example.orlyn.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SharedScreen(
    repository: DataRepository,
    onNavigateTo: (NavKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val splitGroups by repository.splitGroups.collectAsState()
    val userSettings by repository.userSettings.collectAsState()

    var expandedGroupId by remember { mutableStateOf<UUID?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(bottom = 90.dp) // Space for bottom bar
    ) {
        Text(
            text = "Shared Bills",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        if (splitGroups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No shared splits registered.\nCreate one by choosing 'Split this' when logging an Expense.",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(splitGroups) { group ->
                    val isExpanded = expandedGroupId == group.id
                    var participants by remember { mutableStateOf<List<SplitParticipant>>(emptyList()) }

                    // Fetch participants when expanded or initialized
                    LaunchedEffect(isExpanded, group.id) {
                        if (isExpanded) {
                            participants = repository.getSplitParticipants(group.id)
                        }
                    }

                    SplitGroupCard(
                        group = group,
                        participants = participants,
                        isExpanded = isExpanded,
                        currencyCode = userSettings.defaultCurrency,
                        onClick = {
                            expandedGroupId = if (isExpanded) null else group.id
                        },
                        onParticipantCheck = { p, checked ->
                            repository.markSplitParticipantPaid(p.id, checked, group.id)
                            // Refetch immediately to update UI
                            participants = repository.getSplitParticipants(group.id)
                        },
                        onDelete = { repository.deleteSplitGroup(group.id) },
                        onViewTicket = {
                            onNavigateTo(SplitTicket(group.id.toString()))
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SplitGroupCard(
    group: SplitGroup,
    participants: List<SplitParticipant>,
    isExpanded: Boolean,
    currencyCode: String,
    onClick: () -> Unit,
    onParticipantCheck: (SplitParticipant, Boolean) -> Unit,
    onDelete: () -> Unit,
    onViewTicket: () -> Unit
) {
    // Calculate details
    val totalPaidCount = participants.count { it.hasPaid }
    val totalCount = participants.size

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(cornerRadius = 20.dp)
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(AccentBlue.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = AccentBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(group.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(group.date)),
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 11.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    formatCurrency(group.totalAmount, currencyCode),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Expanded Accordion
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                Divider(color = Color.White.copy(alpha = 0.08f), thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))

                // Detail Headers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Participants ($totalPaidCount/$totalCount settled)",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Delete Split",
                        color = AccentRed.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onDelete() }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Participant list
                participants.forEach { p ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Custom circular checkbox matching iOS style
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (p.hasPaid) AccentGreen else Color.White.copy(alpha = 0.08f))
                                    .clickable { onParticipantCheck(p, !p.hasPaid) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (p.hasPaid) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Paid",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(p.name, color = Color.White, fontSize = 13.sp)
                        }

                        Text(
                            formatCurrency(p.shareAmount, currencyCode),
                            color = if (p.hasPaid) AccentGreen else Color.White.copy(alpha = 0.6f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Generate Receipt Ticket Button
                Button(
                    onClick = onViewTicket,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("View Shared Ticket")
                }
            }
        }
    }
}
