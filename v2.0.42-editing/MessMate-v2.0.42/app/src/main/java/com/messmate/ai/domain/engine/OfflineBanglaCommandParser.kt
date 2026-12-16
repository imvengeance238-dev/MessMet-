package com.messmate.ai.domain.engine

import com.messmate.ai.domain.model.Member
import com.messmate.ai.domain.model.ParsedCommandType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

data class ParsedCommandResult(
    val rawCommand: String,
    val commandType: ParsedCommandType,
    val itemName: String? = null,
    val quantity: Double? = null,
    val unit: String? = null,
    val totalPrice: Double? = null,
    val unitPrice: Double? = null,
    val matchedMemberUid: String? = null,
    val matchedMemberName: String? = null,
    val dateIso: String,
    val expenseType: String? = null,
    val isValid: Boolean,
    val validationErrors: List<String> = emptyList(),
    val confidenceNotes: String = ""
)

/**
 * Fully offline, deterministic Bangla + English command parser for Admin actions.
 * Never modifies the database directly; always outputs a structured result for Admin confirmation.
 */
@Singleton
class OfflineBanglaCommandParser @Inject constructor() {

    private val banglaDigits = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
    )

    private val unitAliases = mapOf(
        "কেজি" to "kg",
        "কিলো" to "kg",
        "kg" to "kg",
        "গ্রাম" to "g",
        "gm" to "g",
        "g" to "g",
        "লিটার" to "L",
        "লি" to "L",
        "liter" to "L",
        "l" to "L",
        "পিস" to "pcs",
        "টা" to "pcs",
        "টি" to "pcs",
        "হালি" to "hali",
        "ডজন" to "dozen",
        "প্যাকেট" to "packet",
        "বোতল" to "bottle"
    )

    private val paymentKeywords = listOf("পেমেন্ট", "টাকা দিয়েছে", "দিয়েছে", "জমা", "payment", "paid")
    private val marketKeywords = listOf("বাজার", "কিনেছি", "কেনা", "মার্কেট", "market", "bazar")
    private val expenseKeywords = listOf("খরচ", "বিল", "গ্যাস", "ভাড়া", "ইন্টারনেট", "বিদ্যুৎ", "expense", "bill", "gas", "rent")

    fun normalizeBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(banglaDigits[ch] ?: ch)
        }
        return sb.toString()
    }

    fun parse(
        rawCommand: String,
        members: List<Member>,
        today: LocalDate = LocalDate.now()
    ): ParsedCommandResult {
        val trimmed = rawCommand.trim()
        if (trimmed.isEmpty()) {
            return ParsedCommandResult(
                rawCommand = rawCommand,
                commandType = ParsedCommandType.UNKNOWN,
                dateIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE),
                isValid = false,
                validationErrors = listOf("Command cannot be empty.")
            )
        }

        val normalized = normalizeBanglaDigits(trimmed)
        val lower = normalized.lowercase()

        // 1. Extract date ("আজ", "গতকাল", "আগামীকাল", or explicit yyyy-MM-dd)
        val dateIso = extractDate(lower, today)

        // 2. Determine command type
        val commandType = detectCommandType(lower)

        // 3. Match member if any member name appears (supports Bangla/English partial or possessive like "রহিমের")
        val matchedMember = findBestMemberMatch(normalized, members)

        // 4. Extract quantity + unit if present
        val (quantity, unit) = extractQuantityAndUnit(normalized)

        // 5. Extract price / amount (number followed by টাকা/tk/bdt or last standalone number)
        val price = extractPrice(normalized, quantity)

        return when (commandType) {
            ParsedCommandType.PAYMENT -> buildPaymentResult(
                rawCommand = rawCommand,
                amount = price,
                matchedMember = matchedMember,
                dateIso = dateIso
            )

            ParsedCommandType.EXPENSE -> buildExpenseResult(
                rawCommand = rawCommand,
                normalized = normalized,
                amount = price,
                matchedMember = matchedMember,
                dateIso = dateIso
            )

            ParsedCommandType.MARKET_PURCHASE -> buildMarketResult(
                rawCommand = rawCommand,
                normalized = normalized,
                quantity = quantity,
                unit = unit,
                totalPrice = price,
                matchedMember = matchedMember,
                dateIso = dateIso
            )

            ParsedCommandType.UNKNOWN -> ParsedCommandResult(
                rawCommand = rawCommand,
                commandType = ParsedCommandType.UNKNOWN,
                matchedMemberUid = matchedMember?.uid,
                matchedMemberName = matchedMember?.fullName,
                dateIso = dateIso,
                isValid = false,
                validationErrors = listOf("Could not recognize command intent. Try mentioning বাজার, পেমেন্ট, or খরচ.")
            )
        }
    }

    private fun extractDate(lower: String, today: LocalDate): String {
        val isoRegex = Regex("""\b(\d{4}-\d{2}-\d{2})\b""")
        isoRegex.find(lower)?.let { return it.groupValues[1] }

        val resolved = when {
            lower.contains("গতকাল") || lower.contains("yesterday") -> today.minusDays(1)
            lower.contains("পরশু") -> today.minusDays(2)
            else -> today
        }
        return resolved.format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    private fun detectCommandType(lower: String): ParsedCommandType {
        if (paymentKeywords.any { lower.contains(it) }) return ParsedCommandType.PAYMENT
        if (expenseKeywords.any { lower.contains(it) } && !lower.contains("বাজার")) {
            return ParsedCommandType.EXPENSE
        }
        if (marketKeywords.any { lower.contains(it) }) return ParsedCommandType.MARKET_PURCHASE

        // If there's a quantity + unit + price (e.g. "আজ ২ কেজি আলু ৮০ টাকা"), treat as market purchase
        val hasQtyUnit = unitAliases.keys.any { lower.contains(it) }
        if (hasQtyUnit) return ParsedCommandType.MARKET_PURCHASE

        return ParsedCommandType.UNKNOWN
    }

    private fun findBestMemberMatch(normalized: String, members: List<Member>): Member? {
        val tokens = normalized.split(Regex("""[\s,।]+""")).filter { it.isNotBlank() }
        for (member in members) {
            val full = member.fullName.trim()
            val first = full.split(" ").firstOrNull().orEmpty()
            if (full.isNotEmpty() && normalized.contains(full, ignoreCase = true)) {
                return member
            }
            if (first.length >= 2) {
                // Handle Bengali possessive suffixes like "রহিমের" -> "রহিম"
                val matched = tokens.any { token ->
                    val stripped = token.removeSuffix("ের").removeSuffix("র").removeSuffix("'s")
                    stripped.equals(first, ignoreCase = true) || token.equals(first, ignoreCase = true)
                }
                if (matched) return member
            }
        }
        return null
    }

    private fun extractQuantityAndUnit(normalized: String): Pair<Double?, String?> {
        val unitPattern = unitAliases.keys.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
        val regex = Regex("""(\d+(?:\.\d+)?)\s*($unitPattern)""", RegexOption.IGNORE_CASE)
        val match = regex.find(normalized)
        if (match != null) {
            val qty = match.groupValues[1].toDoubleOrNull()
            val rawUnit = match.groupValues[2].lowercase()
            val canonicalUnit = unitAliases[rawUnit] ?: rawUnit
            return qty to canonicalUnit
        }
        return null to null
    }

    private fun extractPrice(normalized: String, detectedQuantity: Double?): Double? {
        // Prefer explicit currency markers: "৮০ টাকা", "500 টাকার", "120 tk", "120 bdt"
        val currencyRegex = Regex("""(\d+(?:\.\d+)?)\s*(?:টাকার|টাকা|tk|taka|bdt|৳)""", RegexOption.IGNORE_CASE)
        currencyRegex.find(normalized)?.let {
            return it.groupValues[1].toDoubleOrNull()
        }

        // Fallback: last number in string that isn't the quantity
        val allNumbers = Regex("""\d+(?:\.\d+)?""").findAll(normalized)
            .mapNotNull { it.value.toDoubleOrNull() }
            .toList()
        return if (allNumbers.size >= 2) {
            allNumbers.last()
        } else if (allNumbers.size == 1 && allNumbers.first() != detectedQuantity) {
            allNumbers.first()
        } else {
            null
        }
    }

    private fun extractMarketItemName(normalized: String): String {
        val unitPattern = unitAliases.keys.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
        var cleaned = normalized
            .replace(Regex("""\b\d{4}-\d{2}-\d{2}\b"""), " ")
            .replace(Regex("""(\d+(?:\.\d+)?)\s*($unitPattern)""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""(\d+(?:\.\d+)?)\s*(?:টাকার|টাকা|tk|taka|bdt|৳)""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""(আজ|গতকাল|পরশু|যোগ করো|যোগ কর|যোগ|করেছে|কিনেছি|কেনা|হয়েছে|মোট)"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        if (cleaned.isBlank() || cleaned == "বাজার") {
            cleaned = "দৈনন্দিন বাজার (Daily Market)"
        }
        return cleaned
    }

    private fun buildMarketResult(
        rawCommand: String,
        normalized: String,
        quantity: Double?,
        unit: String?,
        totalPrice: Double?,
        matchedMember: Member?,
        dateIso: String
    ): ParsedCommandResult {
        val errors = mutableListOf<String>()
        val finalQty = quantity ?: 1.0
        val finalUnit = unit ?: "lot"
        val itemName = extractMarketItemName(normalized)

        if (totalPrice == null || totalPrice <= 0.0) {
            errors.add("Could not detect a valid price in Taka.")
        }
        val unitPrice = if (totalPrice != null && finalQty > 0.0) {
            Math.round((totalPrice / finalQty) * 100.0) / 100.0
        } else {
            null
        }

        return ParsedCommandResult(
            rawCommand = rawCommand,
            commandType = ParsedCommandType.MARKET_PURCHASE,
            itemName = itemName,
            quantity = finalQty,
            unit = finalUnit,
            totalPrice = totalPrice,
            unitPrice = unitPrice,
            matchedMemberUid = matchedMember?.uid,
            matchedMemberName = matchedMember?.fullName,
            dateIso = dateIso,
            expenseType = "Market Purchase",
            isValid = errors.isEmpty(),
            validationErrors = errors,
            confidenceNotes = if (matchedMember == null) {
                "Payer not specified; defaults to current Admin on confirmation."
            } else {
                "Payer matched to ${matchedMember.fullName}."
            }
        )
    }

    private fun buildPaymentResult(
        rawCommand: String,
        amount: Double?,
        matchedMember: Member?,
        dateIso: String
    ): ParsedCommandResult {
        val errors = mutableListOf<String>()
        if (matchedMember == null) {
            errors.add("Could not identify which member made this payment.")
        }
        if (amount == null || amount <= 0.0) {
            errors.add("Could not detect a valid payment amount.")
        }
        return ParsedCommandResult(
            rawCommand = rawCommand,
            commandType = ParsedCommandType.PAYMENT,
            totalPrice = amount,
            matchedMemberUid = matchedMember?.uid,
            matchedMemberName = matchedMember?.fullName,
            dateIso = dateIso,
            expenseType = "Member Payment",
            isValid = errors.isEmpty(),
            validationErrors = errors
        )
    }

    private fun buildExpenseResult(
        rawCommand: String,
        normalized: String,
        amount: Double?,
        matchedMember: Member?,
        dateIso: String
    ): ParsedCommandResult {
        val errors = mutableListOf<String>()
        if (amount == null || amount <= 0.0) {
            errors.add("Could not detect a valid expense amount.")
        }
        val expenseName = when {
            normalized.contains("গ্যাস") || normalized.contains("gas") -> "Gas Bill"
            normalized.contains("বিদ্যুৎ") || normalized.contains("electricity") -> "Electricity Bill"
            normalized.contains("ইন্টারনেট") || normalized.contains("internet") -> "Internet / Wi-Fi"
            normalized.contains("ভাড়া") || normalized.contains("rent") -> "Mess Rent"
            else -> extractMarketItemName(normalized)
        }
        return ParsedCommandResult(
            rawCommand = rawCommand,
            commandType = ParsedCommandType.EXPENSE,
            itemName = expenseName,
            totalPrice = amount,
            matchedMemberUid = matchedMember?.uid,
            matchedMemberName = matchedMember?.fullName,
            dateIso = dateIso,
            expenseType = expenseName,
            isValid = errors.isEmpty(),
            validationErrors = errors
        )
    }
}
