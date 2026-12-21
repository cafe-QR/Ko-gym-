package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Formatters
import com.example.data.Member
import com.example.data.MemberStatus
import com.example.ui.components.MemberAvatar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateTextSecondary
import com.example.viewmodel.GymUiState

@Composable
fun CheckInScreen(
    state: GymUiState,
    onSearchChange: (String) -> Unit,
    onToggleCheckIn: (Member) -> Unit,
    onUndoCheckIn: (String) -> Unit,
    onRenewMember: (Member) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Live Attendance Desk Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = NavyDeep,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Daily Check-In Desk",
                            style = MaterialTheme.typography.headlineSmall.copy(color = Color.White)
                        )
                        Text(
                            text = Formatters.date(System.currentTimeMillis()),
                            style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.7f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(OrangeAccent)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${state.todayCheckIns.size}",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.9f))
                            )
                        }
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = { Icon(Icons.Rounded.Login, null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text("Check-In Queue")
                }
                SegmentedButton(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = { Icon(Icons.Rounded.History, null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text("Today's Log (${state.todayCheckIns.size})")
                }
            }

            if (tabIndex == 0) {
                OutlinedTextField(
                    value = state.checkInSearch,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Quick search member name or phone…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = SlateTextSecondary) },
                    trailingIcon = {
                        if (state.checkInSearch.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = NavyDeep,
                        unfocusedBorderColor = SlateBorder
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("checkin_search_input")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (tabIndex == 0) {
                if (state.filteredCheckInMembers.isEmpty()) {
                    item {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Add or import members first to start fast front-desk check-ins.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = SlateTextSecondary),
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                } else {
                    items(state.filteredCheckInMembers, key = { it.id }) { member ->
                        val checkIn = state.todayCheckInByMemberId[member.id]
                        val isCheckedIn = checkIn != null
                        val status = member.status()

                        Surface(
                            color = if (isCheckedIn) EmeraldSoft else Color.White,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (isCheckedIn) EmeraldActive.copy(alpha = 0.4f) else SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MemberAvatar(name = member.fullName, status = status, size = 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.fullName,
                                        style = MaterialTheme.typography.titleMedium.copy(color = NavyDeep),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StatusBadge(status = status)
                                        if (isCheckedIn) {
                                            Text(
                                                text = Formatters.time(checkIn!!.checkedInAtMillis),
                                                style = MaterialTheme.typography.bodySmall.copy(color = EmeraldActive)
                                            )
                                        }
                                    }
                                    if (status == MemberStatus.EXPIRED) {
                                        OutlinedButton(
                                            onClick = { onRenewMember(member) },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier.padding(top = 6.dp).height(48.dp)
                                        ) {
                                            Text("Renew Plan", color = OrangeAccent, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                                Button(
                                    onClick = { onToggleCheckIn(member) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isCheckedIn) EmeraldActive else NavyDeep
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    modifier = Modifier.height(48.dp).testTag("checkin_toggle_${member.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isCheckedIn) Icons.Rounded.CheckCircle else Icons.Rounded.Login,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isCheckedIn) "In" else "Check In")
                                }
                            }
                        }
                    }
                }
            } else {
                if (state.todayCheckIns.isEmpty()) {
                    item {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No arrivals logged yet today. Switch to Check-In Queue to tap members in.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = SlateTextSecondary),
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                } else {
                    items(state.todayCheckIns, key = { it.id }) { log ->
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldActive,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.memberName, style = MaterialTheme.typography.titleMedium.copy(color = NavyDeep))
                                    Text("Checked in at ${Formatters.time(log.checkedInAtMillis)}", style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary))
                                }
                                IconButton(onClick = { onUndoCheckIn(log.id) }) {
                                    Icon(Icons.Rounded.Undo, "Undo check-in", tint = SlateTextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
