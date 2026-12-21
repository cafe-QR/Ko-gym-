package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Formatters
import com.example.data.Member
import com.example.data.MemberFilter
import com.example.data.MemberStatus
import com.example.ui.components.EmptyMembersCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberExpiring
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeSoft
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.WhatsAppGreen
import com.example.viewmodel.GymUiState

@Composable
fun MembersScreen(
    state: GymUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (MemberFilter) -> Unit,
    onOpenImportCsv: () -> Unit,
    onExportCsv: () -> Unit,
    onAddMember: () -> Unit,
    onSelectMember: (Member) -> Unit,
    onCheckInToggle: (Member) -> Unit,
    onRenewMember: (Member) -> Unit,
    onWhatsAppMember: (Member) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Header Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Members",
                        style = MaterialTheme.typography.headlineMedium.copy(color = NavyDeep)
                    )
                    Text(
                        text = "${state.members.size} total · ${state.activeMembers.size} active",
                        style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onExportCsv,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Download, null, tint = NavyDeep, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export", color = NavyDeep, style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = onOpenImportCsv,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier.height(48.dp).testTag("members_import_csv_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, null, tint = OrangeAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            OutlinedTextField(
                value = state.memberSearch,
                onValueChange = onSearchChange,
                placeholder = { Text("Search name, phone, or plan…") },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = SlateTextSecondary) },
                trailingIcon = {
                    if (state.memberSearch.isNotEmpty()) {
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
                modifier = Modifier.fillMaxWidth().testTag("member_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MemberFilter.entries.forEach { filter ->
                    val count = when (filter) {
                        MemberFilter.ALL -> state.members.size
                        MemberFilter.ACTIVE -> state.activeMembers.size
                        MemberFilter.EXPIRING_SOON -> state.expiringMembers.size
                        MemberFilter.EXPIRED -> state.expiredMembers.size
                    }
                    FilterChip(
                        selected = state.memberFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text("${filter.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OrangeSoft,
                            selectedLabelColor = OrangeAccent
                        ),
                        modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.members.isEmpty()) {
                item {
                    EmptyMembersCard(
                        title = "No members added yet",
                        message = "Tap Add Member or hit Import to bring over your previous member list from a CSV spreadsheet.",
                        primaryLabel = "Import CSV",
                        onPrimaryClick = onOpenImportCsv,
                        secondaryLabel = "Add Manually",
                        onSecondaryClick = onAddMember
                    )
                }
            } else if (state.filteredMembers.isEmpty()) {
                item {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No members match your search or filter.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = SlateTextSecondary),
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                items(state.filteredMembers, key = { it.id }) { member ->
                    val checkedIn = state.todayCheckInByMemberId.containsKey(member.id)
                    MemberRowCard(
                        member = member,
                        isCheckedIn = checkedIn,
                        currencySymbol = state.currency,
                        onClick = { onSelectMember(member) },
                        onCheckInToggle = { onCheckInToggle(member) },
                        onRenew = { onRenewMember(member) },
                        onWhatsApp = { onWhatsAppMember(member) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MemberRowCard(
    member: Member,
    isCheckedIn: Boolean,
    currencySymbol: String,
    onClick: () -> Unit,
    onCheckInToggle: () -> Unit,
    onRenew: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val status = member.status()
    val days = member.daysRemaining()
    val barColor = when (status) {
        MemberStatus.ACTIVE -> EmeraldActive
        MemberStatus.EXPIRING_SOON -> AmberExpiring
        MemberStatus.EXPIRED -> RoseAlert
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = Color.White,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MemberAvatar(name = member.fullName, status = status, size = 46.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = member.fullName,
                            style = MaterialTheme.typography.titleMedium.copy(color = NavyDeep),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StatusBadge(status = status)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append(member.planName.ifBlank { "Standard" })
                            if (member.phone.isNotBlank()) append(" · ${member.phone}")
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onCheckInToggle) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = if (isCheckedIn) "Undo check-in" else "Check in member",
                        tint = if (isCheckedIn) EmeraldActive else SlateBorder,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    LinearProgressIndicator(
                        progress = { member.durationProgress() },
                        color = barColor,
                        trackColor = SlateSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (days < 0) "Expired ${Formatters.shortDate(member.expiryDateMillis)}"
                        else "$days d left · Paid ${Formatters.money(member.amountPaid, currencySymbol)}",
                        style = MaterialTheme.typography.labelSmall.copy(color = SlateTextSecondary)
                    )
                }
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = onWhatsApp) {
                    Icon(Icons.Rounded.Chat, "WhatsApp reminder", tint = WhatsAppGreen, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onRenew) {
                    Icon(Icons.Rounded.Autorenew, "Renew membership", tint = OrangeAccent, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
