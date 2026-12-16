package com.messmate.ai.domain.model

enum class MemberRole {
    ADMIN,
    MEMBER
}

enum class MembershipStatus {
    ACTIVE,
    INACTIVE
}

enum class AttendanceStatus {
    PRESENT,
    ABSENT,
    NOT_RECORDED
}

enum class MealPeriod(val weight: Double, val displayName: String) {
    BREAKFAST(0.5, "Breakfast"),
    LUNCH(1.0, "Lunch"),
    DINNER(0.5, "Dinner");

    companion object {
        const val FULL_DAY_WEIGHT = 2.0
    }
}

enum class CancellationRequestStatus {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED
}

enum class ExpenseSharingMethod {
    EQUAL,
    CUSTOM,
    INDIVIDUAL
}

enum class PaymentMethod(val displayName: String) {
    CASH("Cash"),
    BKASH("bKash"),
    NAGAD("Nagad"),
    ROCKET("Rocket"),
    BANK_TRANSFER("Bank Transfer"),
    OTHER("Other")
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppLanguage(val label: String) {
    ENGLISH("English"),
    BANGLA("বাংলা")
}

enum class SyncState {
    SYNCED,
    PENDING,
    SYNCING,
    CONFLICT,
    ERROR
}

enum class ParsedCommandType {
    MARKET_PURCHASE,
    PAYMENT,
    EXPENSE,
    UNKNOWN
}

enum class NotificationType {
    CANCELLATION_REQUEST,
    REQUEST_DECISION,
    ADMIN_MESSAGE,
    PAYMENT_UPDATE,
    MONTH_CLOSE_REMINDER,
    ADMIN_HANDOVER_REMINDER,
    SYNC_STATUS
}
