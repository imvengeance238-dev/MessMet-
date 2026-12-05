package com.messmate.ai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.messmate.ai.domain.engine.MonthlyCalculationSummary
import com.messmate.ai.domain.engine.MonthlyClosingValidationResult
import com.messmate.ai.domain.model.*
import com.messmate.ai.ui.components.*
import com.messmate.ai.ui.theme.LocalGlassPalette
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun PaymentsScreen(
    monthKey: String,
    members: List<Member>,
    payments: List<Payment>,
    marketPurchases: List<MarketPurchase> = emptyList(),
    isAdmin: Boolean,
    feedback: String?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSavePayment: (String, String, Double, String, PaymentMethod, String, String) -> Unit,
    onDismissFeedback: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val canEditMonth = isCurrentMonth(monthKey)
    val memberNames = remember(members) { members.associate { it.uid to it.fullName } }
    val totalDirectPaid = remember(payments) { payments.sumOf { it.amount } }
    val totalMarketCredit = remember(marketPurchases) { marketPurchases.sumOf { it.totalPrice } }
    val combinedTotal = totalDirectPaid + totalMarketCredit

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (feedback != null) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(feedback, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismissFeedback) { Text("OK") }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        MonthSelectorBar(monthKey = monthKey, onPreviousMonth = onPreviousMonth, onNextMonth = onNextMonth)
        if (!canEditMonth) {
            Spacer(modifier = Modifier.height(8.dp))
            ReadOnlyArchiveBanner(monthKey)
        }
        Spacer(modifier = Modifier.height(10.dp))

        LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Payments & Market Credits", style = MaterialTheme.typography.labelMedium)
                    Text(formatTaka(combinedTotal), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Cash/Transfer: ${formatTaka(totalDirectPaid)} • Market: ${formatTaka(totalMarketCredit)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isAdmin && canEditMonth && members.isNotEmpty()) {
                    Button(onClick = { showAddDialog = true }) { Text("Record") }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (payments.isEmpty() && marketPurchases.isEmpty()) {
            EmptyStateGlass(Icons.Outlined.Payments, "No payments recorded", "Cash payments and market credits for $monthKey will appear here.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(payments, key = { "pay_${it.id}" }) { p ->
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(memberNames[p.memberUid] ?: p.memberUid, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("${p.paymentDateIso} • ${p.paymentMethod.displayName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (p.reference.isNotBlank()) Text("Ref: ${p.reference}", style = MaterialTheme.typography.labelMedium)
                            }
                            Text("+${formatTaka(p.amount)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = LocalGlassPalette.current.positive)
                        }
                    }
                }
                items(marketPurchases, key = { "mkt_${it.id}" }) { m ->
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(memberNames[m.paidByUid] ?: m.paidByUid, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Surface(
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            "MARKET CREDIT",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text("${m.purchaseDateIso} • Market: ${m.itemName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("+${formatTaka(m.totalPrice)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var selectedMemberUid by remember { mutableStateOf(members.first().uid) }
        var amount by remember { mutableStateOf("") }
        var dateIso by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)) }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        var reference by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Record Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(members, key = { it.uid }) { m ->
                            FilterChip(
                                selected = selectedMemberUid == m.uid,
                                onClick = { selectedMemberUid = m.uid },
                                label = { Text(m.fullName.split(" ").first()) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = amount, onValueChange = { amount = it }, label = { Text("Amount (৳) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date (yyyy-MM-dd)") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(PaymentMethod.CASH, PaymentMethod.BKASH, PaymentMethod.NAGAD).forEach { pm ->
                            FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(pm.displayName) })
                        }
                    }
                    OutlinedTextField(value = reference, onValueChange = { reference = it }, label = { Text("Reference / TxID") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val mName = memberNames[selectedMemberUid] ?: selectedMemberUid
                    onSavePayment(selectedMemberUid, mName, amount.toDoubleOrNull() ?: 0.0, dateIso, method, reference, "")
                    showAddDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun MonthlyBillsScreen(
    monthKey: String,
    summary: MonthlyCalculationSummary,
    snapshot: MonthlySnapshot?,
    validationResult: MonthlyClosingValidationResult?,
    isAdmin: Boolean,
    feedback: String?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onCheckCloseValidation: () -> Unit,
    onConfirmCloseMonth: () -> Unit,
    onReopenMonth: (String) -> Unit,
    onDismissValidation: () -> Unit,
    onDismissFeedback: () -> Unit
) {
    var showReopenDialog by remember { mutableStateOf(false) }
    val isClosed = snapshot?.isClosed == true
    val canEditMonth = isCurrentMonth(monthKey)
    val glass = LocalGlassPalette.current

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (feedback != null) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(feedback, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismissFeedback) { Text("OK") }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        MonthSelectorBar(monthKey = monthKey, isClosed = isClosed, onPreviousMonth = onPreviousMonth, onNextMonth = onNextMonth)
        Spacer(modifier = Modifier.height(10.dp))

        LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Meal Rate: ${formatTaka(summary.mealRate)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Total Meals: ${summary.totalWeightedMeals} • Market: ${formatTaka(summary.totalMarketExpense)}", style = MaterialTheme.typography.bodyMedium)
                }
                if (isAdmin && canEditMonth) {
                    if (isClosed) {
                        OutlinedButton(onClick = { showReopenDialog = true }) { Text("Reopen") }
                    } else {
                        Button(onClick = onCheckCloseValidation) { Text("Close Month") }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (summary.bills.isEmpty()) {
            EmptyStateGlass(Icons.Outlined.Receipt, "No bills generated", "Add members and activity to view itemized monthly bills.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(summary.bills, key = { it.id }) { bill ->
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(bill.memberName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Due: ${formatTaka(bill.remainingBalance)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (bill.remainingBalance > 0) glass.warning else glass.positive
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Meals (${bill.weightedMeals}): ${formatTaka(bill.mealCost)} • Gas: ${formatTaka(bill.gasCharge)}", style = MaterialTheme.typography.bodyMedium)
                        Text("Rent: ${formatTaka(bill.rentCharge)} • Other: ${formatTaka(bill.otherExpenseShare)}", style = MaterialTheme.typography.bodyMedium)
                        Text("Total Charges: ${formatTaka(bill.totalCharges)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Market Credit: -${formatTaka(bill.marketPayerCredit)} • Payments: -${formatTaka(bill.paymentsTotal)}", style = MaterialTheme.typography.bodyMedium)
                        Text("Net Payable: ${formatTaka(bill.netPayable)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    if (validationResult != null) {
        AlertDialog(
            onDismissRequest = onDismissValidation,
            title = { Text(if (validationResult.canClose) "Confirm Monthly Closing" else "Cannot Close Month") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (validationResult.blockers.isNotEmpty()) {
                        validationResult.blockers.forEach { Text("• $it", color = glass.negative) }
                    } else {
                        Text("All validations passed. Closing $monthKey will freeze meal rate (${formatTaka(summary.mealRate)}), rent, gas, and individual bill snapshots.")
                        validationResult.warnings.forEach { Text("Note: $it", color = glass.warning) }
                    }
                }
            },
            confirmButton = {
                if (validationResult.canClose) {
                    Button(onClick = onConfirmCloseMonth) { Text("Freeze & Close") }
                }
            },
            dismissButton = { TextButton(onClick = onDismissValidation) { Text("Close") } }
        )
    }

    if (showReopenDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReopenDialog = false },
            title = { Text("Reopen Closed Month") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Adjustment Reason *") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = { onReopenMonth(reason); showReopenDialog = false },
                    enabled = reason.isNotBlank()
                ) { Text("Reopen") }
            },
            dismissButton = { TextButton(onClick = { showReopenDialog = false }) { Text("Cancel") } }
        )
    }
}
