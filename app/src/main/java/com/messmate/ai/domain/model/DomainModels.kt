package com.messmate.ai.domain.model

data class UserProfile(
    val uid: String,
    val fullName: String,
    val email: String,
    val phoneNumber: String,
    val photoUrl: String? = null,
    val activeMessId: String? = null,
    val linkedProviders: List<String> = emptyList(),
    val profileCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class Mess(
    val id: String,
    val name: String,
    val currentAdminUid: String,
    val inviteCode: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val version: Long = 1L
)

data class Member(
    val uid: String,
    val messId: String,
    val fullName: String,
    val email: String,
    val phoneNumber: String,
    val photoUrl: String? = null,
    val role: MemberRole = MemberRole.MEMBER,
    val status: MembershipStatus = MembershipStatus.ACTIVE,
    val joiningDate: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val version: Long = 1L,
    val syncState: SyncState = SyncState.SYNCED
)

data class AttendanceRecord(
    val id: String,
    val messId: String,
    val memberUid: String,
    val dateIso: String,
    val mealPeriod: MealPeriod,
    val status: AttendanceStatus,
    val updatedByUid: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val version: Long = 1L,
    val syncState: SyncState = SyncState.SYNCED
) {
    val monthKey: String get() = dateIso.take(7)
}

data class MealCancellationRequest(
    val id: String,
    val messId: String,
    val memberUid: String,
    val memberName: String,
    val dateIso: String,
    val mealPeriod: MealPeriod,
    val reason: String,
    val status: CancellationRequestStatus = CancellationRequestStatus.PENDING,
    val reviewedByUid: String? = null,
    val reviewedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val version: Long = 1L,
    val syncState: SyncState = SyncState.SYNCED
) {
    val monthKey: String get() = dateIso.take(7)
}

data class MarketPurchase(
    val id: String,
    val messId: String,
    val monthKey: String,
    val purchaseDateIso: String,
    val itemName: String,
    val quantity: Double,
    val unit: String,
    val unitPrice: Double,
    val totalPrice: Double,
    val paidByUid: String,
    val notes: String = "",
    val createdByUid: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val version: Long = 1L,
    val syncState: SyncState = SyncState.SYNCED
)

data class MonthlyGasConfig(
    val id: String,
    val messId: String,
    val monthKey: String,
    val gasChargePerMember: Double = DEFAULT_GAS_CHARGE,
    val updatedByUid: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val version: Long = 1L,
    val syncState: SyncState = SyncState.SYNCED
) {
    companion object {
        const val DEFAULT_GAS_CHARGE = 500.0
    }
}

data class MemberRentConfig(
    val id: String,
    val messId: String,
    val monthKey: String,
    val memberUid: String,
    val rentAmount: Double,
    val notes: String = "",
    val updatedByUid: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val version: Long = 1L,
    val syncState: SyncState = SyncState.SYNCED
)

data class OtherExpense(
    val id: String,
    val messId: String,
    val monthKey: String,
    val expenseName: String,
    val amount: Double,
    val dateIso: String,
    val sharingMethod: ExpenseSharingMethod,
    val assignedMemberUids: List<String>,
    val customShares: Map<String, Double> = emptyMap(),
    val notes: String = "",
    val createdByUid: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val version: Long = 1L,
    val syncState: SyncState = SyncState.SYNCED
)

data class Payment(
    val id: String,
    val messId: String,
    val monthKey: String,
    val memberUid: String,
    val amount: Double,
    val paymentDateIso: String,
    val paymentMethod: PaymentMethod,
    val reference: String = "",
    val notes: String = "",
    val recordedByUid: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val version: Long = 1L,
    val syncState: SyncState = SyncState.SYNCED
)

data class MonthlyBill(
    val id: String,
    val messId: String,
    val monthKey: String,
    val memberUid: String,
    val memberName: String,
    val weightedMeals: Double,
    val mealRate: Double,
    val mealCost: Double,
    val gasCharge: Double,
    val rentCharge: Double,
    val otherExpenseShare: Double,
    val totalCharges: Double,
    val marketPayerCredit: Double,
    val paymentsTotal: Double,
    val netPayable: Double,
    val remainingBalance: Double,
    val isClosedSnapshot: Boolean = false,
    val generatedAt: Long = System.currentTimeMillis()
)

data class MonthlySnapshot(
    val id: String,
    val messId: String,
    val monthKey: String,
    val isClosed: Boolean,
    val totalMarketExpense: Double,
    val totalWeightedMeals: Double,
    val appliedMealRate: Double,
    val gasChargePerMember: Double,
    val totalOtherExpenses: Double,
    val totalPayments: Double,
    val closedByUid: String? = null,
    val closedAt: Long? = null,
    val reopenedByUid: String? = null,
    val reopenedAt: Long? = null,
    val adjustmentReason: String? = null,
    val version: Long = 1L
)

data class Conversation(
    val id: String,
    val messId: String,
    val memberUid: String,
    val memberName: String,
    val lastMessageText: String = "",
    val lastMessageAt: Long = 0L,
    val unreadByAdminCount: Int = 0,
    val unreadByMemberCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val messId: String,
    val senderUid: String,
    val senderName: String,
    val senderRole: MemberRole,
    val text: String,
    val sentAt: Long = System.currentTimeMillis(),
    val readAt: Long? = null,
    val isRead: Boolean = false,
    val syncState: SyncState = SyncState.SYNCED
)

data class AppNotification(
    val id: String,
    val messId: String,
    val recipientUid: String,
    val title: String,
    val body: String,
    val type: NotificationType,
    val referenceId: String? = null,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class AuditLog(
    val id: String,
    val messId: String,
    val actorUid: String,
    val actorName: String,
    val actionType: String,
    val entityType: String,
    val entityId: String,
    val summary: String,
    val timestamp: Long = System.currentTimeMillis()
)

enum class NavbarThemeMode(val titleBn: String, val titleEn: String, val descBn: String) {
    SPOTLIGHT_PILL("লিকুইড ড্রপ বাবল", "Liquid Drop Morph", "এক ট্যাব থেকে অন্য ট্যাবে পানির ফোঁটার মতো বাবল গ্লাইড করবে"),
    BEAM_CONE("বিম স্পটলাইট", "Light Beam Cone", "ওপরের লাইট বার থেকে আইকনের ওপর নরম আলো পড়বে"),
    FLOATING_ORB("ভাসমান অর্ব ও নচ", "Floating Notch Orb", "গ্লাস নচের ওপর ভাসমান বল স্মুথভাবে মুভ করবে"),
    LIQUID_HILL("লাইট রিবন ডোম", "Light Ribbon Dome", "নিচের উজ্জ্বল আলোর রিবনটি সক্রিয় ট্যাবে ঢেউয়ের মতো উঠবে")
}

enum class RefreshThemeMode(val titleBn: String, val titleEn: String, val descBn: String) {
    SHIMMER_WAVE("গ্লাস শিমার ওয়েভ", "Glass Shimmer Wave", "কার্ডের ওপর দিয়ে কাঁচের আলোর ঝিলিক বয়ে যাবে"),
    HEADER_MORPH("হেডার স্ট্যাটাস মর্ফ", "Header Status Morph", "ওপরের সিঙ্ক পিলটিই আলোয় জ্বলে রিফ্রেশ দেখাবে"),
    LIQUID_DROP("লিকুইড ড্রপলেট", "Gooey Glass Drop", "ওপর থেকে স্বচ্ছ কাঁচের ফোঁটা লম্বা হয়ে নামবে"),
    AURORA_RIM("অরোরা রিম পালস", "Aurora Rim Pulse", "বর্ডার লাইনে টিল-সায়ান আলোর তরঙ্গ দৌড়াবে")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.BANGLA,
    val reducedMotion: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val currencySymbol: String = "৳",
    val activeMonthKey: String = "",
    val hasSeenAppTour: Boolean = false,
    val refreshTheme: RefreshThemeMode = RefreshThemeMode.SHIMMER_WAVE,
    val navbarTheme: NavbarThemeMode = NavbarThemeMode.SPOTLIGHT_PILL,
    val mealCutoffHour: Int = 10,
    val breakfastCutoffMinutes: Int = 7 * 60,
    val lunchCutoffMinutes: Int = 7 * 60,
    val dinnerCutoffMinutes: Int = 17 * 60,
    val hasSeenAiSwipeHint: Boolean = false,
    val adminPaymentNumber: String = ""
)

fun AppSettings.cutoffMinutesFor(period: MealPeriod): Int = when (period) {
    MealPeriod.BREAKFAST -> breakfastCutoffMinutes
    MealPeriod.LUNCH -> lunchCutoffMinutes
    MealPeriod.DINNER -> dinnerCutoffMinutes
}

fun formatCutoffTime(minutesFromMidnight: Int): String {
    val clamped = minutesFromMidnight.coerceIn(0, 23 * 60 + 59)
    val h24 = clamped / 60
    val m = clamped % 60
    val amPm = if (h24 < 12) "AM" else "PM"
    val h12 = when {
        h24 == 0 -> 12
        h24 > 12 -> h24 - 12
        else -> h24
    }
    return String.format("%d:%02d %s", h12, m, amPm)
}

fun isMealCutoffPassed(targetDateIso: String, period: MealPeriod, settings: AppSettings): Boolean {
    val today = java.time.LocalDate.now()
    val target = runCatching { java.time.LocalDate.parse(targetDateIso) }.getOrNull() ?: today
    if (target.isAfter(today)) return false
    if (target.isBefore(today)) return true
    val now = java.time.LocalTime.now()
    val nowMinutes = now.hour * 60 + now.minute
    return nowMinutes >= settings.cutoffMinutesFor(period)
}
