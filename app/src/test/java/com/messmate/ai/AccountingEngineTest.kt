package com.messmate.ai

import com.google.common.truth.Truth.assertThat
import com.messmate.ai.domain.engine.AccountingEngine
import com.messmate.ai.domain.model.*
import org.junit.Assert.assertThrows
import org.junit.Test
import java.math.BigDecimal

class AccountingEngineTest {

    private val engine = AccountingEngine()
    private val messId = "mess_1"
    private val monthKey = "2026-12"

    private fun member(uid: String, name: String, status: MembershipStatus = MembershipStatus.ACTIVE) = Member(
        uid = uid, messId = messId, fullName = name, email = "$uid@test.com", phoneNumber = "01700000000",
        role = MemberRole.MEMBER, status = status
    )

    @Test
    fun `meal weights count only PRESENT meals and ignore NOT_RECORDED and ABSENT`() {
        val records = listOf(
            AttendanceRecord("1", messId, "u1", "2026-12-01", MealPeriod.BREAKFAST, AttendanceStatus.PRESENT, "admin"),
            AttendanceRecord("2", messId, "u1", "2026-12-01", MealPeriod.LUNCH, AttendanceStatus.PRESENT, "admin"),
            AttendanceRecord("3", messId, "u1", "2026-12-01", MealPeriod.DINNER, AttendanceStatus.PRESENT, "admin"),
            AttendanceRecord("4", messId, "u1", "2026-12-02", MealPeriod.LUNCH, AttendanceStatus.ABSENT, "admin"),
            AttendanceRecord("5", messId, "u1", "2026-12-02", MealPeriod.DINNER, AttendanceStatus.NOT_RECORDED, "admin")
        )
        val total = engine.calculateWeightedMeals(records)
        assertThat(total).isEqualTo(2.0) // 0.5 + 1.0 + 0.5
    }

    @Test
    fun `zero-meal month yields zero meal rate and preserves market payer credits`() {
        val m1 = member("u1", "Rahim")
        val m2 = member("u2", "Karim")
        val purchases = listOf(
            MarketPurchase("p1", messId, monthKey, "2026-12-01", "Rice", 10.0, "kg", 70.0, 700.0, "u1", "", "admin")
        )

        val summary = engine.calculateMonthlySummary(
            messId = messId,
            monthKey = monthKey,
            members = listOf(m1, m2),
            attendanceRecords = emptyList(),
            marketPurchases = purchases,
            gasConfig = null,
            rentConfigs = emptyList(),
            otherExpenses = emptyList(),
            payments = emptyList()
        )

        assertThat(summary.mealRate).isEqualTo(0.0)
        val rahimBill = summary.bills.first { it.memberUid == "u1" }
        assertThat(rahimBill.mealCost).isEqualTo(0.0)
        assertThat(rahimBill.gasCharge).isEqualTo(500.0)
        assertThat(rahimBill.marketPayerCredit).isEqualTo(700.0)
        assertThat(rahimBill.netPayable).isEqualTo(-200.0) // 500 - 700 credit
    }

    @Test
    fun `deterministic rounding remainder allocation ensures meal costs sum exactly to market expense`() {
        val meals = mapOf("u1" to 1.0, "u2" to 1.0, "u3" to 1.0)
        val totalMarket = BigDecimal("100.00")

        val allocated = engine.allocateMealCosts(meals, totalMarket)
        val sum = allocated.values.fold(BigDecimal.ZERO, BigDecimal::add)

        assertThat(sum.compareTo(totalMarket)).isEqualTo(0)
        // 33.34 + 33.33 + 33.33 = 100.00
        assertThat(allocated["u1"]).isEqualTo(BigDecimal("33.34"))
        assertThat(allocated["u2"]).isEqualTo(BigDecimal("33.33"))
        assertThat(allocated["u3"]).isEqualTo(BigDecimal("33.33"))
    }

    @Test
    fun `expense sharing supports EQUAL, CUSTOM, and INDIVIDUAL and validates sum`() {
        val equal = OtherExpense("e1", messId, monthKey, "WiFi", 100.0, "2026-12-01", ExpenseSharingMethod.EQUAL, listOf("u1", "u2", "u3"), emptyMap(), "", "admin")
        val equalShares = engine.allocateExpenseShares(equal)
        assertThat(equalShares.values.fold(BigDecimal.ZERO, BigDecimal::add)).isEqualTo(BigDecimal("100.00"))

        val individual = OtherExpense("e2", messId, monthKey, "Fine", 250.0, "2026-12-02", ExpenseSharingMethod.INDIVIDUAL, listOf("u2"), emptyMap(), "", "admin")
        assertThat(engine.allocateExpenseShares(individual)).containsExactly("u2", BigDecimal("250.00"))

        val invalidCustom = OtherExpense("e3", messId, monthKey, "Repair", 300.0, "2026-12-03", ExpenseSharingMethod.CUSTOM, listOf("u1", "u2"), mapOf("u1" to 100.0, "u2" to 150.0), "", "admin")
        assertThrows(IllegalArgumentException::class.java) {
            engine.allocateExpenseShares(invalidCustom)
        }
    }

    @Test
    fun `monthly bill separates market payer credits from personal payments and applies rent and gas`() {
        val m1 = member("u1", "Rahim")
        val m2 = member("u2", "Karim")
        val attendance = listOf(
            AttendanceRecord("a1", messId, "u1", "2026-12-01", MealPeriod.LUNCH, AttendanceStatus.PRESENT, "admin"), // 1.0
            AttendanceRecord("a2", messId, "u2", "2026-12-01", MealPeriod.LUNCH, AttendanceStatus.PRESENT, "admin")  // 1.0
        )
        val purchases = listOf(
            MarketPurchase("p1", messId, monthKey, "2026-12-01", "Fish", 2.0, "kg", 200.0, 400.0, "u1", "", "admin")
        )
        val gas = MonthlyGasConfig("g1", messId, monthKey, 600.0, "admin")
        val rents = listOf(
            MemberRentConfig("r1", messId, monthKey, "u1", 3000.0, "", "admin"),
            MemberRentConfig("r2", messId, monthKey, "u2", 3500.0, "", "admin")
        )
        val payments = listOf(
            Payment("pay1", messId, monthKey, "u1", 2000.0, "2026-12-05", PaymentMethod.BKASH, "TX1", "", "admin")
        )

        val summary = engine.calculateMonthlySummary(
            messId = messId,
            monthKey = monthKey,
            members = listOf(m1, m2),
            attendanceRecords = attendance,
            marketPurchases = purchases,
            gasConfig = gas,
            rentConfigs = rents,
            otherExpenses = emptyList(),
            payments = payments
        )

        assertThat(summary.mealRate).isEqualTo(200.0)
        val rahim = summary.bills.first { it.memberUid == "u1" }
        // Meal 200 + Gas 600 + Rent 3000 = 3800 total charges
        assertThat(rahim.totalCharges).isEqualTo(3800.0)
        assertThat(rahim.marketPayerCredit).isEqualTo(400.0)
        assertThat(rahim.netPayable).isEqualTo(3400.0)
        assertThat(rahim.paymentsTotal).isEqualTo(2000.0)
        assertThat(rahim.remainingBalance).isEqualTo(1400.0)
    }

    @Test
    fun `monthly closing is blocked when pending cancellation requests exist`() {
        val pendingReq = MealCancellationRequest(
            id = "req1", messId = messId, memberUid = "u1", memberName = "Rahim",
            dateIso = "2026-12-03", mealPeriod = MealPeriod.LUNCH, reason = "Going home",
            status = CancellationRequestStatus.PENDING
        )
        val validation = engine.validateMonthlyClosing(
            monthKey = monthKey,
            existingSnapshot = null,
            cancellationRequests = listOf(pendingReq),
            attendanceRecords = emptyList(),
            marketPurchases = emptyList(),
            otherExpenses = emptyList(),
            payments = emptyList()
        )
        assertThat(validation.canClose).isFalse()
        assertThat(validation.blockers).isNotEmpty()
    }
}
