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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Expense
import com.example.data.Formatters
import com.example.data.Payment
import com.example.data.ReportRange
import com.example.ui.components.BreakdownBarList
import com.example.ui.components.RevenueExpenseBarChart
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySlate
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeSoft
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateTextSecondary
import com.example.viewmodel.GymUiState

@Composable
fun ReportsScreen(
    state: GymUiState,
    onRangeChange: (ReportRange) -> Unit,
    onRecordPayment: () -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (Expense) -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    onDeletePayment: (Payment) -> Unit,
    onExportReportCsv: () -> Unit
) {
    var ledgerTab by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Sales & Profit",
                        style = MaterialTheme.typography.headlineMedium.copy(color = NavyDeep)
                    )
                    Text(
                        text = "Track revenue, expenses & net profit",
                        style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary)
                    )
                }
                OutlinedButton(
                    onClick = onExportReportCsv,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Download, null, tint = NavyDeep, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("CSV", color = NavyDeep)
                }
            }
        }

        // Timeframe Chips
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReportRange.entries.forEach { range ->
                    FilterChip(
                        selected = state.reportRange == range,
                        onClick = { onRangeChange(range) },
                        label = { Text(range.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OrangeSoft,
                            selectedLabelColor = OrangeAccent
                        )
                    )
                }
            }
        }

        // Net Profit Hero Card
        item {
            val isPositive = state.scopedNetProfit >= 0
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = NavyDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(NavyDeep, NavySlate)))
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "NET PROFIT (${state.reportRange.label.uppercase()})",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                            )
                            Surface(
                                color = (if (isPositive) EmeraldActive else RoseAlert).copy(alpha = 0.22f),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = "${state.profitMarginPercent}% margin",
                                    color = if (isPositive) EmeraldActive else RoseAlert,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = Formatters.money(state.scopedNetProfit, state.currency),
                            style = MaterialTheme.typography.displayLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Text("Total Sales", style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.65f)))
                                    Text(
                                        Formatters.money(state.scopedRevenue, state.currency),
                                        style = MaterialTheme.typography.titleLarge.copy(color = EmeraldActive, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Text("Total Expenses", style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.65f)))
                                    Text(
                                        Formatters.money(state.scopedExpenseTotal, state.currency),
                                        style = MaterialTheme.typography.titleLarge.copy(color = RoseAlert, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Log Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRecordPayment,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldActive),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("record_sale_button")
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Log Sale")
                }
                Button(
                    onClick = onAddExpense,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("log_expense_button")
                ) {
                    Icon(Icons.Rounded.ReceiptLong, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Log Expense")
                }
            }
        }

        // Sales vs Expenses Trend Chart
        item {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Sales vs Expenses Trend", style = MaterialTheme.typography.titleLarge.copy(color = NavyDeep))
                    Spacer(Modifier.height(10.dp))
                    RevenueExpenseBarChart(buckets = state.chartBuckets)
                }
            }
        }

        // Breakdowns
        item {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Revenue by Plan", style = MaterialTheme.typography.titleLarge.copy(color = NavyDeep))
                    BreakdownBarList(
                        items = state.revenueByPlan,
                        currencySymbol = state.currency,
                        barColor = EmeraldActive,
                        emptyText = "No sales logged in this period yet."
                    )
                }
            }
        }
        item {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Expenses by Category", style = MaterialTheme.typography.titleLarge.copy(color = NavyDeep))
                    BreakdownBarList(
                        items = state.expensesByCategory,
                        currencySymbol = state.currency,
                        barColor = RoseAlert,
                        emptyText = "No expenses logged in this period yet."
                    )
                }
            }
        }

        // Ledger Switcher
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = ledgerTab == 0,
                    onClick = { ledgerTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = { Icon(Icons.Rounded.Payments, null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text("Sales (${state.scopedPayments.size})")
                }
                SegmentedButton(
                    selected = ledgerTab == 1,
                    onClick = { ledgerTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = { Icon(Icons.Rounded.ReceiptLong, null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text("Expenses (${state.scopedExpenses.size})")
                }
            }
        }

        if (ledgerTab == 0) {
            if (state.scopedPayments.isEmpty()) {
                item {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "No payment transactions recorded yet.",
                            color = SlateTextSecondary,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(state.scopedPayments, key = { it.id }) { pay ->
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(EmeraldSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Payments, null, tint = EmeraldActive, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pay.memberName, style = MaterialTheme.typography.titleSmall.copy(color = NavyDeep), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${pay.planName.ifBlank { "Payment" }} · ${pay.methodEnum().label} · ${Formatters.shortDate(pay.paidAtMillis)}",
                                    style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                "+${Formatters.money(pay.amount, state.currency)}",
                                style = MaterialTheme.typography.titleSmall.copy(color = EmeraldActive, fontWeight = FontWeight.Bold)
                            )
                            IconButton(onClick = { onDeletePayment(pay) }) {
                                Icon(Icons.Rounded.Delete, "Delete payment", tint = SlateTextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        } else {
            if (state.scopedExpenses.isEmpty()) {
                item {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "No expenses logged yet. Add rent, salaries, equipment or utility costs to see accurate net profit.",
                            color = SlateTextSecondary,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(state.scopedExpenses, key = { it.id }) { expense ->
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RoseSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.ReceiptLong, null, tint = RoseAlert, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(expense.title, style = MaterialTheme.typography.titleSmall.copy(color = NavyDeep), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${expense.categoryEnum().label} · ${Formatters.shortDate(expense.incurredAtMillis)}",
                                    style = MaterialTheme.typography.bodySmall.copy(color = SlateTextSecondary)
                                )
                            }
                            Text(
                                "-${Formatters.money(expense.amount, state.currency)}",
                                style = MaterialTheme.typography.titleSmall.copy(color = RoseAlert, fontWeight = FontWeight.Bold)
                            )
                            IconButton(onClick = { onEditExpense(expense) }) {
                                Icon(Icons.Rounded.Edit, "Edit expense", tint = NavyDeep, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteExpense(expense) }) {
                                Icon(Icons.Rounded.Delete, "Delete expense", tint = SlateTextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
