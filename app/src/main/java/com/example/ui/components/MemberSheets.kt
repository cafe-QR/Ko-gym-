package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CsvImportPreview
import com.example.data.Formatters
import com.example.data.Member
import com.example.data.MemberStatus
import com.example.data.MembershipPlan
import com.example.data.ONE_DAY_MILLIS
import com.example.data.Payment
import com.example.data.PaymentMethod
import com.example.ui.theme.AmberExpiring
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeSoft
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.WhatsAppGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditMemberSheet(
    existingMember: Member?,
    plans: List<MembershipPlan>,
    currencySymbol: String,
    onSave: (Member, Boolean, PaymentMethod) -> Unit,
    onDismiss: () -> Unit
) {
    val activePlans = remember(plans) { plans.filter { it.active }.ifEmpty { plans } }
    val initialPlan = remember(existingMember, activePlans) {
        activePlans.firstOrNull { it.id == existingMember?.planId }
            ?: activePlans.firstOrNull { it.name == existingMember?.planName }
            ?: activePlans.firstOrNull()
    }

    var fullName by remember { mutableStateOf(existingMember?.fullName.orEmpty()) }
    var phone by remember { mutableStateOf(existingMember?.phone.orEmpty()) }
    var email by remember { mutableStateOf(existingMember?.email.orEmpty()) }
    var selectedPlanId by remember { mutableStateOf(initialPlan?.id.orEmpty()) }
    var selectedPlanName by remember { mutableStateOf(existingMember?.planName?.ifBlank { null } ?: initialPlan?.name ?: "Monthly") }
    var durationDays by remember { mutableStateOf((initialPlan?.durationDays ?: 30).toString()) }
    var amountPaid by remember {
        mutableStateOf(
            if (existingMember != null) existingMember.amountPaid.toString()
            else (initialPlan?.price ?: 49.0).toString()
        )
    }
    var notes by remember { mutableStateOf(existingMember?.notes.orEmpty()) }
    var recordPayment by remember { mutableStateOf(existingMember == null) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingMember == null) "Add New Member" else "Edit Member",
                style = MaterialTheme.typography.headlineSmall.copy(color = NavyDeep)
            )

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; validationError = null },
                label = { Text("Full Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("member_name_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone / WhatsApp") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f).testTag("member_phone_input")
                )
                OutlinedTextField(
                    value = amountPaid,
                    onValueChange = { amountPaid = it },
                    label = { Text("Fee ($currencySymbol)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.8f)
                )
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email (optional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )

            if (activePlans.isNotEmpty()) {
                Text("Select Membership Plan", style = MaterialTheme.typography.labelLarge.copy(color = NavyDeep))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activePlans.forEach { plan ->
                        val selected = selectedPlanId == plan.id || (selectedPlanId.isBlank() && selectedPlanName == plan.name)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedPlanId = plan.id
                                selectedPlanName = plan.name
                                durationDays = plan.durationDays.toString()
                                if (existingMember == null) {
                                    amountPaid = plan.price.toString()
                                }
                            },
                            label = { Text("${plan.name} · ${Formatters.money(plan.price, currencySymbol)}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OrangeSoft,
                                selectedLabelColor = OrangeAccent
                            )
                        )
                    }
                }
            }

            if (existingMember == null) {
                OutlinedTextField(
                    value = durationDays,
                    onValueChange = { durationDays = it },
                    label = { Text("Validity (days)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Record payment in sales report", style = MaterialTheme.typography.bodyMedium.copy(color = NavyDeep))
                    Switch(
                        checked = recordPayment,
                        onCheckedChange = { recordPayment = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = OrangeAccent)
                    )
                }
                if (recordPayment) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaymentMethod.entries.forEach { pm ->
                            FilterChip(
                                selected = method == pm,
                                onClick = { method = pm },
                                label = { Text(pm.label) }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (goal, locker, trainer)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (validationError != null) {
                Text(validationError!!, color = RoseAlert, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val trimmed = fullName.trim()
                    if (trimmed.isEmpty()) {
                        validationError = "Please enter the member's full name."
                        return@Button
                    }
                    val fee = amountPaid.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val days = durationDays.toIntOrNull()?.coerceIn(1, 3650) ?: 30
                    val now = System.currentTimeMillis()
                    val member = if (existingMember == null) {
                        Member(
                            fullName = trimmed,
                            phone = phone.trim(),
                            email = email.trim(),
                            planId = selectedPlanId,
                            planName = selectedPlanName,
                            startDateMillis = now,
                            expiryDateMillis = now + days * ONE_DAY_MILLIS,
                            amountPaid = fee,
                            notes = notes.trim()
                        )
                    } else {
                        existingMember.copy(
                            fullName = trimmed,
                            phone = phone.trim(),
                            email = email.trim(),
                            planId = selectedPlanId,
                            planName = selectedPlanName,
                            amountPaid = fee,
                            notes = notes.trim()
                        )
                    }
                    onSave(member, recordPayment, method)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_member_button")
            ) {
                Text(if (existingMember == null) "Save Member" else "Update Member")
            }
        }
    }
}

@Composable
fun RenewMemberDialog(
    member: Member,
    plans: List<MembershipPlan>,
    currencySymbol: String,
    onConfirm: (planId: String, planName: String, durationDays: Int, amount: Double, method: PaymentMethod, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val activePlans = remember(plans) { plans.filter { it.active }.ifEmpty { plans } }
    val initialPlan = activePlans.firstOrNull { it.name == member.planName } ?: activePlans.firstOrNull()
    var planId by remember { mutableStateOf(initialPlan?.id.orEmpty()) }
    var planName by remember { mutableStateOf(initialPlan?.name ?: member.planName.ifBlank { "Monthly" }) }
    var daysText by remember { mutableStateOf((initialPlan?.durationDays ?: 30).toString()) }
    var amountText by remember { mutableStateOf((initialPlan?.price ?: 49.0).toString()) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Renew ${member.fullName}", color = NavyDeep) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activePlans.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activePlans.forEach { plan ->
                            FilterChip(
                                selected = planId == plan.id && planName == plan.name,
                                onClick = {
                                    planId = plan.id
                                    planName = plan.name
                                    daysText = plan.durationDays.toString()
                                    amountText = plan.price.toString()
                                },
                                label = { Text(plan.name) }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = daysText,
                        onValueChange = { daysText = it },
                        label = { Text("Days") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Fee ($currencySymbol)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(
                            selected = method == pm,
                            onClick = { method = pm },
                            label = { Text(pm.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val days = daysText.toIntOrNull()?.coerceIn(1, 3650) ?: 30
                    val amt = amountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onConfirm(planId, planName, days, amt, method, note)
                },
                colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent)
            ) {
                Text("Confirm Renewal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = NavyDeep) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberDetailSheet(
    member: Member,
    payments: List<Payment>,
    checkInCount: Int,
    isCheckedInToday: Boolean,
    currencySymbol: String,
    onCheckInToggle: () -> Unit,
    onRenew: () -> Unit,
    onWhatsApp: () -> Unit,
    onCall: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val status = member.status()
    val days = member.daysRemaining()
    val progressColor = when (status) {
        MemberStatus.ACTIVE -> EmeraldActive
        MemberStatus.EXPIRING_SOON -> AmberExpiring
        MemberStatus.EXPIRED -> RoseAlert
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MemberAvatar(name = member.fullName, status = status, size = 56.dp)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(member.fullName, style = MaterialTheme.typography.headlineSmall.copy(color = NavyDeep))
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${member.planName.ifBlank { "Standard" }} · ${if (days < 0) "Expired ${-days}d ago" else "$days days left"}",
                        style = MaterialTheme.typography.bodyMedium.copy(color = SlateTextSecondary)
                    )
                }
                StatusBadge(status = status)
            }

            // Duration Progress
            LinearProgressIndicator(
                progress = { member.durationProgress() },
                color = progressColor,
                trackColor = SlateSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Joined: ${Formatters.date(member.startDateMillis)}", style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary))
                Text("Expires: ${Formatters.date(member.expiryDateMillis)}", style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary))
            }

            // Quick Actions Grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onCheckInToggle,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCheckedInToday) EmeraldActive else NavyDeep
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isCheckedInToday) "Checked In" else "Check In")
                }
                Button(
                    onClick = onRenew,
                    colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Autorenew, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Renew")
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onWhatsApp,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, WhatsAppGreen),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Chat, null, tint = WhatsAppGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp", color = WhatsAppGreen)
                }
                OutlinedButton(
                    onClick = onCall,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Call, null, tint = NavyDeep, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Call", color = NavyDeep)
                }
            }

            // Stats Strip
            Surface(
                color = SlateSurfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(Formatters.money(member.amountPaid, currencySymbol), style = MaterialTheme.typography.titleLarge.copy(color = NavyDeep))
                        Text("Total Paid", style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(checkInCount.toString(), style = MaterialTheme.typography.titleLarge.copy(color = NavyDeep))
                        Text("Check-Ins", style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary))
                    }
                }
            }

            if (member.phone.isNotBlank() || member.email.isNotBlank() || member.notes.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (member.phone.isNotBlank()) Text("Phone: ${member.phone}", style = MaterialTheme.typography.bodyMedium.copy(color = NavyDeep))
                    if (member.email.isNotBlank()) Text("Email: ${member.email}", style = MaterialTheme.typography.bodyMedium.copy(color = NavyDeep))
                    if (member.notes.isNotBlank()) Text("Notes: ${member.notes}", style = MaterialTheme.typography.bodyMedium.copy(color = SlateTextSecondary))
                }
            }

            if (payments.isNotEmpty()) {
                HorizontalDivider(color = SlateBorder)
                Text("Payment History", style = MaterialTheme.typography.titleMedium.copy(color = NavyDeep))
                payments.take(6).forEach { pay ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(pay.note.ifBlank { pay.planName }, style = MaterialTheme.typography.bodyMedium.copy(color = NavyDeep))
                            Text("${Formatters.date(pay.paidAtMillis)} · ${pay.methodEnum().label}", style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary))
                        }
                        Text(
                            Formatters.money(pay.amount, currencySymbol),
                            style = MaterialTheme.typography.titleSmall.copy(color = EmeraldActive, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, null, tint = NavyDeep, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit", color = NavyDeep)
                }
                TextButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, null, tint = RoseAlert, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete", color = RoseAlert)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CsvImportSheet(
    preview: CsvImportPreview?,
    isImporting: Boolean,
    currencySymbol: String,
    onPickCsvFile: () -> Unit,
    onSaveSampleTemplate: () -> Unit,
    onConfirmImport: (createPayments: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var createPayments by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(OrangeSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.UploadFile, null, tint = OrangeAccent)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Import Previous Members", style = MaterialTheme.typography.headlineSmall.copy(color = NavyDeep))
                    Text("Bring spreadsheets from Excel or Google Sheets", style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary))
                }
            }

            if (preview == null) {
                Surface(
                    color = SlateSurfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Supported CSV columns (auto-detected):", style = MaterialTheme.typography.titleSmall.copy(color = NavyDeep))
                        Text(
                            "Full Name, Phone, Email, Plan, Join Date, Expiry Date, Amount Paid, Notes",
                            style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary)
                        )
                    }
                }
                Button(
                    onClick = onPickCsvFile,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pick_csv_button")
                ) {
                    Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Choose CSV File")
                }
                OutlinedButton(
                    onClick = onSaveSampleTemplate,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Description, null, tint = NavyDeep, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save Sample CSV Template", color = NavyDeep)
                }
            } else {
                Surface(
                    color = EmeraldSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(preview.fileName, style = MaterialTheme.typography.titleSmall.copy(color = NavyDeep))
                            Text(
                                "${preview.validCount} ready to import · ${preview.skippedCount} skipped",
                                style = MaterialTheme.typography.bodySmall.copy(color = EmeraldActive)
                            )
                        }
                        TextButton(onClick = onPickCsvFile) { Text("Change", color = NavyDeep) }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(preview.rows.take(50)) { row ->
                        Surface(
                            color = if (row.error == null) Color.White else RoseSoft,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (row.error == null) SlateBorder else RoseAlert.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = row.fullName.ifBlank { "Row ${row.rowNumber}" },
                                        style = MaterialTheme.typography.titleSmall.copy(color = NavyDeep)
                                    )
                                    Text(
                                        text = row.error ?: "${row.planName} · Exp ${Formatters.shortDate(row.expiryDateMillis)} · ${row.phone}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = if (row.error == null) SlateTextSecondary else RoseAlert
                                        )
                                    )
                                }
                                if (row.amountPaid > 0) {
                                    Text(
                                        Formatters.money(row.amountPaid, currencySymbol),
                                        style = MaterialTheme.typography.labelLarge.copy(color = NavyDeep)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Also log amounts in sales report",
                        style = MaterialTheme.typography.bodyMedium.copy(color = NavyDeep)
                    )
                    Switch(
                        checked = createPayments,
                        onCheckedChange = { createPayments = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = OrangeAccent)
                    )
                }

                Button(
                    onClick = { onConfirmImport(createPayments) },
                    enabled = preview.validCount > 0 && !isImporting,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_csv_import_button")
                ) {
                    if (isImporting) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("Import ${preview.validCount} Members")
                    }
                }
            }
        }
    }
}
