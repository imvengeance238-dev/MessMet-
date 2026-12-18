package com.messmate.ai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.messmate.ai.domain.model.*
import com.messmate.ai.ui.components.EmptyStateGlass
import com.messmate.ai.ui.components.GlassModalDialog
import com.messmate.ai.ui.components.GlassPillButton
import com.messmate.ai.ui.components.LiquidGlassCard
import com.messmate.ai.ui.components.MonthSelectorBar
import com.messmate.ai.ui.components.ReadOnlyArchiveBanner
import com.messmate.ai.ui.components.formatTaka
import com.messmate.ai.ui.components.isCurrentMonth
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
                    Text("${filtered.size} item(s)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (isAdmin && canEditMonth) {
                    Button(onClick = { editingPurchase = null; showAddDialog = true }) {
                        Icon(Icons.Outlined.AddShoppingCart, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Item")
                    }
                }
            }
        }

        if (members.size > 1) {
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item(key = "all") {
                    FilterChip(
                        selected = filterPayerUid == null,
                        onClick = { filterPayerUid = null },
                        label = { Text("All (${purchases.size})") }
                    )
                }
                items(members, key = { it.uid }) { m ->
                    FilterChip(
                        selected = filterPayerUid == m.uid,
                        onClick = { filterPayerUid = if (filterPayerUid == m.uid) null else m.uid },
                        label = { Text(m.fullName.split(" ").first()) }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            EmptyStateGlass(Icons.Outlined.ShoppingBasket, "No market purchases", "Add daily market items to calculate the meal rate.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.itemName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${item.purchaseDateIso} • ${item.quantity} ${item.unit} × ${formatTaka(item.unitPrice)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Paid by: ${if (item.paidByUid == "MESS_FUND") "Mess Fund (জমা ফান্ড)" else (memberNames[item.paidByUid] ?: item.paidByUid)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatTaka(item.totalPrice), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (isAdmin && canEditMonth) {
                                    Row {
                                        IconButton(onClick = { editingPurchase = item; showAddDialog = true }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Outlined.Edit, "Edit", modifier = Modifier.size(17.dp))
                                        }
                                        IconButton(onClick = { onDeletePurchase(item) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Outlined.DeleteOutline, "Delete", modifier = Modifier.size(17.dp))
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
        val todayIso = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
        val yesterdayIso = remember { LocalDate.now().minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE) }
        var isQuickTotalMode by remember(editingPurchase) {
            mutableStateOf(editingPurchase == null || (editingPurchase?.quantity == 1.0 && editingPurchase?.unit == "lot"))
        }
        var dateIso by remember(editingPurchase) { mutableStateOf(editingPurchase?.purchaseDateIso ?: todayIso) }
        var itemName by remember(editingPurchase) { mutableStateOf(editingPurchase?.itemName.orEmpty()) }
        var totalAmountInput by remember(editingPurchase) { mutableStateOf(editingPurchase?.totalPrice?.toString() ?: "") }
        var qty by remember(editingPurchase) { mutableStateOf(editingPurchase?.quantity?.toString() ?: "1") }
        var unit by remember(editingPurchase) { mutableStateOf(editingPurchase?.unit ?: "kg") }
        var unitPrice by remember(editingPurchase) { mutableStateOf(editingPurchase?.unitPrice?.toString() ?: "") }
        var paidByUid by remember(editingPurchase, members) {
            mutableStateOf(editingPurchase?.paidByUid ?: "MESS_FUND")
        }
        var notes by remember(editingPurchase) { mutableStateOf(editingPurchase?.notes.orEmpty()) }

        val quickTotalVal = totalAmountInput.toDoubleOrNull() ?: -1.0
        val qtyVal = if (isQuickTotalMode) 1.0 else (qty.toDoubleOrNull() ?: 0.0)
        val priceVal = if (isQuickTotalMode) quickTotalVal else (unitPrice.toDoubleOrNull() ?: -1.0)
        val previewTotal = if (isQuickTotalMode) (if (quickTotalVal > 0) quickTotalVal else 0.0) else (if (qtyVal > 0 && priceVal >= 0) qtyVal * priceVal else 0.0)
        val finalUnit = if (isQuickTotalMode) "lot" else unit.ifBlank { "pcs" }
        val canSave = itemName.isNotBlank() && qtyVal > 0.0 && priceVal > 0.0 && paidByUid.isNotBlank()

        GlassModalDialog(onDismissRequest = { showAddDialog = false }) {
            Text(if (editingPurchase == null) "Add Market" else "Edit Market", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            Box(modifier = Modifier.heightIn(max = 420.dp)) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = isQuickTotalMode,
                            onClick = { isQuickTotalMode = true },
                            label = { Text("Quick Total") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = !isQuickTotalMode,
                            onClick = { isQuickTotalMode = false },
                            label = { Text("Qty × Price") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = itemName, onValueChange = { itemName = it },
                        label = { Text("Item *") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val quickItems = listOf("চাল", "ডাল", "মাছ", "সবজি", "তেল", "ডিম", "পেঁয়াজ", "মুরগি")
                        items(quickItems) { suggestion ->
                            FilterChip(
                                selected = itemName == suggestion,
                                onClick = { itemName = suggestion },
                                label = { Text(suggestion, maxLines = 1) }
                            )
                        }
                    }
                    if (isQuickTotalMode) {
                        OutlinedTextField(
                            value = totalAmountInput, onValueChange = { totalAmountInput = it },
                            label = { Text("Amount (৳) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = qty, onValueChange = { qty = it }, label = { Text("Qty *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true, modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = unit, onValueChange = { unit = it }, label = { Text("Unit") },
                                singleLine = true, modifier = Modifier.weight(1f)
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("kg", "pcs", "L", "gm", "pkt")) { u ->
                                FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u) })
                            }
                        }
                        OutlinedTextField(
                            value = unitPrice, onValueChange = { unitPrice = it }, label = { Text("Unit Price (৳) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Total Market Cost", style = MaterialTheme.typography.labelMedium)
                            Text(formatTaka(previewTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Text("Paid By", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item(key = "MESS_FUND") {
                            FilterChip(
                                selected = paidByUid == "MESS_FUND",
                                onClick = { paidByUid = "MESS_FUND" },
                                label = { Text("Mess Fund", maxLines = 1) }
                            )
                        }
                        items(members, key = { it.uid }) { m ->
                            FilterChip(
                                selected = paidByUid == m.uid,
                                onClick = { paidByUid = m.uid },
                                label = { Text(m.fullName.split(" ").first(), maxLines = 1) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(selected = dateIso == todayIso, onClick = { dateIso = todayIso }, label = { Text("Today") })
                        FilterChip(selected = dateIso == yesterdayIso, onClick = { dateIso = yesterdayIso }, label = { Text("Yesterday") })
                    }
                    OutlinedTextField(
                        value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date") },
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = "Cancel", primary = false, onClick = { showAddDialog = false }, modifier = Modifier.weight(1f))
                GlassPillButton(
                    text = "Save",
                    primary = true,
                    enabled = canSave,
                    onClick = {
                        onSavePurchase(editingPurchase?.id, dateIso, itemName, qtyVal, finalUnit, priceVal, paidByUid, notes)
                        showAddDialog = false
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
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
    val canEditMonth = isCurrentMonth(monthKey)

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

            LazyColumn(
                contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "gas_card") {
                    LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        Text("Monthly Gas Charge ($monthKey)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Default ৳500/member. Changes affect $monthKey only.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = gasText,
                                onValueChange = { gasText = it },
                                enabled = isAdmin && canEditMonth,
                                label = { Text("Gas per member (৳)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (isAdmin && canEditMonth) {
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
                        Text("${member.fullName} — Rent ($monthKey)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = rentInput,
                                onValueChange = { rentInput = it },
                                enabled = isAdmin && canEditMonth,
                                label = { Text("Rent (৳)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (isAdmin && canEditMonth) {
                                FilledTonalButton(onClick = {
                                    onUpdateRent(member.uid, member.fullName, rentInput.toDoubleOrNull() ?: 0.0, "")
                                }) { Text("Update") }
                            }
                        }
                    }
                }
            }
        } else {
            if (isAdmin && canEditMonth) {
                Button(onClick = { showExpenseDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Shared / Individual Expense")
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
            if (otherExpenses.isEmpty()) {
                EmptyStateGlass(Icons.Outlined.ReceiptLong, "No other expenses", "Add internet, electricity, maid, or custom shared expenses.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(otherExpenses, key = { it.id }) { exp ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(exp.expenseName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${exp.dateIso} • ${exp.sharingMethod.name} (${exp.assignedMemberUids.size} members)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        val todayIso = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
        val yesterdayIso = remember { LocalDate.now().minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE) }
        var name by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var dateIso by remember { mutableStateOf(todayIso) }
        var method by remember { mutableStateOf(ExpenseSharingMethod.EQUAL) }
        var selectedUids by remember(members) { mutableStateOf(members.map { it.uid }.toSet()) }
        val customInputs = remember(members) { mutableStateMapOf<String, String>() }

        val amtVal = amount.toDoubleOrNull() ?: 0.0
        val assignedList = remember(method, selectedUids, members) {
            when (method) {
                ExpenseSharingMethod.INDIVIDUAL -> listOfNotNull(selectedUids.firstOrNull() ?: members.firstOrNull()?.uid)
                else -> members.filter { selectedUids.contains(it.uid) }.map { it.uid }
            }
        }
        val customSum = assignedList.sumOf { customInputs[it]?.toDoubleOrNull() ?: 0.0 }
        val customBalanced = method != ExpenseSharingMethod.CUSTOM || Math.abs(customSum - amtVal) < 0.01
        val canSave = name.isNotBlank() && amtVal > 0.0 && assignedList.isNotEmpty() && customBalanced

        GlassModalDialog(onDismissRequest = { showExpenseDialog = false }) {
            Text("Add Expense", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            Box(modifier = Modifier.heightIn(max = 420.dp)) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Expense Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = amount, onValueChange = { amount = it }, label = { Text("Amount (৳) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = dateIso == todayIso, onClick = { dateIso = todayIso }, label = { Text("Today") })
                        FilterChip(selected = dateIso == yesterdayIso, onClick = { dateIso = yesterdayIso }, label = { Text("Yesterday") })
                    }
                    OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ExpenseSharingMethod.entries) { m ->
                            FilterChip(
                                selected = method == m,
                                onClick = { method = m },
                                label = { Text(m.name.lowercase().replaceFirstChar { it.uppercase() }, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    if (members.isNotEmpty()) {
                        Text(
                            if (method == ExpenseSharingMethod.INDIVIDUAL) "Select 1 member:" else "Included members (${assignedList.size}):",
                            style = MaterialTheme.typography.labelMedium
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(members, key = { it.uid }) { m ->
                                val isSel = if (method == ExpenseSharingMethod.INDIVIDUAL) {
                                    assignedList.firstOrNull() == m.uid
                                } else {
                                    selectedUids.contains(m.uid)
                                }
                                FilterChip(
                                    selected = isSel,
                                    onClick = {
                                        selectedUids = if (method == ExpenseSharingMethod.INDIVIDUAL) {
                                            setOf(m.uid)
                                        } else {
                                            if (selectedUids.contains(m.uid)) selectedUids - m.uid else selectedUids + m.uid
                                        }
                                    },
                                    label = { Text(m.fullName.split(" ").first()) }
                                )
                            }
                        }
                    }
                    if (method == ExpenseSharingMethod.EQUAL && assignedList.isNotEmpty() && amtVal > 0.0) {
                        Text(
                            "Split preview: ${formatTaka(amtVal / assignedList.size)} / member",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (method == ExpenseSharingMethod.CUSTOM) {
                        assignedList.forEach { uid ->
                            val mName = members.firstOrNull { it.uid == uid }?.fullName ?: uid
                            OutlinedTextField(
                                value = customInputs[uid].orEmpty(),
                                onValueChange = { customInputs[uid] = it },
                                label = { Text("$mName share (৳)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Text(
                            "Custom total: ${formatTaka(customSum)} / ${formatTaka(amtVal)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (customBalanced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = "Cancel", primary = false, onClick = { showExpenseDialog = false }, modifier = Modifier.weight(1f))
                GlassPillButton(
                    text = "Save",
                    primary = true,
                    enabled = canSave,
                    onClick = {
                        val customMap = if (method == ExpenseSharingMethod.CUSTOM) {
                            assignedList.associateWith { customInputs[it]?.toDoubleOrNull() ?: 0.0 }
                        } else emptyMap()
                        onSaveOtherExpense(name, amtVal, dateIso, method, assignedList, customMap, "")
                        showExpenseDialog = false
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
