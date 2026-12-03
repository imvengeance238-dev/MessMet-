package com.messmate.ai.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.messmate.ai.domain.model.*
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CsvExporter @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun exportBillsCsv(
        monthKey: String,
        bills: List<MonthlyBill>
    ): Uri = withContext(Dispatchers.IO) {
        val header = "Member,Weighted Meals,Meal Rate,Meal Cost,Gas Charge,Rent,Other Expenses,Total Charges,Market Credit,Payments,Net Payable,Remaining Balance,Snapshot"
        val rows = bills.map { b ->
            listOf(
                escapeCsv(b.memberName),
                b.weightedMeals,
                b.mealRate,
                b.mealCost,
                b.gasCharge,
                b.rentCharge,
                b.otherExpenseShare,
                b.totalCharges,
                b.marketPayerCredit,
                b.paymentsTotal,
                b.netPayable,
                b.remainingBalance,
                b.isClosedSnapshot
            ).joinToString(",")
        }
        writeCsvFile("messmate_bills_$monthKey.csv", listOf(header) + rows)
    }

    suspend fun exportMarketCsv(
        monthKey: String,
        purchases: List<MarketPurchase>,
        memberNames: Map<String, String>
    ): Uri = withContext(Dispatchers.IO) {
        val header = "Date,Item,Quantity,Unit,Unit Price,Total Price,Paid By,Notes"
        val rows = purchases.map { p ->
            listOf(
                p.purchaseDateIso,
                escapeCsv(p.itemName),
                p.quantity,
                escapeCsv(p.unit),
                p.unitPrice,
                p.totalPrice,
                escapeCsv(memberNames[p.paidByUid] ?: p.paidByUid),
                escapeCsv(p.notes)
            ).joinToString(",")
        }
        writeCsvFile("messmate_market_$monthKey.csv", listOf(header) + rows)
    }

    suspend fun exportPaymentsCsv(
        monthKey: String,
        payments: List<Payment>,
        memberNames: Map<String, String>
    ): Uri = withContext(Dispatchers.IO) {
        val header = "Date,Member,Amount,Method,Reference,Notes"
        val rows = payments.map { p ->
            listOf(
                p.paymentDateIso,
                escapeCsv(memberNames[p.memberUid] ?: p.memberUid),
                p.amount,
                p.paymentMethod.displayName,
                escapeCsv(p.reference),
                escapeCsv(p.notes)
            ).joinToString(",")
        }
        writeCsvFile("messmate_payments_$monthKey.csv", listOf(header) + rows)
    }

    suspend fun exportAttendanceCsv(
        monthKey: String,
        records: List<AttendanceRecord>,
        memberNames: Map<String, String>
    ): Uri = withContext(Dispatchers.IO) {
        val header = "Date,Member,Meal Period,Status,Weight"
        val rows = records.map { r ->
            val w = if (r.status == AttendanceStatus.PRESENT) r.mealPeriod.weight else 0.0
            listOf(
                r.dateIso,
                escapeCsv(memberNames[r.memberUid] ?: r.memberUid),
                r.mealPeriod.displayName,
                r.status.name,
                w
            ).joinToString(",")
        }
        writeCsvFile("messmate_attendance_$monthKey.csv", listOf(header) + rows)
    }

    fun shareCsvUri(activityContext: Context, uri: Uri, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activityContext.startActivity(Intent.createChooser(intent, title))
    }

    private fun writeCsvFile(filename: String, lines: List<String>): Uri {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, filename)
        file.writeText(lines.joinToString("\n"), Charsets.UTF_8)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
