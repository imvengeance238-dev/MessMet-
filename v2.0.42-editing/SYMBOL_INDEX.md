# v2.0.42 Symbol / Function Index

নির্দিষ্ট composable, ViewModel, class বা helper দ্রুত খুঁজতে এই line number ব্যবহার করুন। লাইনগুলো exact v2.0.42 source-এর।

## `app/src/main/java/com/messmate/ai/MainActivity.kt`

| Line | Declaration |
|---:|---|
| 29 | `class MainActivity : ComponentActivity() {` |
| 40 | `private fun maybePromptBatteryOptimization() {` |
| 58 | `private fun enableHighRefreshRate() {` |
| 74 | `override fun onCreate(savedInstanceState: Bundle?) {` |

## `app/src/main/java/com/messmate/ai/MessMateApplication.kt`

| Line | Declaration |
|---:|---|
| 10 | `class MessMateApplication : Application(), Configuration.Provider {` |

## `app/src/main/java/com/messmate/ai/data/auth/AuthRepository.kt`

| Line | Declaration |
|---:|---|
| 45 | `sealed interface AuthSessionState {` |
| 46 | `data object Initializing : AuthSessionState` |
| 47 | `data class Authenticated(val uid: String) : AuthSessionState` |
| 48 | `data class Unauthenticated(val isExplicitSignOut: Boolean = false) : AuthSessionState` |
| 51 | `sealed interface AuthResultState {` |
| 52 | `data class Success(val profile: UserProfile) : AuthResultState` |
| 53 | `data class Error(val message: String) : AuthResultState` |
| 54 | `data object Cancelled : AuthResultState` |
| 58 | `class AuthRepository @Inject constructor(` |
| 64 | `fun observeAuthSessionState(): Flow<AuthSessionState> = supabase.auth.sessionStatus.map { status ->` |
| 88 | `fun observeAuthUid(): Flow<String?> = observeAuthSessionState().map { state ->` |
| 92 | `fun observeUserProfile(uid: String): Flow<UserProfile?> =` |
| 95 | `suspend fun registerWithEmail(email: String, password: String): AuthResultState =` |
| 114 | `suspend fun loginWithEmail(email: String, password: String): AuthResultState =` |
| 132 | `suspend fun signInWithGoogle(activityContext: Context): AuthResultState =` |
| 170 | `suspend fun setOrLinkPassword(newPassword: String): Result<UserProfile> =` |
| 180 | `suspend fun linkGoogleAccount(activityContext: Context): Result<UserProfile> =` |
| 195 | `suspend fun sendPasswordReset(email: String): Result<Unit> =` |
| 205 | `suspend fun completeUserProfile(` |
| 248 | `suspend fun updateActiveMess(uid: String, messId: String?) = withContext(Dispatchers.IO) {` |
| 262 | `suspend fun signOut() = withContext(Dispatchers.IO) {` |
| 269 | `private suspend fun uploadAvatarIfLocalFile(uid: String, photoUrl: String?): String? {` |
| 282 | `private suspend fun syncOrCreateProfile(uid: String, fallbackEmail: String): UserProfile {` |
| 316 | `suspend fun refreshLinkedProviders(uid: String) = withContext(Dispatchers.IO) {` |
| 329 | `private fun currentLinkedProviders(): List<String> {` |
| 337 | `private suspend fun fetchGoogleIdToken(activityContext: Context, webClientId: String): String {` |
| 363 | `private fun Throwable.isUserCancellation(): Boolean {` |
| 371 | `private fun resolveWebClientId(): String = context.getString(R.string.google_web_client_id)` |

## `app/src/main/java/com/messmate/ai/data/local/Converters.kt`

| Line | Declaration |
|---:|---|
| 7 | `class Converters {` |
| 10 | `fun fromStringList(list: List<String>?): String {` |
| 17 | `fun toStringList(raw: String?): List<String> {` |
| 24 | `fun fromDoubleMap(map: Map<String, Double>?): String {` |
| 31 | `fun toDoubleMap(raw: String?): Map<String, Double> {` |

## `app/src/main/java/com/messmate/ai/data/local/MessMateDatabase.kt`

| Line | Declaration |
|---:|---|
| 35 | `abstract class MessMateDatabase : RoomDatabase() {` |
| 36 | `abstract fun userDao(): UserDao` |
| 37 | `abstract fun messDao(): MessDao` |
| 38 | `abstract fun memberDao(): MemberDao` |
| 39 | `abstract fun attendanceDao(): AttendanceDao` |
| 40 | `abstract fun mealRequestDao(): MealRequestDao` |
| 41 | `abstract fun marketDao(): MarketDao` |
| 42 | `abstract fun expenseDao(): ExpenseDao` |
| 43 | `abstract fun paymentDao(): PaymentDao` |
| 44 | `abstract fun billingDao(): BillingDao` |
| 45 | `abstract fun messagingDao(): MessagingDao` |
| 46 | `abstract fun notificationAndAuditDao(): NotificationAndAuditDao` |
| 47 | `abstract fun pendingSyncDao(): PendingSyncDao` |
| 48 | `abstract fun aiChatDao(): AiChatDao` |

## `app/src/main/java/com/messmate/ai/data/local/SettingsDataStore.kt`

| Line | Declaration |
|---:|---|
| 25 | `class SettingsDataStore @Inject constructor(` |
| 73 | `suspend fun setThemeMode(mode: ThemeMode) {` |
| 77 | `suspend fun setLanguage(language: AppLanguage) {` |
| 81 | `suspend fun setReducedMotion(enabled: Boolean) {` |
| 85 | `suspend fun setNotificationsEnabled(enabled: Boolean) {` |
| 89 | `suspend fun setActiveMonthKey(monthKey: String) {` |
| 93 | `suspend fun setHasSeenAppTour(seen: Boolean) {` |
| 97 | `suspend fun setRefreshTheme(mode: RefreshThemeMode) {` |
| 101 | `suspend fun setNavbarTheme(mode: NavbarThemeMode) {` |
| 109 | `suspend fun setMealCutoffHour(hour: Int) {` |
| 113 | `suspend fun setMealCutoffs(breakfastMin: Int, lunchMin: Int, dinnerMin: Int) {` |
| 121 | `suspend fun setHasSeenAiSwipeHint(seen: Boolean) {` |
| 125 | `suspend fun setAdminPaymentNumber(number: String) {` |
| 129 | `suspend fun setLastSignedInUid(uid: String?) {` |

## `app/src/main/java/com/messmate/ai/data/local/dao/Daos.kt`

| Line | Declaration |
|---:|---|
| 9 | `interface UserDao {` |
| 11 | `fun observeUser(uid: String): Flow<UserProfileEntity?>` |
| 14 | `suspend fun getUser(uid: String): UserProfileEntity?` |
| 17 | `suspend fun upsertUser(user: UserProfileEntity)` |
| 21 | `interface MessDao {` |
| 23 | `fun observeAllMesses(): Flow<List<MessEntity>>` |
| 26 | `fun observeMess(messId: String): Flow<MessEntity?>` |
| 29 | `suspend fun getMess(messId: String): MessEntity?` |
| 32 | `suspend fun upsertMess(mess: MessEntity)` |
| 35 | `suspend fun deleteMessById(messId: String)` |
| 39 | `interface MemberDao {` |
| 53 | `fun pagingMembers(` |
| 62 | `fun observeAllMembers(messId: String): Flow<List<MemberEntity>>` |
| 65 | `fun observeActiveMembers(messId: String): Flow<List<MemberEntity>>` |
| 68 | `fun observeMember(messId: String, uid: String): Flow<MemberEntity?>` |
| 71 | `suspend fun getMember(messId: String, uid: String): MemberEntity?` |
| 74 | `suspend fun upsertMember(member: MemberEntity)` |
| 77 | `suspend fun upsertMembers(members: List<MemberEntity>)` |
| 80 | `suspend fun deleteMember(messId: String, uid: String)` |
| 83 | `suspend fun deleteMembersByMess(messId: String)` |
| 87 | `interface AttendanceDao {` |
| 89 | `fun observeMonthAttendance(messId: String, monthKey: String): Flow<List<AttendanceEntity>>` |
| 92 | `fun observeDateAttendance(messId: String, dateIso: String): Flow<List<AttendanceEntity>>` |
| 95 | `suspend fun getDateAttendanceOnce(messId: String, dateIso: String): List<AttendanceEntity>` |
| 98 | `fun observeMemberMonthAttendance(messId: String, memberUid: String, monthKey: String): Flow<List<AttendanceEntity>>` |
| 101 | `suspend fun upsertAttendance(record: AttendanceEntity)` |
| 104 | `suspend fun upsertAttendanceList(records: List<AttendanceEntity>)` |
| 108 | `interface MealRequestDao {` |
| 110 | `fun observePendingRequestCount(messId: String): Flow<Int>` |
| 113 | `fun observeAllRequests(messId: String): Flow<List<MealRequestEntity>>` |
| 116 | `fun observeMemberRequests(messId: String, memberUid: String): Flow<List<MealRequestEntity>>` |
| 119 | `fun observePendingCount(messId: String): Flow<Int>` |
| 122 | `suspend fun upsertRequest(request: MealRequestEntity)` |
| 125 | `suspend fun upsertRequests(requests: List<MealRequestEntity>)` |
| 129 | `interface MarketDao {` |
| 131 | `fun observeMonthPurchases(messId: String, monthKey: String): Flow<List<MarketPurchaseEntity>>` |
| 134 | `suspend fun upsertPurchase(purchase: MarketPurchaseEntity)` |
| 137 | `suspend fun upsertPurchases(purchases: List<MarketPurchaseEntity>)` |
| 140 | `suspend fun deletePurchaseById(id: String)` |
| 144 | `interface ExpenseDao {` |
| 146 | `fun observeGasConfig(messId: String, monthKey: String): Flow<MonthlyGasConfigEntity?>` |
| 149 | `suspend fun upsertGasConfig(config: MonthlyGasConfigEntity)` |
| 152 | `fun observeMonthRents(messId: String, monthKey: String): Flow<List<MemberRentConfigEntity>>` |
| 155 | `suspend fun upsertRentConfig(config: MemberRentConfigEntity)` |
| 158 | `suspend fun upsertRentConfigs(configs: List<MemberRentConfigEntity>)` |
| 161 | `fun observeMonthOtherExpenses(messId: String, monthKey: String): Flow<List<OtherExpenseEntity>>` |
| 164 | `suspend fun upsertOtherExpense(expense: OtherExpenseEntity)` |
| 167 | `suspend fun upsertOtherExpenses(expenses: List<OtherExpenseEntity>)` |
| 170 | `suspend fun deleteOtherExpenseById(id: String)` |
| 174 | `interface PaymentDao {` |
| 176 | `fun observeMonthPayments(messId: String, monthKey: String): Flow<List<PaymentEntity>>` |
| 179 | `fun observeMemberPayments(messId: String, memberUid: String): Flow<List<PaymentEntity>>` |
| 182 | `suspend fun upsertPayment(payment: PaymentEntity)` |
| 185 | `suspend fun upsertPayments(payments: List<PaymentEntity>)` |
| 189 | `interface BillingDao {` |
| 191 | `fun observeMonthBills(messId: String, monthKey: String): Flow<List<MonthlyBillEntity>>` |
| 194 | `fun observeMemberBills(messId: String, memberUid: String): Flow<List<MonthlyBillEntity>>` |
| 197 | `suspend fun upsertBills(bills: List<MonthlyBillEntity>)` |
| 200 | `fun observeMonthSnapshot(messId: String, monthKey: String): Flow<MonthlySnapshotEntity?>` |
| 203 | `fun observeAllSnapshots(messId: String): Flow<List<MonthlySnapshotEntity>>` |
| 206 | `suspend fun upsertSnapshot(snapshot: MonthlySnapshotEntity)` |
| 210 | `interface MessagingDao {` |
| 212 | `fun observeConversations(messId: String): Flow<List<ConversationEntity>>` |
| 215 | `fun observeMemberConversation(messId: String, memberUid: String): Flow<ConversationEntity?>` |
| 218 | `suspend fun upsertConversation(conversation: ConversationEntity)` |
| 221 | `suspend fun upsertConversations(conversations: List<ConversationEntity>)` |
| 224 | `fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>>` |
| 227 | `fun observeUnreadIncomingMessages(messId: String, myUid: String): Flow<List<ChatMessageEntity>>` |
| 230 | `fun observeBazarReminderMessages(messId: String): Flow<List<ChatMessageEntity>>` |
| 233 | `suspend fun getReadMessageIds(messId: String): List<String>` |
| 236 | `suspend fun upsertMessage(message: ChatMessageEntity)` |
| 239 | `suspend fun upsertMessages(messages: List<ChatMessageEntity>)` |
| 242 | `suspend fun markConversationMessagesRead(conversationId: String, readerUid: String, readAt: Long)` |
| 245 | `suspend fun deleteMessageById(messageId: String)` |
| 248 | `suspend fun deleteConversationById(conversationId: String)` |
| 252 | `interface NotificationAndAuditDao {` |
| 254 | `fun observeNotifications(messId: String, uid: String): Flow<List<NotificationEntity>>` |
| 257 | `suspend fun upsertNotification(notification: NotificationEntity)` |
| 260 | `suspend fun markNotificationRead(id: String)` |
| 263 | `fun observeAuditLogs(messId: String): Flow<List<AuditLogEntity>>` |
| 266 | `suspend fun upsertAuditLog(log: AuditLogEntity)` |
| 270 | `interface PendingSyncDao {` |
| 272 | `suspend fun getQueuedOperations(): List<PendingSyncOperationEntity>` |
| 275 | `fun observePendingCount(): Flow<Int>` |
| 278 | `suspend fun enqueue(operation: PendingSyncOperationEntity)` |
| 281 | `suspend fun updateStatus(operationId: String, status: String, retryCount: Int, lastError: String?, updatedAt: Long)` |
| 284 | `suspend fun deleteOperation(operationId: String)` |
| 289 | `interface AiChatDao {` |
| 291 | `fun observeSessions(): Flow<List<AiChatSessionEntity>>` |
| 294 | `suspend fun getMessagesForSession(sessionId: String): List<AiChatMessageEntity>` |
| 297 | `suspend fun upsertSession(session: AiChatSessionEntity)` |
| 300 | `suspend fun insertMessage(message: AiChatMessageEntity)` |
| 303 | `suspend fun deleteMessagesForSession(sessionId: String)` |
| 306 | `suspend fun deleteSession(sessionId: String)` |

## `app/src/main/java/com/messmate/ai/data/local/entity/Entities.kt`

| Line | Declaration |
|---:|---|
| 9 | `data class UserProfileEntity(` |
| 23 | `data class MessEntity(` |
| 37 | `data class MemberEntity(` |
| 56 | `data class AttendanceEntity(` |
| 73 | `data class MealRequestEntity(` |
| 94 | `data class MarketPurchaseEntity(` |
| 117 | `data class MonthlyGasConfigEntity(` |
| 132 | `data class MemberRentConfigEntity(` |
| 149 | `data class OtherExpenseEntity(` |
| 171 | `data class PaymentEntity(` |
| 192 | `data class MonthlyBillEntity(` |
| 217 | `data class MonthlySnapshotEntity(` |
| 240 | `data class ConversationEntity(` |
| 256 | `data class ChatMessageEntity(` |
| 274 | `data class NotificationEntity(` |
| 290 | `data class AuditLogEntity(` |
| 306 | `data class PendingSyncOperationEntity(` |
| 322 | `fun UserProfileEntity.toDomain() = UserProfile(` |
| 326 | `fun UserProfile.toEntity() = UserProfileEntity(` |
| 330 | `fun MessEntity.toDomain() = Mess(id, name, currentAdminUid, inviteCode, createdAt, updatedAt, version)` |
| 331 | `fun Mess.toEntity() = MessEntity(id, name, currentAdminUid, inviteCode, createdAt, updatedAt, version)` |
| 333 | `fun MemberEntity.toDomain() = Member(` |
| 339 | `fun Member.toEntity() = MemberEntity(` |
| 344 | `fun AttendanceEntity.toDomain() = AttendanceRecord(` |
| 349 | `fun AttendanceRecord.toEntity() = AttendanceEntity(` |
| 354 | `fun MealRequestEntity.toDomain() = MealCancellationRequest(` |
| 360 | `fun MealCancellationRequest.toEntity() = MealRequestEntity(` |
| 365 | `fun MarketPurchaseEntity.toDomain() = MarketPurchase(` |
| 370 | `fun MarketPurchase.toEntity() = MarketPurchaseEntity(` |
| 375 | `fun MonthlyGasConfigEntity.toDomain() = MonthlyGasConfig(` |
| 379 | `fun MonthlyGasConfig.toEntity() = MonthlyGasConfigEntity(` |
| 383 | `fun MemberRentConfigEntity.toDomain() = MemberRentConfig(` |
| 387 | `fun MemberRentConfig.toEntity() = MemberRentConfigEntity(` |
| 391 | `fun OtherExpenseEntity.toDomain() = OtherExpense(` |
| 396 | `fun OtherExpense.toEntity() = OtherExpenseEntity(` |
| 401 | `fun PaymentEntity.toDomain() = Payment(` |
| 406 | `fun Payment.toEntity() = PaymentEntity(` |
| 411 | `fun MonthlyBillEntity.toDomain() = MonthlyBill(` |
| 417 | `fun MonthlyBill.toEntity() = MonthlyBillEntity(` |
| 423 | `fun MonthlySnapshotEntity.toDomain() = MonthlySnapshot(` |
| 429 | `fun MonthlySnapshot.toEntity() = MonthlySnapshotEntity(` |
| 435 | `fun ConversationEntity.toDomain() = Conversation(` |
| 440 | `fun Conversation.toEntity() = ConversationEntity(` |
| 445 | `fun ChatMessageEntity.toDomain() = ChatMessage(` |
| 450 | `fun ChatMessage.toEntity() = ChatMessageEntity(` |
| 455 | `fun NotificationEntity.toDomain() = AppNotification(` |
| 459 | `fun AppNotification.toEntity() = NotificationEntity(` |
| 463 | `fun AuditLogEntity.toDomain() = AuditLog(` |
| 467 | `fun AuditLog.toEntity() = AuditLogEntity(` |
| 473 | `data class AiChatSessionEntity(` |
| 484 | `data class AiChatMessageEntity(` |

## `app/src/main/java/com/messmate/ai/data/remote/BanglaAiClient.kt`

| Line | Declaration |
|---:|---|
| 20 | `data class AiChatMessageDto(` |
| 26 | `data class AiMemberDto(` |
| 33 | `data class AiContextDto(` |
| 46 | `data class AiAttachmentDto(` |
| 55 | `data class AiChatRequestDto(` |
| 61 | `sealed interface AiWorkerResponse {` |
| 62 | `data class Message(val text: String) : AiWorkerResponse` |
| 63 | `data class ToolCall(` |
| 71 | `class BanglaAiClient @Inject constructor() {` |
| 91 | `suspend fun sendChat(` |

## `app/src/main/java/com/messmate/ai/data/remote/MessRealtimeSyncManager.kt`

| Line | Declaration |
|---:|---|
| 31 | `class MessRealtimeSyncManager @Inject constructor(` |
| 61 | `fun updateUserContext(uid: String?, adminUid: String?, notificationsEnabled: Boolean) {` |
| 68 | `fun startSync(messId: String) {` |
| 91 | `suspend fun refreshNow() {` |
| 96 | `private suspend fun pullAllMessData(messId: String) {` |
| 324 | `private suspend fun subscribeRealtime(messId: String) {` |
| 401 | `fun stopSync() {` |
| 416 | `private fun JsonObject.str(key: String): String = this[key]?.jsonPrimitive?.contentOrNull.orEmpty()` |
| 417 | `private fun JsonObject.optStr(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull` |
| 418 | `private fun JsonObject.dbl(key: String, default: Double = 0.0): Double = this[key]?.jsonPrimitive?.doubleOrNull ?: default` |

## `app/src/main/java/com/messmate/ai/data/remote/SupabaseDataSource.kt`

| Line | Declaration |
|---:|---|
| 22 | `object SupabaseTables {` |
| 41 | `class SupabaseDataSource @Inject constructor(` |
| 46 | `suspend fun awaitAuthSession(): Boolean {` |
| 51 | `suspend fun upsertJson(table: String, jsonPayload: String) {` |
| 63 | `suspend fun deleteById(table: String, idColumn: String = "id", idValue: String) {` |
| 70 | `suspend fun getByColumn(table: String, column: String, value: String): List<JsonObject> {` |
| 77 | `suspend fun markThreadMessagesReadRemote(messId: String, conversationId: String, readerUid: String) {` |
| 101 | `suspend fun registerFcmToken(uid: String, messId: String, token: String) {` |
| 128 | `suspend fun sendWebPush(recipientUid: String, messId: String, title: String, body: String) {` |
| 155 | `suspend fun transferMessAdminRpc(messId: String, targetUid: String) {` |
| 164 | `suspend fun joinMessByInviteCodeRpc(inviteCode: String): JsonObject {` |

## `app/src/main/java/com/messmate/ai/data/repository/MessRepository.kt`

| Line | Declaration |
|---:|---|
| 31 | `class MessRepository @Inject constructor(` |
| 40 | `fun observeAllMesses(): Flow<List<Mess>> = messDao.observeAllMesses().map { it.map { e -> e.toDomain() } }` |
| 42 | `fun observeMess(messId: String): Flow<Mess?> = messDao.observeMess(messId).map { it?.toDomain() }` |
| 44 | `fun observeAllMembers(messId: String): Flow<List<Member>> =` |
| 47 | `fun observeActiveMembers(messId: String): Flow<List<Member>> =` |
| 50 | `fun observeMember(messId: String, uid: String): Flow<Member?> =` |
| 53 | `fun pagedMembers(` |
| 78 | `suspend fun createMessWorkspace(` |
| 139 | `suspend fun joinMessByInviteCode(` |
| 176 | `suspend fun addOrUpdateMember(` |
| 220 | `suspend fun toggleMemberStatus(` |
| 247 | `suspend fun switchActiveMess(uid: String, messId: String) = withContext(Dispatchers.IO) {` |
| 251 | `suspend fun renameMess(messId: String, actorUid: String, actorName: String, newName: String): Result<Unit> =` |
| 270 | `suspend fun removeMemberPermanently(` |
| 288 | `suspend fun leaveMess(messId: String, uid: String): Result<Unit> = withContext(Dispatchers.IO) {` |
| 300 | `suspend fun deleteMessWorkspace(messId: String, adminUid: String): Result<Unit> = withContext(Dispatchers.IO) {` |
| 312 | `suspend fun transferAdminResponsibility(` |
| 344 | `private suspend fun enqueueMemberSync(member: Member) {` |
| 365 | `private suspend fun logAudit(` |

## `app/src/main/java/com/messmate/ai/data/repository/MessagingAndLogsRepository.kt`

| Line | Declaration |
|---:|---|
| 24 | `class MessagingAndLogsRepository @Inject constructor(` |
| 31 | `fun observeAdminInbox(messId: String): Flow<List<Conversation>> =` |
| 34 | `fun observeMemberConversation(messId: String, memberUid: String): Flow<Conversation?> =` |
| 37 | `fun observeBazarReminderMessages(messId: String): Flow<List<ChatMessage>> =` |
| 40 | `fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =` |
| 43 | `fun observeNotifications(messId: String, uid: String): Flow<List<AppNotification>> =` |
| 46 | `fun observeAuditLogs(messId: String): Flow<List<AuditLog>> =` |
| 53 | `suspend fun sendBazarReminderNotification(` |
| 98 | `suspend fun sendMessage(` |
| 170 | `suspend fun editMessage(` |
| 197 | `suspend fun deleteMessage(` |
| 208 | `suspend fun markConversationRead(` |

## `app/src/main/java/com/messmate/ai/data/repository/OperationsRepository.kt`

| Line | Declaration |
|---:|---|
| 28 | `class OperationsRepository @Inject constructor(` |
| 42 | `fun observeMonthAttendance(messId: String, monthKey: String): Flow<List<AttendanceRecord>> =` |
| 45 | `fun observeDateAttendance(messId: String, dateIso: String): Flow<List<AttendanceRecord>> =` |
| 48 | `fun observeMemberMonthAttendance(messId: String, memberUid: String, monthKey: String): Flow<List<AttendanceRecord>> =` |
| 51 | `fun observeAllMealRequests(messId: String): Flow<List<MealCancellationRequest>> =` |
| 54 | `fun observeMemberMealRequests(messId: String, memberUid: String): Flow<List<MealCancellationRequest>> =` |
| 57 | `fun observePendingRequestsCount(messId: String): Flow<Int> =` |
| 60 | `fun observeMonthPurchases(messId: String, monthKey: String): Flow<List<MarketPurchase>> =` |
| 63 | `fun observeGasConfig(messId: String, monthKey: String): Flow<MonthlyGasConfig?> =` |
| 66 | `fun observeMonthRents(messId: String, monthKey: String): Flow<List<MemberRentConfig>> =` |
| 69 | `fun observeMonthOtherExpenses(messId: String, monthKey: String): Flow<List<OtherExpense>> =` |
| 72 | `fun observeMonthPayments(messId: String, monthKey: String): Flow<List<Payment>> =` |
| 75 | `fun observeMemberPayments(messId: String, memberUid: String): Flow<List<Payment>> =` |
| 78 | `fun observeMonthSnapshot(messId: String, monthKey: String): Flow<MonthlySnapshot?> =` |
| 81 | `fun observeAllSnapshots(messId: String): Flow<List<MonthlySnapshot>> =` |
| 84 | `fun observeLiveMonthlyCalculation(messId: String, monthKey: String): Flow<MonthlyCalculationSummary> {` |
| 140 | `suspend fun setAttendance(` |
| 183 | `suspend fun setGuestMeals(` |
| 235 | `suspend fun copyYesterdayAttendance(` |
| 269 | `suspend fun submitMealCancellationRequest(` |
| 320 | `suspend fun reviewMealCancellationRequest(` |
| 385 | `suspend fun saveMarketPurchase(` |
| 444 | `suspend fun deleteMarketPurchase(messId: String, actorUid: String, actorName: String, purchase: MarketPurchase): Result<Unit> =` |
| 455 | `suspend fun setMonthlyGasCharge(` |
| 492 | `suspend fun setMemberRent(` |
| 535 | `suspend fun saveOtherExpense(` |
| 593 | `suspend fun savePayment(` |
| 647 | `suspend fun validateMonthClosing(messId: String, monthKey: String): MonthlyClosingValidationResult =` |
| 667 | `suspend fun closeMonth(messId: String, monthKey: String, adminUid: String, adminName: String): Result<MonthlySnapshot> =` |
| 734 | `suspend fun reopenMonth(` |
| 778 | `private suspend fun ensureMonthOpen(messId: String, monthKey: String) {` |
| 790 | `private suspend fun logAudit(` |

## `app/src/main/java/com/messmate/ai/data/sync/MessLiveNotificationService.kt`

| Line | Declaration |
|---:|---|
| 16 | `class MessLiveNotificationService : Service() {` |
| 21 | `override fun onBind(intent: Intent?): IBinder? = null` |
| 23 | `override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {` |
| 75 | `fun start(context: Context, messId: String, uid: String?, adminUid: String?) {` |
| 85 | `fun stop(context: Context) {` |

## `app/src/main/java/com/messmate/ai/data/sync/MessMateFirebaseMessagingService.kt`

| Line | Declaration |
|---:|---|
| 15 | `class MessMateFirebaseMessagingService : FirebaseMessagingService() {` |
| 22 | `override fun onMessageReceived(remoteMessage: RemoteMessage) {` |
| 44 | `override fun onNewToken(token: String) {` |

## `app/src/main/java/com/messmate/ai/data/sync/NotificationReplyReceiver.kt`

| Line | Declaration |
|---:|---|
| 21 | `class NotificationReplyReceiver : BroadcastReceiver() {` |
| 26 | `override fun onReceive(context: Context, intent: Intent) {` |

## `app/src/main/java/com/messmate/ai/data/sync/SyncManager.kt`

| Line | Declaration |
|---:|---|
| 33 | `data class SyncStatusSummary(` |
| 39 | `class SyncManager @Inject constructor(` |
| 54 | `suspend fun enqueueUpsert(` |
| 74 | `suspend fun enqueueDelete(` |
| 92 | `suspend fun flushPendingNow(): Boolean = flushMutex.withLock {` |
| 144 | `fun scheduleUpdateChecks() {` |
| 158 | `fun scheduleSync() {` |
| 162 | `private fun enqueueBackgroundWorker() {` |

## `app/src/main/java/com/messmate/ai/data/sync/SyncWorker.kt`

| Line | Declaration |
|---:|---|
| 16 | `class SyncWorker @AssistedInject constructor(` |
| 23 | `override suspend fun doWork(): Result = withContext(Dispatchers.IO) {` |

## `app/src/main/java/com/messmate/ai/data/update/AppUpdateManager.kt`

| Line | Declaration |
|---:|---|
| 24 | `data class AppUpdateInfo(` |
| 30 | `sealed interface UpdateCheckResult {` |
| 31 | `data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult` |
| 32 | `data object UpToDate : UpdateCheckResult` |
| 33 | `data class Failed(val reason: String) : UpdateCheckResult` |
| 36 | `sealed interface UpdateDownloadState {` |
| 37 | `data object Idle : UpdateDownloadState` |
| 38 | `data class Downloading(val progressPercent: Int) : UpdateDownloadState` |
| 39 | `data object ReadyToInstall : UpdateDownloadState` |
| 40 | `data class PermissionRequired(val message: String) : UpdateDownloadState` |
| 41 | `data class Error(val message: String) : UpdateDownloadState` |
| 45 | `class AppUpdateManager @Inject constructor(` |
| 63 | `suspend fun checkForUpdateResult(): UpdateCheckResult = withContext(Dispatchers.IO) {` |
| 185 | `private fun cleanReleaseNotes(raw: String): String {` |
| 209 | `private fun extractAtomEntryNotes(xml: String): String {` |
| 226 | `private fun fetchRawReleaseNotes(tagOrRef: String): String {` |
| 251 | `suspend fun checkForUpdate(): AppUpdateInfo? =` |
| 254 | `suspend fun downloadAndInstall(update: AppUpdateInfo) {` |
| 332 | `private fun launchApkInstaller(apkFile: File) {` |
| 345 | `private fun compareSemVer(remote: String, local: String): Int {` |

## `app/src/main/java/com/messmate/ai/data/update/AppUpdateWorker.kt`

| Line | Declaration |
|---:|---|
| 12 | `class AppUpdateWorker @AssistedInject constructor(` |
| 19 | `override suspend fun doWork(): Result {` |

## `app/src/main/java/com/messmate/ai/di/AppModules.kt`

| Line | Declaration |
|---:|---|
| 25 | `object AppModules {` |
| 29 | `fun provideSupabaseClient(): SupabaseClient {` |
| 42 | `override fun migrate(db: SupportSQLiteDatabase) {` |
| 58 | `fun provideDatabase(@ApplicationContext context: Context): MessMateDatabase {` |

## `app/src/main/java/com/messmate/ai/domain/engine/AccountingEngine.kt`

| Line | Declaration |
|---:|---|
| 22 | `data class MonthlyClosingValidationResult(` |
| 28 | `data class MonthlyCalculationSummary(` |
| 40 | `class AccountingEngine @Inject constructor() {` |
| 42 | `fun roundMoney(value: BigDecimal): BigDecimal =` |
| 45 | `fun roundMoneyDouble(value: Double): Double =` |
| 48 | `fun calculateItemTotal(quantity: Double, unitPrice: Double): Double {` |
| 56 | `fun calculateWeightedMeals(records: List<AttendanceRecord>): Double {` |
| 63 | `fun calculateWeightedMealsByMember(` |
| 79 | `fun calculateMealRateHighPrecision(` |
| 97 | `fun allocateMealCosts(` |
| 162 | `fun allocateExpenseShares(expense: OtherExpense): Map<String, BigDecimal> {` |
| 206 | `fun calculateMonthlySummary(` |
| 331 | `fun validateMonthlyClosing(` |

## `app/src/main/java/com/messmate/ai/domain/engine/OfflineBanglaCommandParser.kt`

| Line | Declaration |
|---:|---|
| 10 | `data class ParsedCommandResult(` |
| 32 | `class OfflineBanglaCommandParser @Inject constructor() {` |
| 63 | `fun normalizeBanglaDigits(input: String): String {` |
| 71 | `fun parse(` |
| 143 | `private fun extractDate(lower: String, today: LocalDate): String {` |
| 155 | `private fun detectCommandType(lower: String): ParsedCommandType {` |
| 169 | `private fun findBestMemberMatch(normalized: String, members: List<Member>): Member? {` |
| 189 | `private fun extractQuantityAndUnit(normalized: String): Pair<Double?, String?> {` |
| 202 | `private fun extractPrice(normalized: String, detectedQuantity: Double?): Double? {` |
| 222 | `private fun extractMarketItemName(normalized: String): String {` |
| 238 | `private fun buildMarketResult(` |
| 283 | `private fun buildPaymentResult(` |
| 309 | `private fun buildExpenseResult(` |

## `app/src/main/java/com/messmate/ai/domain/engine/RoleManager.kt`

| Line | Declaration |
|---:|---|
| 10 | `data class AdminTransferResult(` |
| 17 | `class RoleManager @Inject constructor() {` |
| 19 | `fun isCurrentAdmin(mess: Mess?, userUid: String?): Boolean {` |
| 24 | `fun resolveRole(mess: Mess?, member: Member?): MemberRole {` |
| 35 | `fun transferAdmin(` |
| 81 | `fun shouldShowMonthEndAdminHandoverReminder(` |

## `app/src/main/java/com/messmate/ai/domain/model/DomainModels.kt`

| Line | Declaration |
|---:|---|
| 3 | `data class UserProfile(` |
| 16 | `data class Mess(` |
| 26 | `data class Member(` |
| 41 | `data class AttendanceRecord(` |
| 56 | `data class MealCancellationRequest(` |
| 75 | `data class MarketPurchase(` |
| 94 | `data class MonthlyGasConfig(` |
| 109 | `data class MemberRentConfig(` |
| 122 | `data class OtherExpense(` |
| 140 | `data class Payment(` |
| 157 | `data class MonthlyBill(` |
| 178 | `data class MonthlySnapshot(` |
| 197 | `data class Conversation(` |
| 209 | `data class ChatMessage(` |
| 223 | `data class AppNotification(` |
| 235 | `data class AuditLog(` |
| 247 | `enum class NavbarThemeMode(val titleBn: String, val titleEn: String, val descBn: String) {` |
| 254 | `enum class RefreshThemeMode(val titleBn: String, val titleEn: String, val descBn: String) {` |
| 261 | `data class AppSettings(` |
| 279 | `fun AppSettings.cutoffMinutesFor(period: MealPeriod): Int = when (period) {` |
| 285 | `fun formatCutoffTime(minutesFromMidnight: Int): String {` |
| 298 | `fun isMealCutoffPassed(targetDateIso: String, period: MealPeriod, settings: AppSettings): Boolean {` |

## `app/src/main/java/com/messmate/ai/domain/model/Enums.kt`

| Line | Declaration |
|---:|---|
| 3 | `enum class MemberRole {` |
| 8 | `enum class MembershipStatus {` |
| 13 | `enum class AttendanceStatus {` |
| 19 | `enum class MealPeriod(val weight: Double, val displayName: String) {` |
| 29 | `enum class CancellationRequestStatus {` |
| 36 | `enum class ExpenseSharingMethod {` |
| 42 | `enum class PaymentMethod(val displayName: String) {` |
| 51 | `enum class ThemeMode {` |
| 57 | `enum class AppLanguage(val label: String) {` |
| 62 | `enum class SyncState {` |
| 70 | `enum class ParsedCommandType {` |
| 77 | `enum class NotificationType {` |

## `app/src/main/java/com/messmate/ai/ui/components/GlassComponents.kt`

| Line | Declaration |
|---:|---|
| 102 | `object LiquidGlassIndication : IndicationNodeFactory {` |
| 103 | `override fun create(interactionSource: InteractionSource): DelegatableNode =` |
| 106 | `override fun hashCode(): Int = -1` |
| 107 | `override fun equals(other: Any?): Boolean = other === this` |
| 110 | `private class LiquidGlassIndicationNode(` |
| 116 | `override fun onAttach() {` |
| 137 | `override fun ContentDrawScope.draw() {` |
| 165 | `fun Modifier.elasticLiquidTouch(` |
| 271 | `fun LiquidGlassBackdrop(` |
| 326 | `val LocalAnimatedCardKeys = staticCompositionLocalOf<MutableSet<Int>?> { null }` |
| 329 | `fun LiquidGlassCard(` |
| 416 | `fun ProfileAvatar(` |
| 450 | `fun SettingsRowItem(` |
| 489 | `fun MetricTile(` |
| 541 | `fun SyncStatusBadge(` |
| 612 | `fun MonthSelectorBar(` |
| 699 | `fun ReadOnlyArchiveBanner(monthKey: String) {` |
| 723 | `fun EmptyStateGlass(` |
| 762 | `fun LoadingStateGlass(message: String = "Loading...") {` |
| 776 | `fun ErrorBannerGlass(` |
| 810 | `fun formatTaka(amount: Double): String = "৳${"%.2f".format(amount)}"` |
| 814 | `fun realCurrentMonthKey(): String = YearMonth.now().format(MONTH_FMT)` |
| 816 | `fun isCurrentMonth(monthKey: String): Boolean = monthKey == realCurrentMonthKey()` |
| 818 | `fun isPastMonth(monthKey: String): Boolean = runCatching {` |
| 822 | `fun isFutureMonth(monthKey: String): Boolean = runCatching {` |
| 826 | `fun clampToCurrentMonth(monthKey: String): String = runCatching {` |
| 832 | `fun shiftMonthKey(monthKey: String, deltaMonths: Long): String {` |
| 841 | `private data class TourStep(` |
| 852 | `fun SpotlightAppTourOverlay(` |
| 1128 | `fun GlassModalDialog(` |
| 1152 | `fun GlassPillButton(` |
| 1213 | `fun MandatoryUpdateOverlay(` |
| 1342 | `fun LiquidGlassToastBanner(` |
| 1388 | `fun LiquidGlassPullIndicator(` |
| 1596 | `fun pointAt(d: Float): Offset {` |

## `app/src/main/java/com/messmate/ai/ui/navigation/MessMateNavHost.kt`

| Line | Declaration |
|---:|---|
| 121 | `fun MessMateAppRoot(` |
| 277 | `private fun AuthenticatedMainScaffold(` |
| 693 | `override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {` |
| 700 | `override fun onPostScroll(` |
| 711 | `override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {` |

## `app/src/main/java/com/messmate/ai/ui/screens/AttendanceScreen.kt`

| Line | Declaration |
|---:|---|
| 32 | `fun AttendanceScreen(` |

## `app/src/main/java/com/messmate/ai/ui/screens/AuthAndOnboardingScreens.kt`

| Line | Declaration |
|---:|---|
| 59 | `fun SplashScreen() {` |
| 138 | `private fun Modifier.authScatterPiece(` |
| 177 | `private enum class AuthScreenMode { LOGIN, REGISTER, FORGOT }` |
| 180 | `fun AuthScreen(` |
| 199 | `fun switchAuthMode(next: AuthScreenMode) {` |
| 643 | `fun ProfileCompletionScreen(` |
| 770 | `fun WorkspaceSetupScreen(` |

## `app/src/main/java/com/messmate/ai/ui/screens/DashboardScreen.kt`

| Line | Declaration |
|---:|---|
| 50 | `fun DashboardScreen(` |
| 839 | `private fun periodLabel(period: MealPeriod, isBangla: Boolean): String = if (isBangla) {` |
| 850 | `private fun QuickActionTile(` |

## `app/src/main/java/com/messmate/ai/ui/screens/MarketAndExpensesScreens.kt`

| Line | Declaration |
|---:|---|
| 34 | `fun MarketScreen(` |
| 299 | `fun ExpensesScreen(` |

## `app/src/main/java/com/messmate/ai/ui/screens/MembersScreens.kt`

| Line | Declaration |
|---:|---|
| 20 | `fun MemberDirectoryScreen(` |
| 175 | `fun MemberDetailsScreen(` |

## `app/src/main/java/com/messmate/ai/ui/screens/PaymentsAndBillsScreens.kt`

| Line | Declaration |
|---:|---|
| 38 | `fun PaymentsScreen(` |
| 198 | `fun MonthlyBillsScreen(` |
| 475 | `private fun shareBillReceiptCard(` |

## `app/src/main/java/com/messmate/ai/ui/screens/ProfileScreen.kt`

| Line | Declaration |
|---:|---|
| 32 | `fun ProfileScreen(` |

## `app/src/main/java/com/messmate/ai/ui/screens/ReportsMessagesAiSettingsScreens.kt`

| Line | Declaration |
|---:|---|
| 141 | `fun ReportsScreen(` |
| 235 | `fun PrivateMessagesScreen(` |
| 574 | `fun BanglaAiLogo(` |
| 608 | `fun drawFourPointStar(sx: Float, sy: Float, arm: Float) {` |
| 641 | `private data class FileBadgeStyle(` |
| 647 | `private fun specialistFileStyle(name: String, mime: String): FileBadgeStyle {` |
| 670 | `private fun AiAttachmentCard(` |
| 805 | `private fun readAttachmentFromUri(context: android.content.Context, uri: Uri): AiAttachmentDto? {` |
| 851 | `fun AiCommandParserScreen(` |
| 1602 | `fun expandCapsule() {` |
| 1643 | `fun collapseCapsule() {` |
| 2328 | `fun SettingsAndAdminScreen(` |
| 2908 | `fun PerMealCutoffDialog(` |
| 3019 | `fun NotificationsScreen(` |
| 3266 | `private fun notifPeriodLabel(period: MealPeriod, isBangla: Boolean): String = if (isBangla) {` |

## `app/src/main/java/com/messmate/ai/ui/theme/AppStrings.kt`

| Line | Declaration |
|---:|---|
| 8 | `data class AppStrings(` |
| 85 | `fun stringsFor(language: AppLanguage): AppStrings = when (language) {` |
| 241 | `val LocalStrings = staticCompositionLocalOf { stringsFor(AppLanguage.ENGLISH) }` |

## `app/src/main/java/com/messmate/ai/ui/theme/Theme.kt`

| Line | Declaration |
|---:|---|
| 17 | `data class GlassPalette(` |
| 53 | `val LocalGlassPalette = staticCompositionLocalOf { LightGlassPalette }` |
| 54 | `val LocalReducedMotion = staticCompositionLocalOf { false }` |
| 104 | `fun MessMateTheme(` |

## `app/src/main/java/com/messmate/ai/ui/viewmodel/FeatureViewModels.kt`

| Line | Declaration |
|---:|---|
| 46 | `data class AuthUiState(` |
| 53 | `class AuthViewModel @Inject constructor(` |
| 61 | `fun loginWithEmail(email: String, password: String) {` |
| 76 | `fun registerWithEmail(email: String, password: String) {` |
| 91 | `fun signInWithGoogle(activityContext: Context) {` |
| 102 | `fun sendPasswordReset(email: String) {` |
| 115 | `fun linkGoogleAccount(activityContext: Context) {` |
| 135 | `fun setOrLinkPassword(password: String) {` |
| 144 | `fun completeProfile(uid: String, fullName: String, email: String, phoneNumber: String, photoUrl: String?) {` |
| 153 | `fun createMessWorkspace(messName: String, profile: UserProfile) {` |
| 162 | `fun joinMessByCode(inviteCode: String, profile: UserProfile) {` |
| 171 | `fun clearMessages() {` |
| 178 | `data class DashboardUiState(` |
| 204 | `class DashboardViewModel @Inject constructor(` |
| 211 | `fun observeDashboard(messId: String, userUid: String, monthKey: String): Flow<DashboardUiState> {` |
| 283 | `class MembersViewModel @Inject constructor(` |
| 303 | `fun pagedMembers(messId: String): Flow<PagingData<Member>> {` |
| 317 | `fun observeAllMembers(messId: String): Flow<List<Member>> = messRepository.observeAllMembers(messId)` |
| 319 | `fun observeMemberDetails(messId: String, memberUid: String, monthKey: String): Flow<Triple<Member?, MonthlyBill?, List<Payment>>> {` |
| 329 | `fun updateSearch(q: String) { _searchQuery.value = q }` |
| 330 | `fun updateStatusFilter(status: MembershipStatus?) { _statusFilter.value = status }` |
| 331 | `fun updateRoleFilter(role: MemberRole?) { _roleFilter.value = role }` |
| 332 | `fun updateSortBy(sort: String) { _sortBy.value = sort }` |
| 334 | `fun saveMember(messId: String, actorUid: String, actorName: String, uid: String?, name: String, email: String, phone: String) {` |
| 342 | `fun toggleStatus(messId: String, actorUid: String, actorName: String, targetUid: String, status: MembershipStatus) {` |
| 350 | `fun removeMember(messId: String, actorUid: String, actorName: String, targetUid: String) {` |
| 358 | `fun transferAdmin(messId: String, currentAdminUid: String, targetUid: String) {` |
| 366 | `fun clearMessage() { _actionMessage.value = null }` |
| 372 | `class AttendanceAndRequestsViewModel @Inject constructor(` |
| 383 | `fun setSelectedDate(dateIso: String) { _selectedDateIso.value = dateIso }` |
| 385 | `fun observeMembers(messId: String) = messRepository.observeActiveMembers(messId)` |
| 386 | `fun observeDateAttendance(messId: String, dateIso: String) = operationsRepository.observeDateAttendance(messId, dateIso)` |
| 387 | `fun observeMonthAttendance(messId: String, monthKey: String) = operationsRepository.observeMonthAttendance(messId, monthKey)` |
| 388 | `fun observeAllRequests(messId: String) = operationsRepository.observeAllMealRequests(messId)` |
| 389 | `fun observeMemberRequests(messId: String, uid: String) = operationsRepository.observeMemberMealRequests(messId, uid)` |
| 391 | `fun setAttendance(` |
| 402 | `fun setGuestMeals(` |
| 416 | `fun copyYesterdayAttendance(messId: String, actorUid: String, actorName: String, targetDateIso: String) {` |
| 430 | `fun submitCancellationRequest(` |
| 441 | `fun reviewRequest(request: MealCancellationRequest, adminUid: String, adminName: String, decision: CancellationRequestStatus) {` |
| 449 | `fun clearFeedback() { _feedback.value = null }` |
| 455 | `class MarketAndExpensesViewModel @Inject constructor(` |
| 463 | `fun observeMembers(messId: String) = messRepository.observeActiveMembers(messId)` |
| 464 | `fun observePurchases(messId: String, monthKey: String) = operationsRepository.observeMonthPurchases(messId, monthKey)` |
| 465 | `fun observeGasConfig(messId: String, monthKey: String) = operationsRepository.observeGasConfig(messId, monthKey)` |
| 466 | `fun observeRents(messId: String, monthKey: String) = operationsRepository.observeMonthRents(messId, monthKey)` |
| 467 | `fun observeOtherExpenses(messId: String, monthKey: String) = operationsRepository.observeMonthOtherExpenses(messId, monthKey)` |
| 469 | `fun savePurchase(` |
| 482 | `fun deletePurchase(messId: String, actorUid: String, actorName: String, purchase: MarketPurchase) {` |
| 490 | `fun updateGasCharge(messId: String, monthKey: String, adminUid: String, adminName: String, amount: Double) {` |
| 498 | `fun updateMemberRent(messId: String, monthKey: String, memberUid: String, memberName: String, adminUid: String, adminName: String, rentAmount: Doub...` |
| 506 | `fun saveOtherExpense(` |
| 518 | `fun clearFeedback() { _feedback.value = null }` |
| 524 | `class PaymentsAndBillingViewModel @Inject constructor(` |
| 535 | `fun observeMembers(messId: String) = messRepository.observeAllMembers(messId)` |
| 536 | `fun observePayments(messId: String, monthKey: String) = operationsRepository.observeMonthPayments(messId, monthKey)` |
| 537 | `fun observePurchases(messId: String, monthKey: String) = operationsRepository.observeMonthPurchases(messId, monthKey)` |
| 538 | `fun observeCalculation(messId: String, monthKey: String) = operationsRepository.observeLiveMonthlyCalculation(messId, monthKey)` |
| 539 | `fun observeSnapshot(messId: String, monthKey: String) = operationsRepository.observeMonthSnapshot(messId, monthKey)` |
| 540 | `fun observeAllSnapshots(messId: String) = operationsRepository.observeAllSnapshots(messId)` |
| 542 | `fun savePayment(` |
| 554 | `fun checkCloseValidation(messId: String, monthKey: String) {` |
| 560 | `fun closeMonth(messId: String, monthKey: String, adminUid: String, adminName: String) {` |
| 571 | `fun reopenMonth(messId: String, monthKey: String, adminUid: String, adminName: String, reason: String) {` |
| 579 | `fun clearFeedback() { _feedback.value = null }` |
| 580 | `fun clearValidation() { _closingValidation.value = null }` |
| 586 | `class MessagingViewModel @Inject constructor(` |
| 591 | `fun observeAdminInbox(messId: String) = messagingRepository.observeAdminInbox(messId)` |
| 592 | `fun observeMemberConversation(messId: String, memberUid: String) = messagingRepository.observeMemberConversation(messId, memberUid)` |
| 593 | `fun observeMessages(conversationId: String) = messagingRepository.observeMessages(conversationId)` |
| 594 | `fun observeMembers(messId: String) = messRepository.observeActiveMembers(messId)` |
| 596 | `fun observeAuditLogs(messId: String) = messagingRepository.observeAuditLogs(messId)` |
| 598 | `fun sendBazarReminderNotification(` |
| 607 | `fun sendMessage(` |
| 616 | `fun editMessage(messId: String, message: ChatMessage, newText: String) {` |
| 620 | `fun deleteMessage(messId: String, messageId: String) {` |
| 624 | `fun markRead(messId: String, memberUid: String, readerUid: String, readerRole: MemberRole) {` |
| 633 | `data class AiChatBubble(` |
| 642 | `data class PendingAiToolCall(` |
| 648 | `data class BanglaAiUiState(` |
| 658 | `class AiParserViewModel @Inject constructor(` |
| 678 | `fun startNewChat() {` |
| 683 | `fun loadSession(sessionId: String) {` |
| 699 | `fun deleteSession(sessionId: String) {` |
| 709 | `fun dismissError() {` |
| 713 | `fun addAttachment(attachment: AiAttachmentDto) {` |
| 720 | `fun removeAttachment(index: Int) {` |
| 728 | `fun sendMessage(` |
| 808 | `fun confirmPendingTool(` |
| 834 | `fun cancelPendingTool() {` |
| 846 | `fun retryFailedMessage(bubbleId: String) {` |
| 865 | `fun rewriteAiResponse(aiBubbleId: String, mode: String) {` |
| 885 | `private suspend fun callWorker(` |
| 997 | `private suspend fun executeToolSafely(` |
| 1226 | `class ReportsViewModel @Inject constructor(` |
| 1236 | `fun observeCalculation(messId: String, monthKey: String) = operationsRepository.observeLiveMonthlyCalculation(messId, monthKey)` |
| 1237 | `fun observePurchases(messId: String, monthKey: String) = operationsRepository.observeMonthPurchases(messId, monthKey)` |
| 1238 | `fun observePayments(messId: String, monthKey: String) = operationsRepository.observeMonthPayments(messId, monthKey)` |
| 1239 | `fun observeAttendance(messId: String, monthKey: String) = operationsRepository.observeMonthAttendance(messId, monthKey)` |
| 1240 | `fun observeOtherExpenses(messId: String, monthKey: String) = operationsRepository.observeMonthOtherExpenses(messId, monthKey)` |
| 1241 | `fun observeSnapshots(messId: String) = operationsRepository.observeAllSnapshots(messId)` |
| 1242 | `fun observeMembers(messId: String) = messRepository.observeAllMembers(messId)` |
| 1243 | `fun observeAuditLogs(messId: String) = messagingAndLogsRepository.observeAuditLogs(messId)` |
| 1245 | `fun exportBillsCsv(activityContext: Context, monthKey: String, bills: List<MonthlyBill>) {` |
| 1255 | `fun exportMarketCsv(activityContext: Context, monthKey: String, purchases: List<MarketPurchase>, members: List<Member>) {` |
| 1266 | `fun exportPaymentsCsv(activityContext: Context, monthKey: String, payments: List<Payment>, members: List<Member>) {` |
| 1277 | `fun exportAttendanceCsv(activityContext: Context, monthKey: String, records: List<AttendanceRecord>, members: List<Member>) {` |
| 1288 | `fun clearStatus() { _exportStatus.value = null }` |

## `app/src/main/java/com/messmate/ai/ui/viewmodel/MainViewModel.kt`

| Line | Declaration |
|---:|---|
| 38 | `sealed interface AppEntryDestination {` |
| 39 | `data object Splash : AppEntryDestination` |
| 40 | `data object Auth : AppEntryDestination` |
| 41 | `data object ProfileCompletion : AppEntryDestination` |
| 42 | `data object WorkspaceSetup : AppEntryDestination` |
| 43 | `data object Home : AppEntryDestination` |
| 46 | `data class SessionUiState(` |
| 62 | `class MainViewModel @Inject constructor(` |
| 241 | `fun setThemeMode(mode: ThemeMode) {` |
| 245 | `fun setRefreshTheme(mode: RefreshThemeMode) {` |
| 249 | `fun setNavbarTheme(mode: NavbarThemeMode) {` |
| 253 | `fun setLanguage(language: AppLanguage) {` |
| 257 | `fun setReducedMotion(enabled: Boolean) {` |
| 261 | `fun setNotificationsEnabled(enabled: Boolean) {` |
| 265 | `fun setMealCutoffHour(hour: Int) {` |
| 269 | `fun setMealCutoffs(breakfastMin: Int, lunchMin: Int, dinnerMin: Int) {` |
| 273 | `fun markAiSwipeHintSeen() {` |
| 277 | `fun setAdminPaymentNumber(number: String) {` |
| 314 | `fun checkAppUpdate(manual: Boolean = false) {` |
| 354 | `fun showBannerToast(msg: String) {` |
| 358 | `fun clearUpdateCheckMessage() {` |
| 362 | `fun startMandatoryUpdate() {` |
| 369 | `fun markAppTourSeen(seen: Boolean = true) {` |
| 373 | `fun setActiveMonthKey(monthKey: String) {` |
| 378 | `fun triggerManualSync() {` |
| 382 | `fun triggerManualRefresh() {` |
| 396 | `fun observeAllMesses(): Flow<List<Mess>> = messRepository.observeAllMesses()` |
| 398 | `fun switchMess(messId: String) {` |
| 403 | `fun renameMess(newName: String) {` |
| 411 | `fun leaveCurrentMess() {` |
| 418 | `fun deleteCurrentMess() {` |
| 425 | `fun signOut() {` |
| 433 | `override fun onCleared() {` |

## `app/src/main/java/com/messmate/ai/util/CsvExporter.kt`

| Line | Declaration |
|---:|---|
| 16 | `class CsvExporter @Inject constructor(` |
| 19 | `suspend fun exportBillsCsv(` |
| 44 | `suspend fun exportMarketCsv(` |
| 65 | `suspend fun exportPaymentsCsv(` |
| 84 | `suspend fun exportAttendanceCsv(` |
| 103 | `fun shareCsvUri(activityContext: Context, uri: Uri, title: String) {` |
| 113 | `private fun writeCsvFile(filename: String, lines: List<String>): Uri {` |
| 120 | `private fun escapeCsv(value: String): String {` |

## `app/src/main/java/com/messmate/ai/util/ImageHelper.kt`

| Line | Declaration |
|---:|---|
| 12 | `object ImageHelper {` |
| 17 | `suspend fun saveProfilePhotoLocally(` |

## `app/src/main/java/com/messmate/ai/util/NetworkUtils.kt`

| Line | Declaration |
|---:|---|
| 13 | `object NetworkUtils {` |
| 14 | `fun isOnline(context: Context): Boolean {` |
| 26 | `fun isNetworkException(throwable: Throwable): Boolean {` |
| 46 | `fun offlineActionMessage(isBangla: Boolean): String = if (isBangla) {` |
| 52 | `fun offlineLoginMessage(isBangla: Boolean): String = if (isBangla) {` |
| 59 | `object OfflineNoticeBus {` |
| 69 | `fun init(context: Context) {` |
| 73 | `fun isOnline(): Boolean {` |
| 78 | `fun requireOnline(): Boolean {` |
| 84 | `fun notifyOffline() {` |
| 88 | `fun clear() {` |

## `app/src/main/java/com/messmate/ai/util/NotificationHelper.kt`

| Line | Declaration |
|---:|---|
| 27 | `class NotificationHelper @Inject constructor(` |
| 41 | `fun ensureChannels() {` |
| 82 | `private fun launchAppPendingIntent(): PendingIntent {` |
| 94 | `fun buildLiveSyncNotification(): Notification {` |
| 113 | `private fun shouldShowDeduped(key: String, windowMs: Long = 10 * 60_000L): Boolean {` |
| 129 | `fun showChatNotification(` |
| 187 | `fun showNotification(` |

## `app/src/test/java/com/messmate/ai/AccountingEngineTest.kt`

| Line | Declaration |
|---:|---|
| 10 | `class AccountingEngineTest {` |
| 16 | `private fun member(uid: String, name: String, status: MembershipStatus = MembershipStatus.ACTIVE) = Member(` |

## `app/src/test/java/com/messmate/ai/OfflineBanglaCommandParserTest.kt`

| Line | Declaration |
|---:|---|
| 12 | `class OfflineBanglaCommandParserTest {` |

## `app/src/test/java/com/messmate/ai/RoleManagerTest.kt`

| Line | Declaration |
|---:|---|
| 9 | `class RoleManagerTest {` |

## `flutter_app/lib/main.dart`

| Line | Declaration |
|---:|---|
| 30 | `class MessMateFlutterApp extends StatefulWidget {` |
| 37 | `class _MessMateFlutterAppState extends State<MessMateFlutterApp> {` |
| 70 | `class _RootRouter extends StatelessWidget {` |

## `flutter_app/lib/screens/auth_screen.dart`

| Line | Declaration |
|---:|---|
| 5 | `class AuthAndOnboardingScreen extends StatefulWidget {` |
| 13 | `class _AuthAndOnboardingScreenState extends State<AuthAndOnboardingScreen> {` |

## `flutter_app/lib/screens/bills_messages_ai_tabs.dart`

| Line | Declaration |
|---:|---|
| 7 | `class BillsTab extends StatelessWidget {` |
| 321 | `class MessagesTab extends StatefulWidget {` |
| 329 | `class _MessagesTabState extends State<MessagesTab> {` |
| 468 | `class BanglaAiScreen extends StatefulWidget {` |
| 476 | `class _BanglaAiScreenState extends State<BanglaAiScreen> {` |
| 736 | `class SettingsPopupContent extends StatelessWidget {` |

## `flutter_app/lib/screens/dashboard_tab.dart`

| Line | Declaration |
|---:|---|
| 6 | `class DashboardTab extends StatelessWidget {` |
| 295 | `class _ShortcutTile extends StatelessWidget {` |
| 319 | `class _MetricCard extends StatelessWidget {` |

## `flutter_app/lib/screens/home_shell.dart`

| Line | Declaration |
|---:|---|
| 10 | `class HomeShellScreen extends StatefulWidget {` |
| 18 | `class _HomeShellScreenState extends State<HomeShellScreen> {` |

## `flutter_app/lib/screens/meals_market_tabs.dart`

| Line | Declaration |
|---:|---|
| 5 | `class MealsTab extends StatefulWidget {` |
| 13 | `class _MealsTabState extends State<MealsTab> {` |
| 243 | `class _MealChip extends StatelessWidget {` |
| 267 | `class MarketTab extends StatelessWidget {` |

## `flutter_app/lib/state/mess_controller.dart`

| Line | Declaration |
|---:|---|
| 14 | `class AiChatMessage {` |
| 21 | `class PendingAiTool {` |
| 28 | `class MemberBillRow {` |
| 58 | `class MessController extends ChangeNotifier {` |

## `flutter_app/lib/theme/liquid_glass_theme.dart`

| Line | Declaration |
|---:|---|
| 4 | `class LiquidGlassColors {` |
| 28 | `class LiquidGlassTheme {` |
| 76 | `class AnimatedCardRegistry extends InheritedWidget {` |
| 88 | `class LiquidGlassScaffold extends StatelessWidget {` |
| 165 | `class LiquidGlassLogoBadge extends StatelessWidget {` |
| 195 | `class LiquidGlassCard extends StatefulWidget {` |
| 219 | `class _LiquidGlassCardState extends State<LiquidGlassCard> with SingleTickerProviderStateMixin {` |

