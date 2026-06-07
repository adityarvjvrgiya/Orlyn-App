package com.example.orlyn.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orlyn.data.DataRepository
import com.example.orlyn.data.SplitParticipant
import com.example.orlyn.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SplitTicketScreen(
    repository: DataRepository,
    groupId: UUID,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val splitGroups by repository.splitGroups.collectAsState()
    val userSettings by repository.userSettings.collectAsState()
    var participants by remember { mutableStateOf<List<SplitParticipant>>(emptyList()) }

    // Participant selection state (null = All/Group ticket)
    var selectedParticipantId by remember { mutableStateOf<UUID?>(null) }

    val group = remember(splitGroups, groupId) {
        splitGroups.firstOrNull { it.id == groupId }
    }

    LaunchedEffect(groupId) {
        participants = repository.getSplitParticipants(groupId)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SystemBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 40.dp)
    ) {
        // Sleek Custom Header (Replaces thick TopAppBar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Split Ticket",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (group == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Split not found.", color = Color.White)
            }
        } else {
            // Participant selector horizontal row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Text(
                    text = "SELECT TICKET OWNER",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // "All" option
                    val isAllSel = selectedParticipantId == null
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isAllSel) AccentBlue else Color.White.copy(alpha = 0.05f))
                            .clickable { selectedParticipantId = null }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("Group Summary", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    // Individual participants
                    participants.forEach { p ->
                        val isSel = selectedParticipantId == p.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) AccentBlue else Color.White.copy(alpha = 0.05f))
                                .clickable { selectedParticipantId = p.id }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(p.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val currentParticipant = remember(participants, selectedParticipantId) {
                participants.firstOrNull { it.id == selectedParticipantId }
            }

            // Ticket Card layout
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(480.dp)
                    .frostedGlass(cornerRadius = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Orlyn Brand Header
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = AccentBlue,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (currentParticipant != null) "PARTICIPANT RECEIPT" else "ORLYN SPLIT RECEIPT",
                            color = AccentBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                    }

                    // Split details (Title and total)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (currentParticipant != null) "${group.title} • ${currentParticipant.name}" else group.title,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(Date(group.date)),
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        val ticketAmount = currentParticipant?.shareAmount ?: group.totalAmount
                        Text(
                            text = formatCurrency(ticketAmount, userSettings.defaultCurrency),
                            color = if (currentParticipant?.hasPaid == true) AccentGreen else Color.White,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Participant breakdown list or individual status
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                    ) {
                        if (currentParticipant != null) {
                            Text(
                                text = "INDIVIDUAL STATUS",
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Payment Status", color = Color.White, fontSize = 13.sp)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (currentParticipant.hasPaid) AccentGreen.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (currentParticipant.hasPaid) "Settled" else "Pending",
                                        color = if (currentParticipant.hasPaid) AccentGreen else Color.White.copy(alpha = 0.6f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "SETTLEMENT BREAKDOWN",
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            participants.take(4).forEach { p ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(if (p.hasPaid) AccentGreen else Color.White.copy(alpha = 0.08f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (p.hasPaid) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(10.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(p.name, color = Color.White, fontSize = 13.sp)
                                    }

                                    Text(
                                        text = formatCurrency(p.shareAmount, userSettings.defaultCurrency),
                                        color = if (p.hasPaid) AccentGreen else Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (participants.size > 4) {
                                Text(
                                    text = "+ ${participants.size - 4} more participants",
                                    color = Color.White.copy(alpha = 0.4f),
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(start = 24.dp)
                                )
                            }
                        }
                    }

                    // Barcode representation
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(36.dp)
                    ) {
                        val barWidth = 4f
                        val gap = 6f
                        var x = 0f
                        while (x < size.width) {
                            val drawBar = (x / (barWidth + gap)).toInt() % 3 != 0
                            if (drawBar) {
                                drawRect(
                                    color = Color.White.copy(alpha = 0.25f),
                                    topLeft = Offset(x, 0f),
                                    size = androidx.compose.ui.geometry.Size(barWidth, size.height)
                                )
                            }
                            x += barWidth + gap
                        }
                    }
                }

                // Circular Ticket Cutouts overlay (drawn on the edges at y = 42% of 480dp)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val centerY = size.height * 0.42f
                    val radius = 12.dp.toPx()

                    // Left cutout
                    drawCircle(
                        color = SystemBackground,
                        radius = radius,
                        center = Offset(0f, centerY)
                    )

                    // Right cutout
                    drawCircle(
                        color = SystemBackground,
                        radius = radius,
                        center = Offset(size.width, centerY)
                    )

                    // Dashed Separator Line
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.12f),
                        start = Offset(radius, centerY),
                        end = Offset(size.width - radius, centerY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action share button
            Button(
                onClick = { /* Share dialog */ },
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = "Share")
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (currentParticipant != null) "Share ${currentParticipant.name}'s Ticket" else "Share Split Receipt"
                )
            }
        }
    }
}
