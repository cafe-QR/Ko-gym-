package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Formatters
import com.example.data.Member
import com.example.data.MemberStatus
import com.example.ui.components.EmptyMembersCard
import com.example.ui.components.KpiCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberExpiring
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySlate
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeSoft
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.SkySoft
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.WhatsAppGreen
import com.example.viewmodel.GymUiState

@Composable
fun HomeScreen(
    state: GymUiState,
    onAddMember: () -> Unit,
    onOpenImportCsv: () -> Unit,
    onOpenCheckIn: () -> Unit,
    onAddExpense: () -> Unit,
    onOpenMembers: () -> Unit,
    onOpenReports: () -> Unit,
    onSelectMember: (Member) -> Unit,
    onRenewMember: (Member) -> Unit,
    onWhatsAppMember: (Member) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Deep Navy Command Hero Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = NavyDeep
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(NavyDeep, NavySlate, Color(0xFF1A2A48))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.profile.gymName.ifBlank { "KO-GYM~" },
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = state.profile.tagline.ifBlank { "Your daily gym command desk" },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color.White.copy(alpha = 0.72f)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = EmeraldActive.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.CloudDone,
                                        contentDescription = "Synced",
                                        tint = EmeraldActive,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "Synced",
                                        style = MaterialTheme.typography.labelSmall.copy(color = EmeraldActive)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "IN GYM TODAY",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.White.copy(alpha = 0.65f)
                                    )
                                )
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = "${state.todayCheckIns.size}",
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "check-ins",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = Color.White.copy(alpha = 0.7f)
                                        ),
                                        modifier = Modifier.padding(bottom = 7.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = onOpenCheckIn,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                                modifier = Modifier.height(48.dp).testTag("hero_checkin_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Check-In")
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionPill(
                    icon = Icons.Rounded.PersonAdd,
                    label = "Add Member",
                    accent = OrangeAccent,
                    bg = OrangeSoft,
                    testTag = "quick_add_member",
                    onClick = onAddMember
                )
                QuickActionPill(
                    icon = Icons.Rounded.UploadFile,
                    label = "Import CSV",
                    accent = NavyDeep,
                    bg = Color.White,
                    testTag = "quick_import_csv",
                    onClick = onOpenImportCsv
                )
                QuickActionPill(
                    icon = Icons.Rounded.ReceiptLong,
                    label = "Add Expense",
                    accent = RoseAlert,
                    bg = RoseSoft,
                    testTag = "quick_add_expense",
                    onClick = onAddExpense
                )
                QuickActionPill(
                    icon = Icons.Rounded.TrendingUp,
                    label = "Reports",
                    accent = SkyInfo,
                    bg = SkySoft,
                    testTag = "quick_reports",
                    onClick = onOpenReports
                )
            }
        }

        // 2x2 KPI Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "Active Members",
                        value = "${state.activeMembers.size}",
                        subtitle = "${state.members.size} total enrolled",
                        icon = Icons.Rounded.Groups,
                        iconTint = SkyInfo,
                        iconBg = SkySoft,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenMembers
                    )
                    KpiCard(
                        label = "30d Revenue",
                        value = Formatters.compactMoney(state.monthlyRevenue, state.currency),
                        subtitle = "${state.payments.size} payments logged",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        iconTint = EmeraldActive,
                        iconBg = EmeraldSoft,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenReports
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "30d Net Profit",
                        value = Formatters.compactMoney(state.monthlyNetProfit, state.currency),
                        subtitle = "Exp: ${Formatters.compactMoney(state.monthlyExpenses, state.currency)}",
                        icon = Icons.Rounded.TrendingUp,
                        iconTint = if (state.monthlyNetProfit >= 0) EmeraldActive else RoseAlert,
                        iconBg = if (state.monthlyNetProfit >= 0) EmeraldSoft else RoseSoft,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenReports
                    )
                    KpiCard(
                        label = "Expiring / Due",
                        value = "${state.alertMembers.size}",
                        subtitle = "${state.expiringMembers.size} soon · ${state.expiredMembers.size} expired",
                        icon = Icons.Rounded.NotificationsActive,
                        iconTint = if (state.alertMembers.isEmpty()) EmeraldActive else AmberExpiring,
                        iconBg = if (state.alertMembers.isEmpty()) EmeraldSoft else AmberSoft,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenMembers
                    )
                }
            }
        }

        // Empty State or Alerts
        if (state.members.isEmpty()) {
            item {
                EmptyMembersCard(
                    title = "Welcome to ${state.profile.gymName.ifBlank { "KO-GYM~" }}",
                    message = "Add your first member or import your existing member spreadsheet (CSV) in seconds.",
                    primaryLabel = "Add Member",
                    onPrimaryClick = onAddMember,
                    secondaryLabel = "Import CSV",
                    onSecondaryClick = onOpenImportCsv
                )
            }
        } else if (state.alertMembers.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Expiry & Renewal Alerts",
                    actionLabel = "View All",
                    onActionClick = onOpenMembers
                )
            }
            items(state.alertMembers.take(5), key = { it.id }) { member ->
                ExpiryAlertCard(
                    member = member,
                    onClick = { onSelectMember(member) },
                    onWhatsApp = { onWhatsAppMember(member) },
                    onRenew = { onRenewMember(member) }
                )
            }
        }

        // Recent Sales / Payments
        if (state.payments.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recent Sales",
                    actionLabel = "Reports",
                    onActionClick = onOpenReports
                )
            }
            items(state.payments.take(4), key = { it.id }) { payment ->
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = payment.memberName,
                                style = MaterialTheme.typography.titleMedium.copy(color = NavyDeep),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${payment.planName.ifBlank { "Membership" }} · ${payment.methodEnum().label} · ${Formatters.daysAgoLabel(payment.paidAtMillis)}",
                                style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "+${Formatters.money(payment.amount, state.currency)}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = EmeraldActive,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    bg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = bg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.height(48.dp).testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(color = NavyDeep),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExpiryAlertCard(
    member: Member,
    onClick: () -> Unit,
    onWhatsApp: () -> Unit,
    onRenew: () -> Unit
) {
    val status = member.status()
    val days = member.daysRemaining()
    val badgeText = when {
        days < 0 -> "Expired ${-days}d ago"
        days == 0 -> "Expires today"
        else -> "Due in ${days}d"
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (status == MemberStatus.EXPIRED) RoseAlert.copy(alpha = 0.35f) else AmberExpiring.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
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
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusBadge(status = status, customText = badgeText)
                    Text(
                        text = member.planName,
                        style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onWhatsApp) {
                Icon(
                    Icons.Rounded.Chat,
                    contentDescription = "Send WhatsApp reminder",
                    tint = WhatsAppGreen,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(onClick = onRenew) {
                Icon(
                    Icons.Rounded.Autorenew,
                    contentDescription = "Renew membership",
                    tint = OrangeAccent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
