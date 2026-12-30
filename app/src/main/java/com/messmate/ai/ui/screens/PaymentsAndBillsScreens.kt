package com.messmate.ai.ui.screens

import com.messmate.ai.ui.components.LocalTopBarOverlayHeight

import android.content.Intent
import java.io.FileOutputStream
import java.io.File
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.core.content.FileProvider
import android.graphics.RectF
import android.graphics.Paint
import android.graphics.Canvas
import android.graphics.Bitmap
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.messmate.ai.domain.engine.MonthlyCalculationSummary
import com.messmate.ai.domain.engine.MonthlyClosingValidationResult
import com.messmate.ai.domain.model.*
import com.messmate.ai.ui.components.*
import com.messmate.ai.ui.theme.LocalGlassPalette
import com.messmate.ai.ui.theme.LocalStrings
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
    val personalMarketPurchases = remember(marketPurchases) { marketPurchases.filter { it.paidByUid != "MESS_FUND" } }
    val totalMarketCredit = remember(personalMarketPurchases) { personalMarketPurchases.sumOf { it.totalPrice } }
    val combinedTotal = totalDirectPaid + totalMarketCredit

    Column(modifier = Modifier.fillMaxSize().padding(start = 16.dp, top = LocalTopBarOverlayHeight.current + 12.dp, end = 16.dp, bottom = 16.dp)) {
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

        if (payments.isEmpty() && personalMarketPurchases.isEmpty()) {
            EmptyStateGlass(Icons.Outlined.Payments, "No payments recorded", "Cash payments and market credits for $monthKey will appear here.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                items(personalMarketPurchases, key = { "mkt_${it.id}" }) { m ->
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

        val payAmtVal = amount.toDoubleOrNull() ?: 0.0
        GlassModalDialog(onDismissRequest = { showAddDialog = false }) {
            Text("Record Payment", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(members, key = { it.uid }) { m ->
                    FilterChip(
                        selected = selectedMemberUid == m.uid,
                        onClick = { selectedMemberUid = m.uid },
                        label = { Text(m.fullName.split(" ").first(), maxLines = 1) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = amount, onValueChange = { amount = it }, label = { Text("Amount (৳) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(PaymentMethod.CASH, PaymentMethod.BKASH, PaymentMethod.NAGAD).forEach { pm ->
                    FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(pm.displayName, maxLines = 1) })
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = reference, onValueChange = { reference = it }, label = { Text("Reference / TxID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = "Cancel", primary = false, onClick = { showAddDialog = false }, modifier = Modifier.weight(1f))
                GlassPillButton(
                    text = "Save",
                    primary = true,
                    enabled = payAmtVal > 0.0,
                    onClick = {
                        val mName = memberNames[selectedMemberUid] ?: selectedMemberUid
                        onSavePayment(selectedMemberUid, mName, payAmtVal, dateIso, method, reference, "")
                        showAddDialog = false
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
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
    adminPaymentNumber: String = "",
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onCheckCloseValidation: () -> Unit,
    onConfirmCloseMonth: () -> Unit,
    onReopenMonth: (String) -> Unit,
    onDismissValidation: () -> Unit,
    onDismissFeedback: () -> Unit
) {
    var showReopenDialog by remember { mutableStateOf(false) }
    var previewMealRate by remember { mutableStateOf(false) }
    val shareContext = LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val isBangla = LocalStrings.current.navHome == "হোম"
    val isClosed = snapshot?.isClosed == true
    val canEditMonth = isCurrentMonth(monthKey)
    val glass = LocalGlassPalette.current

    Column(modifier = Modifier.fillMaxSize().padding(start = 16.dp, top = LocalTopBarOverlayHeight.current + 12.dp, end = 16.dp, bottom = 16.dp)) {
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

        val showRateHeader = isClosed || (isAdmin && previewMealRate)
        LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Meal Rate", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        if (showRateHeader) formatTaka(summary.mealRate) else "Month-End",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Meals", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${summary.totalWeightedMeals}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text("Market", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatTaka(summary.totalMarketExpense), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Paid", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatTaka(summary.totalPayments), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
            if (isAdmin && canEditMonth) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!isClosed) {
                        GlassPillButton(
                            text = if (previewMealRate) (if (isBangla) "লুকান" else "Hide") else (if (isBangla) "প্রিভিউ" else "Preview"),
                            primary = false,
                            onClick = { previewMealRate = !previewMealRate },
                            modifier = Modifier.weight(1f)
                        )
                        GlassPillButton(
                            text = if (isBangla) "মাস ক্লোজ" else "Close",
                            primary = true,
                            onClick = onCheckCloseValidation,
                            modifier = Modifier.weight(1f)
                        )
                        GlassPillButton(
                            text = if (isBangla) "রসিদ কার্ড" else "Card",
                            primary = false,
                            onClick = {
                                shareBillReceiptCard(
                                    context = shareContext,
                                    monthKey = monthKey,
                                    summary = summary,
                                    showRate = isClosed || previewMealRate,
                                    adminPaymentNumber = adminPaymentNumber
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        GlassPillButton(
                            text = "Reopen Month",
                            primary = false,
                            onClick = { showReopenDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        if (adminPaymentNumber.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { clipboard.setText(AnnotatedString(adminPaymentNumber)) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isBangla) "এডমিন bKash / Nagad (ট্যাপ করে কপি)" else "Admin bKash / Nagad (Tap to copy)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(adminPaymentNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy number", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        val showRateAndBills = isClosed || (isAdmin && previewMealRate)
        if (!showRateAndBills) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.EventNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                    Text(
                        "Month-End Billing",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (isAdmin)
                            "Expenses & payments are being tracked all month. Tap \"Calculate / Preview Rate\" above or \"Close Month\" at month-end to generate final bills."
                        else
                            "Your daily meals, market credits, and payments are being recorded. Final Meal Rate and itemized Bills will appear here once Admin calculates at month-end.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (summary.bills.isEmpty()) {
            EmptyStateGlass(Icons.Outlined.Receipt, "No bills generated", "Add members and activity to view itemized monthly bills.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val showRate = isClosed || (isAdmin && previewMealRate)
                items(summary.bills, key = { it.id }) { bill ->
                    val fixedCharges = bill.gasCharge + bill.rentCharge + bill.otherExpenseShare
                    val shownBalance = if (showRate) bill.remainingBalance else (fixedCharges - bill.marketPayerCredit - bill.paymentsTotal)
                    val isDue = shownBalance > 0.005
                    val statusColor = if (isDue) glass.warning else glass.positive
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(bill.memberName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Surface(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                                color = statusColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (!showRate) "Open Month" else if (isDue) "Due ${formatTaka(shownBalance)}" else if (shownBalance < -0.005) "Refund ${formatTaka(-shownBalance)}" else "Settled",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Meals (${bill.weightedMeals})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                Text(if (showRate) formatTaka(bill.mealCost) else "Month-End", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Gas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                Text(formatTaka(bill.gasCharge), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Rent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                Text(formatTaka(bill.rentCharge), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Other", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                Text(formatTaka(bill.otherExpenseShare), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (showRate) "Total Charges" else "Fixed Charges (Gas+Rent+Other)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatTaka(if (showRate) bill.totalCharges else fixedCharges), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Market Credit", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("-${formatTaka(bill.marketPayerCredit)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Cash / Transfer Paid", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("-${formatTaka(bill.paymentsTotal)}", style = MaterialTheme.typography.bodyMedium, color = glass.positive)
                        }
                    }
                }
            }
        }
    }

    if (validationResult != null) {
        GlassModalDialog(onDismissRequest = onDismissValidation) {
            Text(if (validationResult.canClose) "Close $monthKey?" else "Cannot Close", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            if (validationResult.blockers.isNotEmpty()) {
                validationResult.blockers.forEach { Text("• $it", color = glass.negative, style = MaterialTheme.typography.bodyMedium) }
            } else {
                Text("Final Meal Rate: ${formatTaka(summary.mealRate)}. Month will freeze.", style = MaterialTheme.typography.bodyMedium)
                validationResult.warnings.forEach { Text("Note: $it", color = glass.warning, style = MaterialTheme.typography.bodySmall) }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = "Cancel", primary = false, onClick = onDismissValidation, modifier = Modifier.weight(1f))
                if (validationResult.canClose) {
                    GlassPillButton(text = "Freeze & Close", primary = true, onClick = { onDismissValidation(); onConfirmCloseMonth() }, modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (showReopenDialog) {
        var reason by remember { mutableStateOf("") }
        GlassModalDialog(onDismissRequest = { showReopenDialog = false }) {
            Text("Reopen $monthKey", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text("Reason *") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = "Cancel", primary = false, onClick = { showReopenDialog = false }, modifier = Modifier.weight(1f))
                GlassPillButton(text = "Reopen", primary = true, enabled = reason.isNotBlank(), onClick = { onReopenMonth(reason); showReopenDialog = false }, modifier = Modifier.weight(1f))
            }
        }
    }
}


private fun shareBillReceiptCard(
    context: android.content.Context,
    monthKey: String,
    summary: MonthlyCalculationSummary,
    showRate: Boolean,
    adminPaymentNumber: String
) {
    runCatching {
        val width = 1080
        val rowH = 92
        val baseH = 380 + (if (adminPaymentNumber.isNotBlank()) 76 else 0)
        val height = (baseH + summary.bills.size * rowH).coerceAtLeast(620)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#0A1D24") }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#132C35") }
        canvas.drawRoundRect(RectF(36f, 36f, width - 36f, height - 36f), 36f, 36f, cardPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 46f
            isFakeBoldText = true
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#2DD4BF")
            textSize = 34f
            isFakeBoldText = true
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#B4C8D0")
            textSize = 28f
        }
        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 30f
            isFakeBoldText = true
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#244854")
            strokeWidth = 2f
        }

        var y = 112f
        canvas.drawText("MessMate AI • মাসিক বিল ($monthKey)", 72f, y, titlePaint)
        y += 52f
        val rateStr = if (showRate) formatTaka(summary.mealRate) else "Month-End"
        canvas.drawText("মিল রেট: $rateStr   |   মোট বাজার: ${formatTaka(summary.totalMarketExpense)}", 72f, y, accentPaint)
        y += 44f
        canvas.drawText("মোট মিল: ${summary.totalWeightedMeals}   |   অন্যান্য: ${formatTaka(summary.totalOtherExpenses)}", 72f, y, subPaint)
        y += 32f
        canvas.drawLine(72f, y, width - 72f, y, linePaint)
        y += 48f

        summary.bills.forEach { b ->
            canvas.drawText(b.memberName, 72f, y, rowPaint)
            val statusStr = if (b.remainingBalance > 0.5) "দেবেন ${formatTaka(b.remainingBalance)}"
            else if (b.remainingBalance < -0.5) "পাবেন ${formatTaka(-b.remainingBalance)}"
            else "পরিশোধিত"
            val balPaint = Paint(accentPaint).apply {
                color = if (b.remainingBalance > 0.5) android.graphics.Color.parseColor("#FBBF24")
                else android.graphics.Color.parseColor("#34D399")
                textSize = 30f
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(statusStr, width - 72f, y, balPaint)
            y += 36f
            canvas.drawText("মিল: ${b.weightedMeals}  •  বিল: ${formatTaka(b.netPayable)}  •  জমা: ${formatTaka(b.paymentsTotal)}", 72f, y, subPaint)
            y += 48f
        }

        if (adminPaymentNumber.isNotBlank()) {
            canvas.drawLine(72f, y - 16f, width - 72f, y - 16f, linePaint)
            canvas.drawText("bKash / Nagad: $adminPaymentNumber", 72f, y + 32f, accentPaint)
        }

        val outFile = File(context.cacheDir, "messmate_bill_${monthKey}.png")
        FileOutputStream(outFile).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 95, fos) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "MessMate AI — মাসিক বিল ($monthKey)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Bill Receipt"))
    }
}
