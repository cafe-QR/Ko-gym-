package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.Payment
import com.example.data.PaymentMethod
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeSoft
import com.example.ui.theme.RoseAlert

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditExpenseSheet(
    existingExpense: Expense?,
    currencySymbol: String,
    onSave: (Expense) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(existingExpense?.title.orEmpty()) }
    var category by remember { mutableStateOf(existingExpense?.categoryEnum() ?: ExpenseCategory.RENT) }
    var amountText by remember { mutableStateOf(existingExpense?.amount?.toString().orEmpty()) }
    var notes by remember { mutableStateOf(existingExpense?.notes.orEmpty()) }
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
                text = if (existingExpense == null) "Log Gym Expense" else "Edit Expense",
                style = MaterialTheme.typography.headlineSmall.copy(color = NavyDeep)
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; error = null },
                label = { Text("Expense Title *") },
                placeholder = { Text("e.g., Electricity bill, Trainer salary") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("expense_title_input")
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; error = null },
                label = { Text("Amount ($currencySymbol) *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag("expense_amount_input")
            )
            Text("Category", style = MaterialTheme.typography.labelLarge.copy(color = NavyDeep))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExpenseCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OrangeSoft,
                            selectedLabelColor = OrangeAccent
                        )
                    )
                }
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes / Vendor (optional)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            if (error != null) {
                Text(error!!, color = RoseAlert, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val amt = amountText.toDoubleOrNull()
                    if (cleanTitle.isEmpty()) {
                        error = "Enter a short title for this expense."
                        return@Button
                    }
                    if (amt == null || amt <= 0.0) {
                        error = "Enter a valid positive amount."
                        return@Button
                    }
                    val expense = existingExpense?.copy(
                        title = cleanTitle,
                        category = category.name,
                        amount = amt,
                        notes = notes.trim()
                    ) ?: Expense(
                        title = cleanTitle,
                        category = category.name,
                        amount = amt,
                        incurredAtMillis = System.currentTimeMillis(),
                        notes = notes.trim()
                    )
                    onSave(expense)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_expense_button")
            ) {
                Text(if (existingExpense == null) "Save Expense" else "Update Expense")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentSheet(
    currencySymbol: String,
    onSave: (Payment) -> Unit,
    onDismiss: () -> Unit
) {
    var memberName by remember { mutableStateOf("") }
    var planName by remember { mutableStateOf("Walk-In / PT") }
    var amountText by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var note by remember { mutableStateOf("") }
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
            Text("Record Sale / Payment", style = MaterialTheme.typography.headlineSmall.copy(color = NavyDeep))
            OutlinedTextField(
                value = memberName,
                onValueChange = { memberName = it; error = null },
                label = { Text("Customer / Member Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = planName,
                    onValueChange = { planName = it },
                    label = { Text("Item / Plan") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text("Amount ($currencySymbol)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.9f)
                )
            }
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
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (error != null) {
                Text(error!!, color = RoseAlert, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (memberName.isBlank()) {
                        error = "Enter a customer or member name."
                        return@Button
                    }
                    if (amt == null || amt <= 0.0) {
                        error = "Enter a valid positive amount."
                        return@Button
                    }
                    onSave(
                        Payment(
                            memberName = memberName.trim(),
                            planName = planName.trim(),
                            amount = amt,
                            method = method.name,
                            note = note.trim(),
                            paidAtMillis = System.currentTimeMillis()
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldActive),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Save Payment")
            }
        }
    }
}
