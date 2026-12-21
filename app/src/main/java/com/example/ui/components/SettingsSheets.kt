package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MembershipPlan
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SlateSurfaceVariant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditPlanSheet(
    existingPlan: MembershipPlan?,
    currencySymbol: String,
    onSave: (MembershipPlan) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existingPlan?.name.orEmpty()) }
    var priceText by remember { mutableStateOf(existingPlan?.price?.toString().orEmpty()) }
    var daysText by remember { mutableStateOf((existingPlan?.durationDays ?: 30).toString()) }
    var description by remember { mutableStateOf(existingPlan?.description.orEmpty()) }
    var active by remember { mutableStateOf(existingPlan?.active ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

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
                text = if (existingPlan == null) "Create Membership Plan" else "Edit Plan",
                style = MaterialTheme.typography.headlineSmall.copy(color = NavyDeep)
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                label = { Text("Plan Name *") },
                placeholder = { Text("e.g., Gold Annual, Student Monthly") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it; error = null },
                    label = { Text("Price ($currencySymbol) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = daysText,
                    onValueChange = { daysText = it; error = null },
                    label = { Text("Days *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Perks / Description") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Active & included in website sync", style = MaterialTheme.typography.bodyMedium.copy(color = NavyDeep))
                Switch(
                    checked = active,
                    onCheckedChange = { active = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = OrangeAccent)
                )
            }
            if (error != null) {
                Text(error!!, color = RoseAlert, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val price = priceText.toDoubleOrNull()
                    val days = daysText.toIntOrNull()
                    if (cleanName.isEmpty()) {
                        error = "Plan name is required."
                        return@Button
                    }
                    if (price == null || price < 0.0) {
                        error = "Enter a valid price."
                        return@Button
                    }
                    if (days == null || days < 1) {
                        error = "Duration must be at least 1 day."
                        return@Button
                    }
                    val plan = existingPlan?.copy(
                        name = cleanName,
                        price = price,
                        durationDays = days,
                        description = description.trim(),
                        active = active
                    ) ?: MembershipPlan(
                        name = cleanName,
                        price = price,
                        durationDays = days,
                        description = description.trim(),
                        active = active
                    )
                    onSave(plan)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (existingPlan == null) "Save Plan" else "Update Plan")
            }
        }
    }
}

@Composable
fun WebhookPayloadDialog(
    payloadJson: String,
    webhookUrl: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Website JSON Payload", color = NavyDeep) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (webhookUrl.isBlank()) "Configure an HTTPS webhook URL in Settings to send this payload."
                    else "POST → $webhookUrl",
                    style = MaterialTheme.typography.bodySmall,
                    color = NavyDeep
                )
                Surface(
                    color = SlateSurfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    Text(
                        text = payloadJson.ifBlank { "{}" },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = NavyDeep,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = OrangeAccent) }
        }
    )
}
