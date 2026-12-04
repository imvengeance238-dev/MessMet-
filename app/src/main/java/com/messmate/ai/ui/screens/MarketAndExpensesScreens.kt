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
import com.messmate.ai.domain.model.*
import com.messmate.ai.ui.components.EmptyStateGlass
import com.messmate.ai.ui.components.LiquidGlassCard
import com.messmate.ai.ui.components.MonthSelectorBar
import com.messmate.ai.ui.components.ReadOnlyArchiveBanner
import com.messmate.ai.ui.components.isCurrentMonth
import com.messmate.ai.ui.components.formatTaka
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun MarketScreen(
    monthKey: String,
    purchases: List<MarketPurchase>,
    members: List<Member>,
    isAdmin: Boolean,
    feedback: String?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSavePurchase: (String?, String, String, Double, String, Double, String, String) -> Unit,
    onDeletePurchase: (MarketPurchase) -> Unit,
    onDismissFeedback: () -> Unit
) {
    var filterPayerUid by remember { mutableStateOf<String?>(null) }
    var editingPurchase by remember { mutableStateOf<MarketPurchase?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    val canEditMonth = isCurrentMonth(monthKey)

    val memberNames = remember(members) { members.associate { it.uid to it.fullName } }
    val filtered = remember(purchases, filterPayerUid) {
        if (filterPayerUid == null) purchases else purchases.filter { it.paidByUid == filterPayerUid }
    }
    val totalMarket = remember(filtered) { filtered.sumOf { it.totalPrice } }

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
                Column {
                    Text("Market Total", style = MaterialTheme.typography.labelMedium)
                    Text(formatTaka(totalMarket), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("${filtered.size} item(s)", style = MaterialTheme.typography.bodyMedium)
                }
                if (isAdmin) {
                    Button(onClick = { editingPurchase = null; showAddDialog = true }) {
                        Icon(Icons.Outlined.AddShoppingCart, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Item")
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            EmptyStateGlass(Icons.Outlined.ShoppingBasket, "No market purchases", "Add daily market items to calculate the meal rate.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { item ->
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.itemName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("${item.purchaseDateIso} • ${item.quantity} ${item.unit} × ${formatTaka(item.unitPrice)}", style = MaterialTheme.typography.bodyMedium)
                                Text("Paid by: ${memberNames[item.paidByUid] ?: item.paidByUid}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatTaka(item.totalPrice), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (isAdmin) {
                                    Row {
                                        IconButton(onClick = { editingPurchase = item; showAddDialog = true }) {
                                            Icon(Icons.Outlined.Edit, "Edit", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeletePurchase(item) }) {
                                            Icon(Icons.Outlined.DeleteOutline, "Delete", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var dateIso by remember(editingPurchase) {
            mutableStateOf(editingPurchase?.purchaseDateIso ?: LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE))
        }
        var itemName by remember(editingPurchase) { mutableStateOf(editingPurchase?.itemName.orEmpty()) }
        var qty by remember(editingPurchase) { mutableStateOf(editingPurchase?.quantity?.toString() ?: "1") }
        var unit by remember(editingPurchase) { mutableStateOf(editingPurchase?.unit ?: "kg") }
        var unitPrice by remember(editingPurchase) { mutableStateOf(editingPurchase?.unitPrice?.toString() ?: "") }
        var paidByUid by remember(editingPurchase, members) {
            mutableStateOf(editingPurchase?.paidByUid ?: members.firstOrNull()?.uid.orEmpty())
        }
        var notes by remember(editingPurchase) { mutableStateOf(editingPurchase?.notes.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (editingPurchase == null) "Add Market Purchase" else "Edit Market Purchase") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = itemName, onValueChange = { itemName = it }, label = { Text("Item Name *") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qty, onValueChange = { qty = it }, label = { Text("Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(
                        value = unitPrice, onValueChange = { unitPrice = it }, label = { Text("Unit Price (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date (yyyy-MM-dd)") })
                    if (members.isNotEmpty()) {
                        Text("Paid By:", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(members, key = { it.uid }) { m ->
                                FilterChip(
                                    selected = paidByUid == m.uid,
                                    onClick = { paidByUid = m.uid },
                                    label = { Text(m.fullName.split(" ").first()) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSavePurchase(
                        editingPurchase?.id, dateIso, itemName,
                        qty.toDoubleOrNull() ?: 1.0, unit,
                        unitPrice.toDoubleOrNull() ?: 0.0, paidByUid, notes
                    )
                    showAddDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ExpensesScreen(
    monthKey: String,
    members: List<Member>,
    gasConfig: MonthlyGasConfig?,
    rents: List<MemberRentConfig>,
    otherExpenses: List<OtherExpense>,
    isAdmin: Boolean,
    feedback: String?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onUpdateGas: (Double) -> Unit,
    onUpdateRent: (String, String, Double, String) -> Unit,
    onSaveOtherExpense: (String, Double, String, ExpenseSharingMethod, List<String>, Map<String, Double>, String) -> Unit,
    onDismissFeedback: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showExpenseDialog by remember { mutableStateOf(false) }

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
        Spacer(modifier = Modifier.height(10.dp))

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Gas & Rent") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Other (${otherExpenses.size})") })
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (selectedTab == 0) {
            var gasText by remember(gasConfig) {
                mutableStateOf((gasConfig?.gasChargePerMember ?: MonthlyGasConfig.DEFAULT_GAS_CHARGE).toString())
            }
            val rentMap = remember(rents) { rents.associateBy { it.memberUid } }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "gas_card") {
                    LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        Text("Monthly Gas Charge ($monthKey)", style = MaterialTheme.typography.titleMedium)
                        Text("Default ৳500/member. Changes affect $monthKey only.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = gasText,
                                onValueChange = { gasText = it },
                                enabled = isAdmin,
                                label = { Text("Gas per member (৳)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            if (isAdmin) {
                                Button(onClick = { onUpdateGas(gasText.toDoubleOrNull() ?: 500.0) }) { Text("Save") }
                            }
                        }
                    }
                }

                items(members, key = { it.uid }) { member ->
                    var rentInput by remember(rentMap[member.uid]) {
                        mutableStateOf((rentMap[member.uid]?.rentAmount ?: 0.0).toString())
                    }
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("${member.fullName} — Rent ($monthKey)", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = rentInput,
                                onValueChange = { rentInput = it },
                                enabled = isAdmin,
                                label = { Text("Rent (৳)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            if (isAdmin) {
                                FilledTonalButton(onClick = {
                                    onUpdateRent(member.uid, member.fullName, rentInput.toDoubleOrNull() ?: 0.0, "")
                                }) { Text("Update") }
                            }
                        }
                    }
                }
            }
        } else {
            if (isAdmin) {
                Button(onClick = { showExpenseDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Add Shared / Individual Expense")
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
            if (otherExpenses.isEmpty()) {
                EmptyStateGlass(Icons.Outlined.ReceiptLong, "No other expenses", "Add internet, electricity, maid, or custom shared expenses.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(otherExpenses, key = { it.id }) { exp ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(exp.expenseName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${exp.dateIso} • ${exp.sharingMethod.name} (${exp.assignedMemberUids.size} members)", style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(formatTaka(exp.amount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExpenseDialog) {
        var name by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var dateIso by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)) }
        var method by remember { mutableStateOf(ExpenseSharingMethod.EQUAL) }
        var selectedUids by remember(members) { mutableStateOf(members.map { it.uid }.toSet()) }

        AlertDialog(
            onDismissRequest = { showExpenseDialog = false },
            title = { Text("Add Expense") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Expense Name *") })
                    OutlinedTextField(
                        value = amount, onValueChange = { amount = it }, label = { Text("Amount (৳) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date (yyyy-MM-dd)") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExpenseSharingMethod.entries.forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.name) })
                        }
                    }
                    if (method == ExpenseSharingMethod.INDIVIDUAL && members.isNotEmpty()) {
                        Text("Select 1 member:", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(members, key = { it.uid }) { m ->
                                FilterChip(
                                    selected = selectedUids == setOf(m.uid),
                                    onClick = { selectedUids = setOf(m.uid) },
                                    label = { Text(m.fullName.split(" ").first()) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    val assigned = if (method == ExpenseSharingMethod.INDIVIDUAL) {
                        listOf(selectedUids.firstOrNull() ?: members.first().uid)
                    } else {
                        members.map { it.uid }
                    }
                    val custom = if (method == ExpenseSharingMethod.CUSTOM && assigned.isNotEmpty()) {
                        val each = Math.round((amt / assigned.size) * 100.0) / 100.0
                        val map = assigned.associateWith { each }.toMutableMap()
                        val diff = Math.round((amt - map.values.sum()) * 100.0) / 100.0
                        map[assigned.first()] = map.getValue(assigned.first()) + diff
                        map
                    } else emptyMap()
                    onSaveOtherExpense(name, amt, dateIso, method, assigned, custom, "")
                    showExpenseDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showExpenseDialog = false }) { Text("Cancel") } }
        )
    }
}
