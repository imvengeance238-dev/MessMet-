package com.messmate.ai.domain.engine

import com.messmate.ai.domain.model.AttendanceRecord
import com.messmate.ai.domain.model.AttendanceStatus
import com.messmate.ai.domain.model.CancellationRequestStatus
import com.messmate.ai.domain.model.ExpenseSharingMethod
import com.messmate.ai.domain.model.MarketPurchase
import com.messmate.ai.domain.model.MealCancellationRequest
import com.messmate.ai.domain.model.Member
import com.messmate.ai.domain.model.MemberRentConfig
import com.messmate.ai.domain.model.MembershipStatus
import com.messmate.ai.domain.model.MonthlyBill
import com.messmate.ai.domain.model.MonthlyGasConfig
import com.messmate.ai.domain.model.MonthlySnapshot
import com.messmate.ai.domain.model.OtherExpense
import com.messmate.ai.domain.model.Payment
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject
import javax.inject.Singleton

data class MonthlyClosingValidationResult(
    val canClose: Boolean,
    val blockers: List&lt;String&gt; = emptyList(),
    val warnings: List&lt;String&gt; = emptyList()
)

data class MonthlyCalculationSummary(
    val monthKey: String,
    val totalMarketExpense: Double,
    val totalWeightedMeals: Double,
    val mealRate: Double,
    val gasChargePerMember: Double,
    val totalOtherExpenses: Double,
    val totalPayments: Double,
    val bills: List&lt;MonthlyBill&gt;
)

@Singleton
class AccountingEngine @Inject constructor() {

    fun roundMoney(value: BigDecimal): BigDecimal =
        value.setScale(2, RoundingMode.HALF_UP)

    fun roundMoneyDouble(value: Double): Double =
        roundMoney(BigDecimal.valueOf(value)).toDouble()

    fun calculateItemTotal(quantity: Double, unitPrice: Double): Double {
        require(quantity > 0.0) { "Quantity must be greater than zero." }
        require(unitPrice >= 0.0) { "Unit price cannot be negative." }
        return roundMoney(
            BigDecimal.valueOf(quantity).multiply(BigDecimal.valueOf(unitPrice))
        ).toDouble()
    }

    fun calculateWeightedMeals(records: List<AttendanceRecord>): Double {
        return records
            .asSequence()
            .filter { it.status == AttendanceStatus.PRESENT }
            .sumOf { it.mealPeriod.weight }
    }

    fun calculateWeightedMealsByMember(
        records: List<AttendanceRecord>
    ): Map<String, Double> {
        val map = mutableMapOf<String, Double>()
        for (record in records) {
            if (record.status == AttendanceStatus.PRESENT) {
                map[record.memberUid] = (map[record.memberUid] ?: 0.0) + record.mealPeriod.weight
            }
        }
        return map
    }

    /**
     * Preserves full precision during intermediate division and returns
     * 0.0 when total weighted meals is zero.
     */
    fun calculateMealRateHighPrecision(
        totalMarketExpense: BigDecimal,
        totalWeightedMeals: Double
    ): BigDecimal {
        if (totalWeightedMeals <= 0.0 || totalMarketExpense <= BigDecimal.ZERO) {
            return BigDecimal.ZERO.setScale(10, RoundingMode.HALF_UP)
        }
        return totalMarketExpense.divide(
            BigDecimal.valueOf(totalWeightedMeals),
            10,
            RoundingMode.HALF_UP
        )
    }

    /**
     * Allocates rounded meal costs deterministically so that the sum of all
     * members' rounded meal costs equals totalMarketExpense to the exact cent.
     */
    fun allocateMealCosts(
        memberWeightedMeals: Map<String, Double>,
        totalMarketExpense: BigDecimal
    ): Map<String, BigDecimal> {
        val totalMeals = memberWeightedMeals.values.sum()
        if (totalMeals <= 0.0 || totalMarketExpense <= BigDecimal.ZERO) {
            return memberWeightedMeals.keys.associateWith { BigDecimal.ZERO.setScale(2) }
        }

        val rawRate = calculateMealRateHighPrecision(totalMarketExpense, totalMeals)
        val exactCosts = mutableMapOf<String, BigDecimal>()
        val roundedCosts = mutableMapOf<String, BigDecimal>()

        for ((uid, meals) in memberWeightedMeals) {
            if (meals <= 0.0) {
                exactCosts[uid] = BigDecimal.ZERO
                roundedCosts[uid] = BigDecimal.ZERO.setScale(2)
            } else {
                val exact = BigDecimal.valueOf(meals).multiply(rawRate)
                exactCosts[uid] = exact
                roundedCosts[uid] = roundMoney(exact)
            }
        }

        val targetCents = roundMoney(totalMarketExpense).movePointRight(2).longValueExact()
        val allocatedCents = roundedCosts.values.sumOf { it.movePointRight(2).longValueExact() }
        var remainderCents = targetCents - allocatedCents

        if (remainderCents != 0L) {
            val participants = memberWeightedMeals
                .filter { it.value > 0.0 }
                .keys
                .sortedWith(
                    if (remainderCents > 0L) {
                        compareByDescending<String> { uid ->
                            (exactCosts[uid] ?: BigDecimal.ZERO)
                                .subtract(roundedCosts[uid] ?: BigDecimal.ZERO)
                        }.thenBy { it }
                    } else {
                        compareBy<String> { uid ->
                            (exactCosts[uid] ?: BigDecimal.ZERO)
                                .subtract(roundedCosts[uid] ?: BigDecimal.ZERO)
                        }.thenBy { it }
                    }
                )

            if (participants.isNotEmpty()) {
                val step = if (remainderCents > 0L) BigDecimal("0.01") else BigDecimal("-0.01")
                var idx = 0
                while (remainderCents != 0L) {
                    val uid = participants[idx % participants.size]
                    roundedCosts[uid] = (roundedCosts[uid] ?: BigDecimal.ZERO).add(step)
                    remainderCents += if (remainderCents > 0L) -1L else 1L
                    idx++
                }
            }
        }

        return roundedCosts
    }

    /**
     * Allocates an expense according to EQUAL, CUSTOM, or INDIVIDUAL sharing,
     * ensuring the sum of shares matches the original expense amount.
     */
    fun allocateExpenseShares(expense: OtherExpense): Map<String, BigDecimal> {
        val totalAmount = roundMoney(BigDecimal.valueOf(expense.amount))
        require(totalAmount >= BigDecimal.ZERO) { "Expense amount cannot be negative." }
        require(expense.assignedMemberUids.isNotEmpty()) { "At least one member must be assigned." }

        return when (expense.sharingMethod) {
            ExpenseSharingMethod.INDIVIDUAL -> {
                require(expense.assignedMemberUids.size == 1) {
                    "Individual assignment requires exactly one member."
                }
                mapOf(expense.assignedMemberUids.first() to totalAmount)
            }

            ExpenseSharingMethod.EQUAL -> {
                val sortedUids = expense.assignedMemberUids.distinct().sorted()
                val count = sortedUids.size
                val baseShare = totalAmount.divide(BigDecimal(count), 2, RoundingMode.DOWN)
                val allocated = sortedUids.associateWith { baseShare }.toMutableMap()
                val totalCents = totalAmount.movePointRight(2).longValueExact()
                val baseCents = baseShare.movePointRight(2).longValueExact() * count
                var remainder = (totalCents - baseCents).toInt()
                var idx = 0
                while (remainder > 0) {
                    val uid = sortedUids[idx % count]
                    allocated[uid] = allocated.getValue(uid).add(BigDecimal("0.01"))
                    remainder--
                    idx++
                }
                allocated
            }

            ExpenseSharingMethod.CUSTOM -> {
                val shares = expense.assignedMemberUids.distinct().associateWith { uid ->
                    roundMoney(BigDecimal.valueOf(expense.customShares[uid] ?: 0.0))
                }
                val sum = shares.values.fold(BigDecimal.ZERO, BigDecimal::add)
                require(sum.compareTo(totalAmount) == 0) {
                    "Custom shares ($sum) must equal expense total ($totalAmount)."
                }
                shares
            }
        }
    }

    fun calculateMonthlySummary(
        messId: String,
        monthKey: String,
        members: List<Member>,
        attendanceRecords: List<AttendanceRecord>,
        marketPurchases: List<MarketPurchase>,
        gasConfig: MonthlyGasConfig?,
        rentConfigs: List<MemberRentConfig>,
        otherExpenses: List<OtherExpense>,
        payments: List<Payment>,
        isClosedSnapshot: Boolean = false
    ): MonthlyCalculationSummary {
        val monthPurchases = marketPurchases.filter { it.monthKey == monthKey }
        val monthAttendance = attendanceRecords.filter { it.monthKey == monthKey }
        val monthExpenses = otherExpenses.filter { it.monthKey == monthKey }
        val monthPayments = payments.filter { it.monthKey == monthKey }
        val rentByMember = rentConfigs.filter { it.monthKey == monthKey }
            .associate { it.memberUid to roundMoney(BigDecimal.valueOf(it.rentAmount)) }

        val gasPerMember = roundMoney(
            BigDecimal.valueOf(gasConfig?.gasChargePerMember ?: MonthlyGasConfig.DEFAULT_GAS_CHARGE)
        )

        val totalMarketExpense = monthPurchases.fold(BigDecimal.ZERO) { acc, item ->
            acc.add(roundMoney(BigDecimal.valueOf(item.totalPrice)))
        }

        val weightedMealsByMember = calculateWeightedMealsByMember(monthAttendance)
        val totalWeightedMeals = weightedMealsByMember.values.sum()
        val rawMealRate = calculateMealRateHighPrecision(totalMarketExpense, totalWeightedMeals)
        val displayMealRate = roundMoney(rawMealRate).toDouble()

        // Include active members + any member who has activity in this month
        val expenseAssignedUids = monthExpenses
            .flatMap { it.assignedMemberUids }
            .toSet()

        val relevantMembers = members.filter { member ->
            member.status == MembershipStatus.ACTIVE ||
                (weightedMealsByMember[member.uid] ?: 0.0) > 0.0 ||
                monthPurchases.any { it.paidByUid == member.uid } ||
                monthPayments.any { it.memberUid == member.uid } ||
                (rentByMember[member.uid] ?: BigDecimal.ZERO) > BigDecimal.ZERO ||
                member.uid in expenseAssignedUids
        }

        val mealsMapForAllocation = relevantMembers.associate {
            it.uid to (weightedMealsByMember[it.uid] ?: 0.0)
        }
        val mealCostByMember = allocateMealCosts(mealsMapForAllocation, totalMarketExpense)

        val otherExpenseByMember = mutableMapOf<String, BigDecimal>()
        for (expense in monthExpenses) {
            val shares = runCatching { allocateExpenseShares(expense) }.getOrDefault(emptyMap())
            for ((uid, share) in shares) {
                otherExpenseByMember[uid] = (otherExpenseByMember[uid] ?: BigDecimal.ZERO).add(share)
            }
        }

        val marketCreditByMember = mutableMapOf<String, BigDecimal>()
        for (purchase in monthPurchases) {
            val amt = roundMoney(BigDecimal.valueOf(purchase.totalPrice))
            marketCreditByMember[purchase.paidByUid] =
                (marketCreditByMember[purchase.paidByUid] ?: BigDecimal.ZERO).add(amt)
        }

        val paymentsByMember = mutableMapOf<String, BigDecimal>()
        for (payment in monthPayments) {
            val amt = roundMoney(BigDecimal.valueOf(payment.amount))
            paymentsByMember[payment.memberUid] =
                (paymentsByMember[payment.memberUid] ?: BigDecimal.ZERO).add(amt)
        }

        val bills = relevantMembers.sortedBy { it.fullName.lowercase() }.map { member ->
            val meals = weightedMealsByMember[member.uid] ?: 0.0
            val mealCost = mealCostByMember[member.uid] ?: BigDecimal.ZERO.setScale(2)
            val gasCharge = if (member.status == MembershipStatus.ACTIVE || meals > 0.0) {
                gasPerMember
            } else {
                BigDecimal.ZERO.setScale(2)
            }
            val rentCharge = rentByMember[member.uid] ?: BigDecimal.ZERO.setScale(2)
            val otherShare = otherExpenseByMember[member.uid] ?: BigDecimal.ZERO.setScale(2)
            val totalCharges = mealCost.add(gasCharge).add(rentCharge).add(otherShare)
            val marketCredit = marketCreditByMember[member.uid] ?: BigDecimal.ZERO.setScale(2)
            val paidTotal = paymentsByMember[member.uid] ?: BigDecimal.ZERO.setScale(2)
            val netPayable = totalCharges.subtract(marketCredit)
            val remaining = netPayable.subtract(paidTotal)

            MonthlyBill(
                id = "${messId}_${monthKey}_${member.uid}",
                messId = messId,
                monthKey = monthKey,
                memberUid = member.uid,
                memberName = member.fullName,
                weightedMeals = meals,
                mealRate = displayMealRate,
                mealCost = mealCost.toDouble(),
                gasCharge = gasCharge.toDouble(),
                rentCharge = rentCharge.toDouble(),
                otherExpenseShare = otherShare.toDouble(),
                totalCharges = totalCharges.toDouble(),
                marketPayerCredit = marketCredit.toDouble(),
                paymentsTotal = paidTotal.toDouble(),
                netPayable = netPayable.toDouble(),
                remainingBalance = remaining.toDouble(),
                isClosedSnapshot = isClosedSnapshot
            )
        }

        val totalOtherExpenses = monthExpenses.fold(BigDecimal.ZERO) { acc, e ->
            acc.add(roundMoney(BigDecimal.valueOf(e.amount)))
        }.toDouble()

        val totalPayments = monthPayments.fold(BigDecimal.ZERO) { acc, p ->
            acc.add(roundMoney(BigDecimal.valueOf(p.amount)))
        }.toDouble()

        return MonthlyCalculationSummary(
            monthKey = monthKey,
            totalMarketExpense = roundMoney(totalMarketExpense).toDouble(),
            totalWeightedMeals = totalWeightedMeals,
            mealRate = displayMealRate,
            gasChargePerMember = gasPerMember.toDouble(),
            totalOtherExpenses = totalOtherExpenses,
            totalPayments = totalPayments,
            bills = bills
        )
    }

    fun validateMonthlyClosing(
        monthKey: String,
        existingSnapshot: MonthlySnapshot?,
        cancellationRequests: List<MealCancellationRequest>,
        attendanceRecords: List<AttendanceRecord>,
        marketPurchases: List<MarketPurchase>,
        otherExpenses: List<OtherExpense>,
        payments: List<Payment>
    ): MonthlyClosingValidationResult {
        val blockers = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        if (existingSnapshot?.isClosed == true) {
            blockers.add("Month $monthKey is already closed. Reopen it explicitly to make adjustments.")
        }

        val pendingRequests = cancellationRequests.count {
            it.monthKey == monthKey && it.status == CancellationRequestStatus.PENDING
        }
        if (pendingRequests > 0) {
            blockers.add("$pendingRequests pending meal cancellation request(s) must be approved or rejected before closing.")
        }

        val monthPurchases = marketPurchases.filter { it.monthKey == monthKey }
        if (monthPurchases.any { it.quantity <= 0.0 || it.unitPrice < 0.0 || it.itemName.isBlank() || it.paidByUid.isBlank() }) {
            blockers.add("One or more market purchase records are incomplete or have invalid amounts.")
        }

        val monthExpenses = otherExpenses.filter { it.monthKey == monthKey }
        for (expense in monthExpenses) {
            val validShares = runCatching { allocateExpenseShares(expense) }.isSuccess
            if (!validShares || expense.amount < 0.0 || expense.expenseName.isBlank()) {
                blockers.add("Expense '${expense.expenseName}' has invalid sharing allocation or amount.")
            }
        }

        val monthPayments = payments.filter { it.monthKey == monthKey }
        if (monthPayments.any { it.amount <= 0.0 || it.memberUid.isBlank() }) {
            blockers.add("One or more payment records have invalid amounts or missing members.")
        }

        val monthAttendance = attendanceRecords.filter { it.monthKey == monthKey }
        if (monthAttendance.none { it.status == AttendanceStatus.PRESENT }) {
            warnings.add("No PRESENT meals recorded for $monthKey. Meal rate will be ৳0.00.")
        }

        return MonthlyClosingValidationResult(
            canClose = blockers.isEmpty(),
            blockers = blockers,
            warnings = warnings
        )
    }
}
