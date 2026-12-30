package com.messmate.ai.ui.screens

import com.messmate.ai.ui.components.LocalTopBarOverlayHeight

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.messmate.ai.domain.model.*
import com.messmate.ai.ui.components.*

@Composable
fun MemberDirectoryScreen(
    pagedMembers: LazyPagingItems<Member>,
    searchQuery: String,
    statusFilter: MembershipStatus?,
    sortBy: String,
    isAdmin: Boolean,
    actionMessage: String?,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (MembershipStatus?) -> Unit,
    onSortChange: (String) -> Unit,
    onMemberClick: (String) -> Unit,
    onAddMember: (String, String, String) -> Unit,
    onDismissMessage: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(start = 16.dp, top = LocalTopBarOverlayHeight.current + 12.dp, end = 16.dp, bottom = 16.dp)) {
        if (actionMessage != null) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(actionMessage, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismissMessage) { Text("OK") }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Members", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (isAdmin) {
                    FilledTonalButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Outlined.PersonAdd, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add")
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                label = { Text("Search name, email, or phone") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { onStatusFilterChange(null) },
                    label = { Text("All") }
                )
                FilterChip(
                    selected = statusFilter == MembershipStatus.ACTIVE,
                    onClick = { onStatusFilterChange(MembershipStatus.ACTIVE) },
                    label = { Text("Active") }
                )
                FilterChip(
                    selected = statusFilter == MembershipStatus.INACTIVE,
                    onClick = { onStatusFilterChange(MembershipStatus.INACTIVE) },
                    label = { Text("Inactive") }
                )
                FilterChip(
                    selected = sortBy == "NAME_DESC",
                    onClick = { onSortChange(if (sortBy == "NAME_ASC") "NAME_DESC" else "NAME_ASC") },
                    label = { Text(if (sortBy == "NAME_DESC") "Z-A" else "A-Z") }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            pagedMembers.loadState.refresh is LoadState.Loading -> LoadingStateGlass("Loading members...")
            pagedMembers.itemCount == 0 -> EmptyStateGlass(
                icon = Icons.Outlined.GroupOff,
                title = "No members found",
                message = "Try clearing your search filters or add a new member."
            )
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        count = pagedMembers.itemCount,
                        key = { index -> pagedMembers.peek(index)?.uid ?: index }
                    ) { index ->
                        val member = pagedMembers[index] ?: return@items
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onMemberClick(member.uid) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProfileAvatar(name = member.fullName, photoUrl = member.photoUrl, size = 46.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(member.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(member.phoneNumber, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    AssistChip(
                                        onClick = { onMemberClick(member.uid) },
                                        label = { Text(member.role.name) }
                                    )
                                    Text(
                                        member.status.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (member.status == MembershipStatus.ACTIVE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        GlassModalDialog(onDismissRequest = { showAddDialog = false }) {
            Text("Add Member", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = "Cancel", primary = false, onClick = { showAddDialog = false }, modifier = Modifier.weight(1f))
                GlassPillButton(text = "Add", primary = true, enabled = name.isNotBlank() && phone.isNotBlank(), onClick = { onAddMember(name, email, phone); showAddDialog = false }, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun MemberDetailsScreen(
    member: Member?,
    bill: MonthlyBill?,
    payments: List<Payment>,
    isAdmin: Boolean,
    onEditMember: (String, String, String) -> Unit,
    onToggleStatus: (MembershipStatus) -> Unit,
    onRemoveMember: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showRemoveConfirm by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = LocalTopBarOverlayHeight.current + 12.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (member == null) {
            item { LoadingStateGlass("Loading member details...") }
            return@LazyColumn
        }

        item(key = "profile") {
            LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ProfileAvatar(name = member.fullName, photoUrl = member.photoUrl, size = 60.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${member.role.name} • ${member.status.name}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(member.phoneNumber, style = MaterialTheme.typography.bodyMedium)
                        if (member.email.isNotBlank()) Text(member.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (isAdmin) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(onClick = { showEditDialog = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit")
                        }
                        if (member.role != MemberRole.ADMIN) {
                            OutlinedButton(
                                onClick = {
                                    val next = if (member.status == MembershipStatus.ACTIVE) MembershipStatus.INACTIVE else MembershipStatus.ACTIVE
                                    onToggleStatus(next)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (member.status == MembershipStatus.ACTIVE) "Deactivate" else "Activate")
                            }
                        }
                    }
                    if (member.role != MemberRole.ADMIN) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = { showRemoveConfirm = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Remove Member Permanently")
                        }
                    }
                }
            }
        }

        item(key = "bill") {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Current Month Bill", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                if (bill == null) {
                    Text("No billing data for this month yet.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text("Weighted Meals: ${bill.weightedMeals} × ${formatTaka(bill.mealRate)} = ${formatTaka(bill.mealCost)}")
                    Text("Gas Charge: ${formatTaka(bill.gasCharge)}")
                    Text("Rent: ${formatTaka(bill.rentCharge)}")
                    Text("Other Expenses: ${formatTaka(bill.otherExpenseShare)}")
                    Text("Total Charges: ${formatTaka(bill.totalCharges)}", fontWeight = FontWeight.SemiBold)
                    Text("Market Payer Credit: -${formatTaka(bill.marketPayerCredit)}")
                    Text("Payments Made: -${formatTaka(bill.paymentsTotal)}")
                    Text("Remaining Balance: ${formatTaka(bill.remainingBalance)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item(key = "payment_header") {
            Text("Payment History (${payments.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (payments.isEmpty()) {
            item { EmptyStateGlass(Icons.Outlined.Payments, "No payments yet", "Recorded payments for this member will appear here.") }
        } else {
            items(payments, key = { it.id }) { payment ->
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(payment.paymentDateIso, style = MaterialTheme.typography.titleMedium)
                            Text("${payment.paymentMethod.displayName} ${payment.reference}", style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(formatTaka(payment.amount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showEditDialog && member != null) {
        var name by remember(member) { mutableStateOf(member.fullName) }
        var email by remember(member) { mutableStateOf(member.email) }
        var phone by remember(member) { mutableStateOf(member.phoneNumber) }
        GlassModalDialog(onDismissRequest = { showEditDialog = false }) {
            Text("Edit Member", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = "Cancel", primary = false, onClick = { showEditDialog = false }, modifier = Modifier.weight(1f))
                GlassPillButton(text = "Save", primary = true, enabled = name.isNotBlank() && phone.isNotBlank(), onClick = { onEditMember(name, email, phone); showEditDialog = false }, modifier = Modifier.weight(1f))
            }
        }
    }

    if (showRemoveConfirm && member != null) {
        GlassModalDialog(onDismissRequest = { showRemoveConfirm = false }) {
            Text("Remove ${member.fullName}?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Permanently removes this member.", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = "Cancel", primary = false, onClick = { showRemoveConfirm = false }, modifier = Modifier.weight(1f))
                GlassPillButton(text = "Remove", primary = true, onClick = { showRemoveConfirm = false; onRemoveMember() }, modifier = Modifier.weight(1f))
            }
        }
    }
}
