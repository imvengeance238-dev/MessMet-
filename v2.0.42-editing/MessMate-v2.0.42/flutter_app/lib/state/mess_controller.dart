import 'dart:convert';
import 'dart:math';
import 'package:flutter/material.dart';
import 'package:google_sign_in/google_sign_in.dart';
import 'package:http/http.dart' as http;
import 'package:intl/intl.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

const String kAiWorkerUrl = 'https://messmate-ai-worker.imvengeance238.workers.dev/chat';
const String kAiWorkerSecret = 'imvengeance238.messmate.bangla-ai';
const String kGoogleWebClientId = '602526776557-b78esrd9agge15iti6l9ju3k9q8k7ju0.apps.googleusercontent.com';

class AiChatMessage {
  final String id;
  final bool isUser;
  final String text;
  AiChatMessage({required this.id, required this.isUser, required this.text});
}

class PendingAiTool {
  final String tool;
  final Map<String, dynamic> args;
  final String confirmText;
  PendingAiTool({required this.tool, required this.args, required this.confirmText});
}

class MemberBillRow {
  final String uid;
  final String fullName;
  final double weightedMeals;
  final double mealCost;
  final double gasCharge;
  final double rentCharge;
  final double otherShare;
  final double totalCharge;
  final double marketCredit;
  final double paidCash;
  final double totalCredited;
  final double balance; // positive = advance, negative = due

  MemberBillRow({
    required this.uid,
    required this.fullName,
    required this.weightedMeals,
    required this.mealCost,
    required this.gasCharge,
    required this.rentCharge,
    required this.otherShare,
    required this.totalCharge,
    required this.marketCredit,
    required this.paidCash,
    required this.totalCredited,
    required this.balance,
  });
}

class MessController extends ChangeNotifier {
  final SupabaseClient _sb = Supabase.instance.client;

  bool bootstrapping = true;
  bool busy = false;
  bool syncing = false;
  String? toastMessage;

  ThemeMode themeMode = ThemeMode.dark;
  String lang = 'bn';
  int cutoffHour = 10;
  String adminPayNumber = '';

  User? authUser;
  Map<String, dynamic>? userProfile;
  Map<String, dynamic>? mess;
  List<Map<String, dynamic>> members = [];
  List<Map<String, dynamic>> attendance = [];
  List<Map<String, dynamic>> marketPurchases = [];
  double gasCharge = 500.0;
  Map<String, double> rents = {};
  List<Map<String, dynamic>> otherExpenses = [];
  List<Map<String, dynamic>> payments = [];
  Map<String, Map<String, dynamic>> closedSnapshots = {};
  List<Map<String, dynamic>> mealRequests = [];
  List<Map<String, dynamic>> messages = [];

  late String monthKey;
  late String selectedDate;
  String? selectedChatMemberUid;

  // Bangla AI state
  String aiSessionId = DateTime.now().millisecondsSinceEpoch.toString();
  final List<AiChatMessage> aiMessages = [];
  final List<Map<String, String>> aiApiHistory = [];
  PendingAiTool? aiPendingTool;
  bool aiLoading = false;
  String? aiError;

  MessController() {
    final now = DateTime.now();
    monthKey = DateFormat('yyyy-MM').format(now);
    selectedDate = DateFormat('yyyy-MM-dd').format(now);
  }

  String get todayIso => DateFormat('yyyy-MM-dd').format(DateTime.now());
  String get currentMonthKey => DateFormat('yyyy-MM').format(DateTime.now());
  String get myUid => authUser?.id ?? '';
  bool get isLoggedIn => authUser != null;
  bool get needsProfile => isLoggedIn && (userProfile == null || (userProfile!['full_name'] ?? '').toString().trim().isEmpty);
  bool get needsWorkspace => isLoggedIn && !needsProfile && mess == null;
  bool get isAdmin => mess != null && mess!['current_admin_uid'] == myUid;
  bool get isMonthClosed => closedSnapshots.containsKey(monthKey);

  void showToast(String msg) {
    toastMessage = msg;
    notifyListeners();
    Future.delayed(const Duration(seconds: 3), () {
      if (toastMessage == msg) {
        toastMessage = null;
        notifyListeners();
      }
    });
  }

  Future<void> _loadPrefs() async {
    final sp = await SharedPreferences.getInstance();
    final t = sp.getString('mm_theme') ?? 'DARK';
    themeMode = t == 'LIGHT' ? ThemeMode.light : (t == 'SYSTEM' ? ThemeMode.system : ThemeMode.dark);
    lang = sp.getString('mm_lang') ?? 'bn';
    cutoffHour = sp.getInt('mm_cutoff') ?? 10;
    adminPayNumber = sp.getString('mm_admin_pay') ?? '';
  }

  Future<void> setTheme(String mode) async {
    final normalized = mode.trim().toUpperCase();
    final sp = await SharedPreferences.getInstance();
    await sp.setString('mm_theme', normalized);
    themeMode = normalized == 'LIGHT' ? ThemeMode.light : (normalized == 'SYSTEM' ? ThemeMode.system : ThemeMode.dark);
    notifyListeners();
  }

  Future<void> setLang(String newLang) async {
    final sp = await SharedPreferences.getInstance();
    await sp.setString('mm_lang', newLang);
    lang = newLang;
    notifyListeners();
  }

  Future<void> bootstrap() async {
    bootstrapping = true;
    notifyListeners();
    await _loadPrefs();
    try {
      final session = _sb.auth.currentSession;
      authUser = session?.user;
      if (authUser != null) {
        await _loadUserAndMess();
      }
    } catch (_) {}
    bootstrapping = false;
    notifyListeners();
  }

  Future<void> _loadUserAndMess({bool awaitData = true}) async {
    if (authUser == null) return;
    final users = await _sb
        .from('users')
        .select()
        .eq('uid', authUser!.id)
        .limit(1)
        .timeout(const Duration(seconds: 12));
    if (users.isNotEmpty) {
      userProfile = Map<String, dynamic>.from(users.first);
    } else {
      userProfile = null;
    }
    final memRows = await _sb
        .from('members')
        .select()
        .eq('uid', authUser!.id)
        .eq('status', 'ACTIVE')
        .limit(1)
        .timeout(const Duration(seconds: 12));
    if (memRows.isNotEmpty) {
      final messId = memRows.first['mess_id'];
      final messRows = await _sb
          .from('messes')
          .select()
          .eq('id', messId)
          .limit(1)
          .timeout(const Duration(seconds: 12));
      if (messRows.isNotEmpty) {
        mess = Map<String, dynamic>.from(messRows.first);
        if (awaitData) {
          await loadMessData();
        } else {
          // Enter HomeShell immediately and sync tables in background
          Future.microtask(() => loadMessData());
        }
      }
    } else {
      mess = null;
    }
  }

  Future<void> loadMessData() async {
    if (mess == null) return;
    syncing = true;
    notifyListeners();
    final messId = mess!['id'];
    try {
      final results = await Future.wait([
        _sb.from('members').select().eq('mess_id', messId).eq('status', 'ACTIVE'),
        _sb.from('attendance').select().eq('mess_id', messId),
        _sb.from('market_purchases').select().eq('mess_id', messId).order('purchase_date_iso', ascending: false),
        _sb.from('gas_configs').select().eq('mess_id', messId),
        _sb.from('rent_configs').select().eq('mess_id', messId),
        _sb.from('expenses').select().eq('mess_id', messId).order('date_iso', ascending: false),
        _sb.from('payments').select().eq('mess_id', messId).order('payment_date_iso', ascending: false),
        _sb.from('monthly_snapshots').select().eq('mess_id', messId),
        _sb.from('meal_requests').select().eq('mess_id', messId).order('created_at', ascending: false),
        _sb.from('messages').select().eq('mess_id', messId).order('sent_at', ascending: true),
      ]).timeout(const Duration(seconds: 15));

      members = List<Map<String, dynamic>>.from(results[0] as List);
      members.sort((a, b) {
        final c = (a['full_name'] ?? '').toString().toLowerCase().compareTo((b['full_name'] ?? '').toString().toLowerCase());
        if (c != 0) return c;
        return (a['uid'] ?? '').toString().compareTo((b['uid'] ?? '').toString());
      });
      attendance = List<Map<String, dynamic>>.from(results[1] as List);
      marketPurchases = List<Map<String, dynamic>>.from(results[2] as List);

      final gasList = List<Map<String, dynamic>>.from(results[3] as List);
      final gRow = gasList.where((g) => g['month_key'] == monthKey).toList();
      gasCharge = gRow.isNotEmpty
          ? _num(gRow.first['gas_charge_per_member'] ?? gRow.first['total_gas_charge'], 500.0)
          : 500.0;

      rents = {};
      for (final r in List<Map<String, dynamic>>.from(results[4] as List)) {
        if (r['month_key'] == monthKey) {
          rents[r['member_uid'].toString()] = _num(r['rent_amount']);
        }
      }

      otherExpenses = List<Map<String, dynamic>>.from(results[5] as List);
      payments = List<Map<String, dynamic>>.from(results[6] as List);

      closedSnapshots = {};
      for (final s in List<Map<String, dynamic>>.from(results[7] as List)) {
        if (s['is_closed'] == true) {
          closedSnapshots[s['month_key'].toString()] = s;
        }
      }
      mealRequests = List<Map<String, dynamic>>.from(results[8] as List);
      messages = List<Map<String, dynamic>>.from(results[9] as List);

      if (selectedChatMemberUid == null && isAdmin) {
        final others = members.where((m) => m['uid'] != myUid).toList();
        if (others.isNotEmpty) selectedChatMemberUid = others.first['uid'].toString();
      }
    } catch (e) {
      showToast('সিঙ্ক করতে সমস্যা হয়েছে');
    } finally {
      syncing = false;
      notifyListeners();
    }
  }

  Future<void> signInEmail(String email, String password, bool isRegister) async {
    if (email.trim().isEmpty || password.isEmpty) {
      showToast('ইমেইল ও পাসওয়ার্ড লিখুন');
      return;
    }
    busy = true;
    notifyListeners();
    try {
      if (isRegister) {
        final res = await _sb.auth
            .signUp(email: email.trim(), password: password)
            .timeout(const Duration(seconds: 15));
        authUser = res.user;
        if (authUser == null) {
          showToast('ইমেইল ভেরিফিকেশন লিংক পাঠানো হয়েছে');
        }
      } else {
        final res = await _sb.auth
            .signInWithPassword(email: email.trim(), password: password)
            .timeout(const Duration(seconds: 15));
        authUser = res.user;
      }
      if (authUser != null) await _loadUserAndMess(awaitData: false);
    } on AuthException catch (e) {
      showToast(e.message);
    } catch (e) {
      showToast('লগইন ব্যর্থ হয়েছে: $e');
    } finally {
      busy = false;
      notifyListeners();
    }
  }

  Future<void> signInWithGoogle() async {
    busy = true;
    notifyListeners();
    try {
      final gsi = GoogleSignIn(
        serverClientId: kGoogleWebClientId,
        scopes: const ['email', 'profile'],
      );
      final account = await gsi.signIn().timeout(const Duration(seconds: 30));
      if (account == null) {
        busy = false;
        notifyListeners();
        return;
      }
      final gAuth = await account.authentication.timeout(const Duration(seconds: 15));
      final idToken = gAuth.idToken;
      if (idToken == null) throw Exception('Google ID token পাওয়া যায়নি');
      final res = await _sb.auth
          .signInWithIdToken(
            provider: OAuthProvider.google,
            idToken: idToken,
            accessToken: gAuth.accessToken,
          )
          .timeout(const Duration(seconds: 15));
      authUser = res.user;
      if (authUser != null) await _loadUserAndMess(awaitData: false);
    } on AuthException catch (e) {
      showToast(e.message);
    } catch (e) {
      showToast('Google Sign-In ব্যর্থ হয়েছে: $e');
    } finally {
      busy = false;
      notifyListeners();
    }
  }

  Future<void> saveProfile(String fullName, String phone) async {
    if (authUser == null) return;
    busy = true;
    notifyListeners();
    try {
      final payload = {
        'uid': authUser!.id,
        'full_name': fullName.trim(),
        'email': authUser!.email ?? '',
        'phone_number': phone.trim(),
      };
      await _sb.from('users').upsert(payload);
      await _loadUserAndMess();
    } catch (e) {
      showToast('প্রোফাইল সেভ করা যায়নি');
    } finally {
      busy = false;
      notifyListeners();
    }
  }

  Future<void> createMess(String messName) async {
    if (authUser == null || userProfile == null) return;
    busy = true;
    notifyListeners();
    try {
      final code = _randomInviteCode();
      final messId = 'mess_${DateTime.now().millisecondsSinceEpoch}';
      await _sb.from('messes').insert({
        'id': messId,
        'name': messName.trim(),
        'current_admin_uid': myUid,
        'invite_code': code,
      });
      await _sb.from('members').insert({
        'id': '${messId}_$myUid',
        'mess_id': messId,
        'uid': myUid,
        'full_name': userProfile!['full_name'],
        'email': userProfile!['email'] ?? authUser!.email ?? '',
        'phone_number': userProfile!['phone_number'] ?? '',
        'photo_url': userProfile!['photo_url'],
        'role': 'ADMIN',
        'status': 'ACTIVE',
      });
      await _loadUserAndMess();
    } catch (e) {
      showToast('মেস তৈরি করা যায়নি');
    } finally {
      busy = false;
      notifyListeners();
    }
  }

  Future<void> joinMess(String inviteCode) async {
    if (authUser == null || userProfile == null) return;
    busy = true;
    notifyListeners();
    try {
      final found = await _sb.from('messes').select().eq('invite_code', inviteCode.trim().toUpperCase()).limit(1);
      if (found.isEmpty) {
        showToast('ভুল ইনভাইট কোড');
        busy = false;
        notifyListeners();
        return;
      }
      final messId = found.first['id'];
      await _sb.from('members').upsert({
        'id': '${messId}_$myUid',
        'mess_id': messId,
        'uid': myUid,
        'full_name': userProfile!['full_name'],
        'email': userProfile!['email'] ?? authUser!.email ?? '',
        'phone_number': userProfile!['phone_number'] ?? '',
        'photo_url': userProfile!['photo_url'],
        'role': 'MEMBER',
        'status': 'ACTIVE',
      });
      await _loadUserAndMess();
    } catch (e) {
      showToast('মেসে জয়েন করা যায়নি');
    } finally {
      busy = false;
      notifyListeners();
    }
  }

  Future<void> signOut() async {
    await _sb.auth.signOut();
    authUser = null;
    userProfile = null;
    mess = null;
    members = [];
    attendance = [];
    marketPurchases = [];
    payments = [];
    messages = [];
    mealRequests = [];
    aiMessages.clear();
    aiApiHistory.clear();
    notifyListeners();
  }

  void shiftMonth(int delta) {
    final parts = monthKey.split('-');
    final y = int.parse(parts[0]);
    final m = int.parse(parts[1]);
    final dt = DateTime(y, m + delta, 1);
    final nextKey = DateFormat('yyyy-MM').format(dt);
    if (nextKey.compareTo(currentMonthKey) > 0) return;
    monthKey = nextKey;
    loadMessData();
  }

  void shiftDate(int delta) {
    final dt = DateTime.parse(selectedDate).add(Duration(days: delta));
    final nextIso = DateFormat('yyyy-MM-dd').format(dt);
    if (nextIso.compareTo(todayIso) > 0) return;
    selectedDate = nextIso;
    notifyListeners();
  }

  static double _num(dynamic v, [double fallback = 0.0]) {
    if (v == null) return fallback;
    if (v is num) return v.toDouble();
    return double.tryParse(v.toString()) ?? fallback;
  }

  double mealWeight(String period) => period == 'LUNCH' ? 1.0 : 0.5;

  // Accounting Summary
  Map<String, dynamic> computeSummary() {
    final mPurchases = marketPurchases.where((p) => p['month_key'] == monthKey).toList();
    final totalMarket = mPurchases.fold<double>(0.0, (s, p) => s + _num(p['total_price']));
    final mAtt = attendance.where((a) => (a['date_iso'] ?? '').toString().startsWith(monthKey) && a['status'] == 'PRESENT').toList();
    final totalMeals = mAtt.fold<double>(0.0, (s, a) => s + mealWeight((a['meal_period'] ?? '').toString()));
    final mealRate = totalMeals > 0 ? totalMarket / totalMeals : 0.0;

    final mCount = max(1, members.length);
    final gasPerMember = gasCharge;
    final mExpenses = otherExpenses.where((e) => (e['date_iso'] ?? '').toString().startsWith(monthKey)).toList();
    final mPayments = payments.where((p) => p['month_key'] == monthKey).toList();

    final rows = <MemberBillRow>[];
    double totalPaymentsAll = 0.0;
    for (final mem in members) {
      final uid = mem['uid'].toString();
      final memMeals = mAtt.where((a) => a['member_uid'] == uid).fold<double>(0.0, (s, a) => s + mealWeight((a['meal_period'] ?? '').toString()));
      final mealCost = memMeals * mealRate;
      final rent = rents[uid] ?? 0.0;
      double otherShare = 0.0;
      for (final ex in mExpenses) {
        final amt = _num(ex['amount']);
        final method = (ex['sharing_method'] ?? 'EQUAL').toString().toUpperCase();
        final assigned = List<String>.from(ex['assigned_member_uids'] ?? const []);
        if (method == 'INDIVIDUAL') {
          if (assigned.contains(uid)) otherShare += amt;
        } else if (method == 'CUSTOM') {
          final custom = ex['custom_shares'];
          if (custom is Map && custom.containsKey(uid)) {
            otherShare += _num(custom[uid]);
          }
        } else {
          if (assigned.isEmpty) {
            otherShare += amt / mCount;
          } else if (assigned.contains(uid)) {
            otherShare += amt / assigned.length;
          }
        }
      }
      final marketCredit = mPurchases.where((p) => p['paid_by_uid'] == uid).fold<double>(0.0, (s, p) => s + _num(p['total_price']));
      final paidCash = mPayments.where((p) => p['member_uid'] == uid).fold<double>(0.0, (s, p) => s + _num(p['amount']));
      totalPaymentsAll += paidCash;
      final totalCharge = mealCost + gasPerMember + rent + otherShare;
      final totalCredited = paidCash + marketCredit;
      rows.add(MemberBillRow(
        uid: uid,
        fullName: (mem['full_name'] ?? 'Member').toString(),
        weightedMeals: memMeals,
        mealCost: mealCost,
        gasCharge: gasPerMember,
        rentCharge: rent,
        otherShare: otherShare,
        totalCharge: totalCharge,
        marketCredit: marketCredit,
        paidCash: paidCash,
        totalCredited: totalCredited,
        balance: totalCredited - totalCharge,
      ));
    }

    final todayMeals = mAtt.where((a) => a['date_iso'] == todayIso).fold<double>(0.0, (s, a) => s + mealWeight((a['meal_period'] ?? '').toString()));
    final totalOther = mExpenses.fold<double>(0.0, (s, e) => s + _num(e['amount']));
    return {
      'totalMarket': totalMarket,
      'totalMeals': totalMeals,
      'todayMeals': todayMeals,
      'mealRate': mealRate,
      'totalPayments': totalPaymentsAll,
      'totalOther': totalOther,
      'rows': rows,
    };
  }

  Map<String, String> bazarRoster() {
    if (members.isEmpty) return {'todayName': '-', 'todayUid': '', 'tomorrowName': '-'};
    final now = DateTime.now();
    final dayOfYear = int.parse(DateFormat('D').format(now));
    final todayIdx = dayOfYear % members.length;
    final tomIdx = (dayOfYear + 1) % members.length;
    return {
      'todayName': (members[todayIdx]['full_name'] ?? '').toString(),
      'todayUid': (members[todayIdx]['uid'] ?? '').toString(),
      'tomorrowName': (members[tomIdx]['full_name'] ?? '').toString(),
    };
  }

  // Operations
  Future<void> toggleAttendance(String memberUid, String period, String status) async {
    if (!isAdmin || mess == null) return;
    final id = '${mess!['id']}_${memberUid}_${selectedDate}_$period';
    await _sb.from('attendance').upsert({
      'id': id,
      'mess_id': mess!['id'],
      'member_uid': memberUid,
      'date_iso': selectedDate,
      'meal_period': period,
      'status': status,
      'updated_by_uid': myUid,
    });
    await loadMessData();
  }

  Future<void> setAllMealsForDate(String status) async {
    if (!isAdmin || mess == null) return;
    final batch = <Map<String, dynamic>>[];
    for (final m in members) {
      for (final p in const ['BREAKFAST', 'LUNCH', 'DINNER']) {
        batch.add({
          'id': '${mess!['id']}_${m['uid']}_${selectedDate}_$p',
          'mess_id': mess!['id'],
          'member_uid': m['uid'],
          'date_iso': selectedDate,
          'meal_period': p,
          'status': status,
          'updated_by_uid': myUid,
        });
      }
    }
    if (batch.isNotEmpty) {
      await _sb.from('attendance').upsert(batch);
      await loadMessData();
    }
  }

  String _newId(String prefix) {
    return '${prefix}_${DateTime.now().microsecondsSinceEpoch}_${Random().nextInt(99999)}';
  }

  Future<void> submitMealRequest(String dateIso, String period, String reason) async {
    if (mess == null || isAdmin) return;
    await _sb.from('meal_requests').insert({
      'id': _newId('req'),
      'mess_id': mess!['id'],
      'member_uid': myUid,
      'member_name': userProfile?['full_name'] ?? 'Member',
      'date_iso': dateIso,
      'meal_period': period,
      'reason': reason.trim(),
      'status': 'PENDING',
    });
    showToast('মিল রিকোয়েস্ট পাঠানো হয়েছে');
    await loadMessData();
  }

  Future<void> reviewMealRequest(Map<String, dynamic> req, String decision) async {
    if (!isAdmin || mess == null) return;
    await _sb.from('meal_requests').update({'status': decision, 'reviewed_by_uid': myUid}).eq('id', req['id']);
    if (decision == 'APPROVED') {
      final id = '${mess!['id']}_${req['member_uid']}_${req['date_iso']}_${req['meal_period']}';
      await _sb.from('attendance').upsert({
        'id': id,
        'mess_id': mess!['id'],
        'member_uid': req['member_uid'],
        'date_iso': req['date_iso'],
        'meal_period': req['meal_period'],
        'status': 'ABSENT',
        'updated_by_uid': myUid,
      });
    }
    await loadMessData();
  }

  Future<void> addMarketPurchase(String itemName, double qty, String unit, double unitPrice, String paidByUid, String dateIso) async {
    if (mess == null) return;
    final total = double.parse((qty * unitPrice).toStringAsFixed(2));
    await _sb.from('market_purchases').insert({
      'id': _newId('mkt'),
      'mess_id': mess!['id'],
      'month_key': dateIso.substring(0, 7),
      'purchase_date_iso': dateIso,
      'item_name': itemName.trim(),
      'quantity': qty,
      'unit': unit,
      'unit_price': unitPrice,
      'total_price': total,
      'paid_by_uid': paidByUid,
      'created_by_uid': myUid,
    });
    showToast('বাজার যোগ করা হয়েছে');
    await loadMessData();
  }

  Future<void> deleteMarketPurchase(dynamic id) async {
    if (!isAdmin) return;
    await _sb.from('market_purchases').delete().eq('id', id);
    await loadMessData();
  }

  Future<void> addPayment(String memberUid, double amount, String method) async {
    if (!isAdmin || mess == null) return;
    await _sb.from('payments').insert({
      'id': _newId('pay'),
      'mess_id': mess!['id'],
      'month_key': monthKey,
      'member_uid': memberUid,
      'amount': amount,
      'payment_date_iso': todayIso,
      'payment_method': method,
      'recorded_by_uid': myUid,
    });
    showToast('পেমেন্ট রেকর্ড করা হয়েছে');
    await loadMessData();
  }

  Future<void> sendChatMessage(String targetMemberUid, String text) async {
    if (mess == null || text.trim().isEmpty) return;
    final convId = '${mess!['id']}_$targetMemberUid';
    final targetMember = members.where((m) => m['uid'] == targetMemberUid).firstOrNull;
    await _sb.from('conversations').upsert({
      'id': convId,
      'mess_id': mess!['id'],
      'member_uid': targetMemberUid,
      'member_name': (targetMember?['full_name'] ?? userProfile?['full_name'] ?? 'Member').toString(),
      'last_message_text': text.trim(),
    });
    await _sb.from('messages').insert({
      'id': _newId('msg'),
      'mess_id': mess!['id'],
      'conversation_id': convId,
      'sender_uid': myUid,
      'sender_name': userProfile?['full_name'] ?? 'User',
      'sender_role': isAdmin ? 'ADMIN' : 'MEMBER',
      'text': text.trim(),
      'is_read': false,
    });
    await loadMessData();
  }

  Future<void> sendBazarReminder(String targetUid, String targetName) async {
    if (mess == null || targetUid == myUid) return;
    await sendChatMessage(targetUid, 'আজ আপনার বাজারের পালা ($targetName)');
    showToast('$targetName-কে রিমাইন্ডার পাঠানো হয়েছে');
  }

  // Bangla AI Chat
  void resetAiChat() {
    aiSessionId = DateTime.now().millisecondsSinceEpoch.toString();
    aiMessages.clear();
    aiApiHistory.clear();
    aiPendingTool = null;
    aiError = null;
    notifyListeners();
  }

  Future<void> sendAiMessage(String text) async {
    final clean = text.trim();
    if (clean.isEmpty || aiLoading) return;
    aiMessages.add(AiChatMessage(id: '${DateTime.now().microsecondsSinceEpoch}', isUser: true, text: clean));
    aiApiHistory.add({'role': 'user', 'content': clean});
    aiLoading = true;
    aiError = null;
    aiPendingTool = null;
    notifyListeners();
    await _callAiWorker(0);
  }

  Future<void> confirmPendingAiTool() async {
    final pending = aiPendingTool;
    if (pending == null) return;
    aiPendingTool = null;
    aiLoading = true;
    notifyListeners();
    final res = await _executeAiTool(pending.tool, pending.args);
    aiApiHistory.add({'role': 'user', 'content': res});
    await _callAiWorker(0);
  }

  Future<void> cancelPendingAiTool() async {
    final pending = aiPendingTool;
    if (pending == null) return;
    aiPendingTool = null;
    aiLoading = true;
    notifyListeners();
    aiApiHistory.add({'role': 'user', 'content': '[TOOL_RESULT tool="${pending.tool}" status="cancelled"] User cancelled.'});
    await _callAiWorker(0);
  }

  Future<void> _callAiWorker(int depth) async {
    try {
      final payload = {
        'messages': aiApiHistory,
        'context': {
          'userId': myUid,
          'userName': userProfile?['full_name'] ?? 'User',
          'role': isAdmin ? 'ADMIN' : 'MEMBER',
          'messId': mess?['id'] ?? '',
          'activeMonth': monthKey,
          'today': todayIso,
          'language': lang == 'bn' ? 'BANGLA' : 'ENGLISH',
          'sessionId': aiSessionId,
          'members': members.map((m) => {'id': m['uid'], 'name': m['full_name'], 'role': m['role'] ?? 'MEMBER'}).toList(),
        }
      };

      final res = await http
          .post(
            Uri.parse(kAiWorkerUrl),
            headers: {'Content-Type': 'application/json', 'X-MessMate-Secret': kAiWorkerSecret},
            body: jsonEncode(payload),
          )
          .timeout(const Duration(seconds: 75));

      final data = jsonDecode(res.body) as Map<String, dynamic>;
      if (res.statusCode < 200 || res.statusCode >= 300) {
        throw Exception(data['text'] ?? data['error'] ?? 'AI server error');
      }

      if (data['type'] == 'tool_call') {
        final tool = (data['tool'] ?? '').toString();
        final args = Map<String, dynamic>.from(data['args'] ?? {});
        if (tool == 'analyze_meals' && depth < 2) {
          final toolOut = await _executeAiTool(tool, args);
          aiApiHistory.add({'role': 'user', 'content': toolOut});
          await _callAiWorker(depth + 1);
          return;
        }
        if (depth >= 2) throw Exception('AI উত্তর তৈরি করতে বেশি সময় নিচ্ছে, আবার চেষ্টা করুন।');

        // Hard Admin-vs-Member barrier
        if (isAdmin && tool == 'send_meal_off_request') {
          final fromDate = (args['fromDate'] ?? args['date'] ?? todayIso).toString();
          final toDate = (args['toDate'] ?? fromDate).toString();
          final meals = args['meals'] ?? (args['meal'] != null ? [args['meal']] : ['LUNCH']);
          aiPendingTool = PendingAiTool(
            tool: 'set_meal',
            args: {
              'memberId': myUid,
              'date': fromDate,
              'fromDate': fromDate,
              'toDate': toDate,
              'meals': meals,
              'on': false,
              'status': 'OFF',
            },
            confirmText: 'আপনি মেস অ্যাডমিন—রিকোয়েস্ট না পাঠিয়ে সরাসরি আপনার মিল বন্ধ করতে নিশ্চিত করুন।',
          );
        } else {
          aiPendingTool = PendingAiTool(
            tool: tool,
            args: args,
            confirmText: (data['confirmText'] ?? 'নিশ্চিত করতে চান?').toString(),
          );
        }
        aiLoading = false;
      } else {
        final reply = (data['text'] ?? 'আমি ঠিক বুঝতে পারিনি।').toString();
        aiApiHistory.add({'role': 'assistant', 'content': reply});
        aiMessages.add(AiChatMessage(id: '${DateTime.now().microsecondsSinceEpoch}', isUser: false, text: reply));
        aiLoading = false;
      }
    } catch (e) {
      if (aiApiHistory.isNotEmpty && aiApiHistory.last['role'] == 'user') {
        aiApiHistory.removeLast();
      }
      aiLoading = false;
      aiError = e.toString().replaceFirst('Exception: ', '');
    }
    notifyListeners();
  }

  List<String> _parseMealPeriods(Map<String, dynamic> args) {
    final rawList = args['meals'] is List ? List.from(args['meals'] as List) : null;
    final out = <String>[];
    void addToken(dynamic token) {
      final up = (token ?? '').toString().trim().toUpperCase();
      if (up == 'ALL') {
        out.addAll(const ['BREAKFAST', 'LUNCH', 'DINNER']);
      } else if (up == 'BREAKFAST' || up == 'LUNCH' || up == 'DINNER') {
        out.add(up);
      }
    }

    if (rawList != null && rawList.isNotEmpty) {
      for (final item in rawList) {
        addToken(item);
      }
    } else if (args['meal'] != null) {
      addToken(args['meal']);
    }
    if (out.isEmpty) out.add('LUNCH');
    return out.toSet().toList();
  }

  List<String> _expandDateRange(String fromIso, String toIso) {
    final start = DateTime.tryParse(fromIso) ?? DateTime.now();
    final end = DateTime.tryParse(toIso) ?? start;
    final days = <String>[];
    var cur = DateTime(start.year, start.month, start.day);
    final last = DateTime(end.year, end.month, end.day);
    while (!cur.isAfter(last) && days.length < 14) {
      days.add(DateFormat('yyyy-MM-dd').format(cur));
      cur = cur.add(const Duration(days: 1));
    }
    return days;
  }

  Future<String> _executeAiTool(String tool, Map<String, dynamic> args) async {
    try {
      if (tool == 'add_bazar') {
        final date = (args['date'] ?? todayIso).toString();
        final paidBy = (args['paidBy'] ?? myUid).toString();
        final items = List<Map<String, dynamic>>.from(args['items'] ?? []);
        if (items.isEmpty) return '[TOOL_RESULT tool="add_bazar" status="error"] No items.';
        double total = 0;
        for (final it in items) {
          final q = _num(it['quantity'], 1);
          final p = _num(it['unitPrice'], 0);
          total += q * p;
          await _sb.from('market_purchases').insert({
            'id': _newId('mkt'),
            'mess_id': mess!['id'],
            'month_key': date.substring(0, 7),
            'purchase_date_iso': date,
            'item_name': (it['name'] ?? 'Bazar').toString(),
            'quantity': q,
            'unit': (it['unit'] ?? 'pc').toString(),
            'unit_price': p,
            'total_price': double.parse((q * p).toStringAsFixed(2)),
            'paid_by_uid': paidBy,
            'created_by_uid': myUid,
          });
        }
        await loadMessData();
        return '[TOOL_RESULT tool="add_bazar" status="success"] Saved ${items.length} item(s) totaling ৳${total.toStringAsFixed(2)}.';
      }
      if (tool == 'set_meal') {
        if (!isAdmin) return '[TOOL_RESULT tool="set_meal" status="error"] Only Mess Admin can toggle meals.';
        final mId = (args['memberId'] ?? myUid).toString();
        final fromStr = (args['fromDate'] ?? args['date'] ?? todayIso).toString();
        final toStr = (args['toDate'] ?? fromStr).toString();
        final bool isOn = args['on'] is bool
            ? (args['on'] as bool)
            : !const {'OFF', 'ABSENT'}.contains((args['status'] ?? 'ON').toString().trim().toUpperCase());
        final status = isOn ? 'PRESENT' : 'ABSENT';
        final meals = _parseMealPeriods(args);
        final dates = _expandDateRange(fromStr, toStr);
        final batch = <Map<String, dynamic>>[];
        for (final d in dates) {
          for (final p in meals) {
            batch.add({
              'id': '${mess!['id']}_${mId}_${d}_$p',
              'mess_id': mess!['id'],
              'member_uid': mId,
              'date_iso': d,
              'meal_period': p,
              'status': status,
              'updated_by_uid': myUid,
            });
          }
        }
        if (batch.isNotEmpty) {
          await _sb.from('attendance').upsert(batch);
          await loadMessData();
        }
        return '[TOOL_RESULT tool="set_meal" status="success"] Updated $meals ($fromStr to $toStr) to $status.';
      }
      if (tool == 'send_meal_off_request') {
        if (isAdmin) return '[TOOL_RESULT tool="send_meal_off_request" status="error"] You are Mess Admin; use set_meal directly.';
        final fromStr = (args['fromDate'] ?? args['date'] ?? todayIso).toString();
        final toStr = (args['toDate'] ?? fromStr).toString();
        final meals = _parseMealPeriods(args);
        final dates = _expandDateRange(fromStr, toStr);
        for (final d in dates) {
          for (final p in meals) {
            await _sb.from('meal_requests').insert({
              'id': _newId('req'),
              'mess_id': mess!['id'],
              'member_uid': myUid,
              'member_name': userProfile?['full_name'] ?? 'Member',
              'date_iso': d,
              'meal_period': p,
              'reason': (args['reason'] ?? 'Requested via Bangla AI').toString(),
              'status': 'PENDING',
            });
          }
        }
        await loadMessData();
        return '[TOOL_RESULT tool="send_meal_off_request" status="success"] Sent meal request for $fromStr to $toStr.';
      }
      if (tool == 'add_payment') {
        if (!isAdmin) return '[TOOL_RESULT tool="add_payment" status="error"] Only Mess Admin can record payments.';
        final mId = (args['memberId'] ?? '').toString();
        final amt = _num(args['amount'], 0);
        if (mId.isEmpty || amt <= 0) return '[TOOL_RESULT tool="add_payment" status="error"] Invalid member or amount.';
        await addPayment(mId, amt, (args['method'] ?? 'CASH').toString());
        return '[TOOL_RESULT tool="add_payment" status="success"] Recorded ৳${amt.toStringAsFixed(2)}.';
      }
      if (tool == 'change_setting') {
        final key = (args['key'] ?? '').toString();
        final val = (args['value'] ?? '').toString().toUpperCase();
        if (key == 'theme') await setTheme(val);
        if (key == 'language') await setLang(val == 'BANGLA' ? 'bn' : 'en');
        return '[TOOL_RESULT tool="change_setting" status="success"] Updated $key to $val.';
      }
      if (tool == 'analyze_meals') {
        final summary = computeSummary();
        final rows = summary['rows'] as List<MemberBillRow>;
        final totalMeals = _num(summary['totalMeals']);
        final totalMarket = _num(summary['totalMarket']);
        final rate = _num(summary['mealRate']);
        final targetUid = (args['memberId'] ?? '').toString();
        if (targetUid.isNotEmpty) {
          final r = rows.where((x) => x.uid == targetUid).toList();
          if (r.isNotEmpty) {
            final row = r.first;
            return '[TOOL_RESULT tool="analyze_meals" status="success"] ${row.fullName}: weightedMeals=${row.weightedMeals}, messTotalMeals=$totalMeals, messMarket=৳${totalMarket.toStringAsFixed(2)}, mealRate=৳${rate.toStringAsFixed(2)}, mealCost=৳${row.mealCost.toStringAsFixed(2)}, paid=৳${row.paidCash.toStringAsFixed(2)}, bazarCredit=৳${row.marketCredit.toStringAsFixed(2)}, balance=৳${row.balance.toStringAsFixed(2)}.';
          }
        }
        final b = rows.map((r) => '${r.fullName}: ${r.weightedMeals} meals (৳${r.balance.toStringAsFixed(0)})').join('; ');
        return '[TOOL_RESULT tool="analyze_meals" status="success"] Mess: totalMeals=$totalMeals, totalMarket=৳${totalMarket.toStringAsFixed(2)}, mealRate=৳${rate.toStringAsFixed(2)}. $b';
      }
      return '[TOOL_RESULT tool="$tool" status="error"] Unknown tool.';
    } catch (e) {
      return '[TOOL_RESULT tool="$tool" status="error"] $e';
    }
  }

  String _randomInviteCode() {
    const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    final r = Random();
    return List.generate(6, (_) => chars[r.nextInt(chars.length)]).join();
  }
}
