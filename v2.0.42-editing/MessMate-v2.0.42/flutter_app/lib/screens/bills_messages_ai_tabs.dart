import 'dart:ui';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../state/mess_controller.dart';
import '../theme/liquid_glass_theme.dart';

class BillsTab extends StatelessWidget {
  final MessController controller;
  const BillsTab({super.key, required this.controller});

  @override
  Widget build(BuildContext context) {
    final c = controller;
    final sum = c.computeSummary();
    final rows = List<MemberBillRow>.from(sum['rows'] as List);
    final totalMarket = (sum['totalMarket'] as double).toStringAsFixed(0);
    final mealRate = (sum['mealRate'] as double).toStringAsFixed(2);
    final totalPay = (sum['totalPayments'] as double).toStringAsFixed(0);
    final mPayments = c.payments.where((p) => p['month_key'] == c.monthKey).toList();

    return RefreshIndicator(
      color: LiquidGlassColors.accent,
      onRefresh: c.loadMessData,
      child: ListView(
        physics: const BouncingScrollPhysics(parent: AlwaysScrollableScrollPhysics()),
        padding: const EdgeInsets.fromLTRB(16, 8, 16, 110),
        children: [
          LiquidGlassCard(
            animateKey: 'bills_month',
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
            child: Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                IconButton(
                  onPressed: () => c.shiftMonth(-1),
                  icon: const Icon(Icons.chevron_left_rounded),
                ),
                Column(
                  children: [
                    Text(c.monthKey, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w700)),
                    Text(
                      c.isMonthClosed ? 'ক্লোজড মাস' : 'চলতি হিসাব',
                      style: TextStyle(
                        fontSize: 11,
                        fontWeight: FontWeight.w600,
                        color: c.isMonthClosed ? Colors.amberAccent : LiquidGlassColors.accent,
                      ),
                    ),
                  ],
                ),
                IconButton(
                  onPressed: c.monthKey == c.currentMonthKey ? null : () => c.shiftMonth(1),
                  icon: const Icon(Icons.chevron_right_rounded),
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          Row(
            children: [
              Expanded(
                child: LiquidGlassCard(
                  animateKey: 'bills_kpi_1',
                  padding: const EdgeInsets.all(14),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('মোট বাজার', style: TextStyle(fontSize: 12, color: Colors.white.withOpacity(0.65))),
                      const SizedBox(height: 4),
                      Text('৳$totalMarket', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w800)),
                    ],
                  ),
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: LiquidGlassCard(
                  animateKey: 'bills_kpi_2',
                  padding: const EdgeInsets.all(14),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('মিল রেট', style: TextStyle(fontSize: 12, color: Colors.white.withOpacity(0.65))),
                      const SizedBox(height: 4),
                      Text('৳$mealRate', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w800, color: LiquidGlassColors.accent)),
                    ],
                  ),
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: LiquidGlassCard(
                  animateKey: 'bills_kpi_3',
                  padding: const EdgeInsets.all(14),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('নগদ জমা', style: TextStyle(fontSize: 12, color: Colors.white.withOpacity(0.65))),
                      const SizedBox(height: 4),
                      Text('৳$totalPay', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w800)),
                    ],
                  ),
                ),
              ),
            ],
          ),
          if (c.isAdmin) ...[
            const SizedBox(height: 12),
            Hero(
              tag: 'add_payment_morph',
              child: LiquidGlassCard(
                animateKey: 'bills_add_pay_btn',
                elevated: true,
                onTap: () => _openAddPaymentPopup(context),
                padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
                child: const Row(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    Icon(Icons.add_card_rounded, color: LiquidGlassColors.accent, size: 20),
                    SizedBox(width: 8),
                    Text('সদস্যের জমা যোগ করুন', style: TextStyle(fontSize: 14, fontWeight: FontWeight.w700)),
                  ],
                ),
              ),
            ),
          ],
          const SizedBox(height: 16),
          const Text('সদস্যভিত্তিক বিল', style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
          const SizedBox(height: 8),
          if (rows.isEmpty)
            const LiquidGlassCard(
              animateKey: 'bills_empty',
              child: Center(child: Text('কোনো সদস্যের হিসাব পাওয়া যায়নি')),
            )
          else
            ...rows.map((r) {
              final isAdv = r.balance >= 0;
              final balColor = isAdv ? LiquidGlassColors.accent : LiquidGlassColors.negative;
              final balPrefix = isAdv ? '+' : '-';
              return Padding(
                padding: const EdgeInsets.only(bottom: 10),
                child: LiquidGlassCard(
                  animateKey: 'bill_row_${r.uid}',
                  padding: const EdgeInsets.all(14),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        children: [
                          Expanded(
                            child: Text(r.fullName, style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
                          ),
                          Container(
                            padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                            decoration: BoxDecoration(
                              borderRadius: BorderRadius.circular(50),
                              color: balColor.withOpacity(0.16),
                              border: Border.all(color: balColor.withOpacity(0.35)),
                            ),
                            child: Text(
                              '$balPrefix৳${r.balance.abs().toStringAsFixed(0)} ${isAdv ? 'জমা' : 'বাকি'}',
                              style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: balColor),
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 10),
                      Wrap(
                        spacing: 14,
                        runSpacing: 6,
                        children: [
                          _billStat('মিল', r.weightedMeals.toStringAsFixed(1)),
                          _billStat('মিল খরচ', '৳${r.mealCost.toStringAsFixed(0)}'),
                          _billStat('গ্যাস', '৳${r.gasCharge.toStringAsFixed(0)}'),
                          if (r.rentCharge > 0) _billStat('ভাড়া', '৳${r.rentCharge.toStringAsFixed(0)}'),
                          if (r.otherShare > 0) _billStat('অন্যান্য', '৳${r.otherShare.toStringAsFixed(0)}'),
                          _billStat('মোট বিল', '৳${r.totalCharge.toStringAsFixed(0)}'),
                          _billStat('বাজার ক্রেডিট', '৳${r.marketCredit.toStringAsFixed(0)}'),
                          _billStat('নগদ জমা', '৳${r.paidCash.toStringAsFixed(0)}'),
                        ],
                      ),
                    ],
                  ),
                ),
              );
            }),
          const SizedBox(height: 14),
          const Text('জমার ইতিহাস', style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
          const SizedBox(height: 8),
          if (mPayments.isEmpty)
            const LiquidGlassCard(
              animateKey: 'payments_empty',
              child: Center(child: Text('এই মাসে কোনো জমা এন্ট্রি নেই')),
            )
          else
            ...mPayments.map((p) {
              final memName = c.members.firstWhere(
                (m) => m['uid'] == p['member_uid'],
                orElse: () => {'full_name': 'Member'},
              )['full_name'];
              return Padding(
                padding: const EdgeInsets.only(bottom: 8),
                child: LiquidGlassCard(
                  animateKey: 'pay_${p['id']}',
                  padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
                  child: Row(
                    children: [
                      const Icon(Icons.payments_outlined, color: LiquidGlassColors.accent, size: 20),
                      const SizedBox(width: 10),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(memName.toString(), style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
                            Text(
                              '${p['payment_method'] ?? p['method'] ?? 'CASH'} • ${(p['payment_date_iso'] ?? p['created_at'] ?? '').toString().split('T').first}',
                              style: TextStyle(fontSize: 11, color: Colors.white.withOpacity(0.55)),
                            ),
                          ],
                        ),
                      ),
                      Text(
                        '৳${(p['amount'] ?? 0).toString()}',
                        style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700, color: LiquidGlassColors.accent),
                      ),
                    ],
                  ),
                ),
              );
            }),
        ],
      ),
    );
  }

  Widget _billStat(String label, String val) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      mainAxisSize: MainAxisSize.min,
      children: [
        Text(label, style: TextStyle(fontSize: 10.5, color: Colors.white.withOpacity(0.55))),
        Text(val, style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w600)),
      ],
    );
  }

  void _openAddPaymentPopup(BuildContext context) {
    final c = controller;
    if (c.members.isEmpty) return;
    String selectedUid = c.members.first['uid'].toString();
    String method = 'CASH';
    final amtCtrl = TextEditingController();

    showLiquidMorphPopup(
      context: context,
      heroTag: 'add_payment_morph',
      builder: (ctx) {
        return StatefulBuilder(
          builder: (ctx, setS) => Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              const Text('জমা যোগ করুন', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
              const SizedBox(height: 12),
              DropdownButtonFormField<String>(
                value: selectedUid,
                dropdownColor: const Color(0xFF242428),
                decoration: const InputDecoration(labelText: 'সদস্য'),
                items: c.members
                    .map((m) => DropdownMenuItem(
                          value: m['uid'].toString(),
                          child: Text((m['full_name'] ?? 'Member').toString()),
                        ))
                    .toList(),
                onChanged: (v) {
                  if (v != null) setS(() => selectedUid = v);
                },
              ),
              const SizedBox(height: 10),
              TextField(
                controller: amtCtrl,
                keyboardType: const TextInputType.numberWithOptions(decimal: true),
                decoration: const InputDecoration(labelText: 'পরিমাণ (৳)', hintText: 'যেমন: 1500'),
              ),
              const SizedBox(height: 10),
              DropdownButtonFormField<String>(
                value: method,
                dropdownColor: const Color(0xFF242428),
                decoration: const InputDecoration(labelText: 'মাধ্যম'),
                items: const [
                  DropdownMenuItem(value: 'CASH', child: Text('ক্যাশ (Cash)')),
                  DropdownMenuItem(value: 'BKASH', child: Text('বিকাশ (bKash)')),
                  DropdownMenuItem(value: 'NAGAD', child: Text('নগদ (Nagad)')),
                ],
                onChanged: (v) {
                  if (v != null) setS(() => method = v);
                },
              ),
              const SizedBox(height: 16),
              FilledButton(
                style: FilledButton.styleFrom(
                  backgroundColor: LiquidGlassColors.accent,
                  foregroundColor: Colors.black,
                ),
                onPressed: () async {
                  final amt = double.tryParse(amtCtrl.text.trim()) ?? 0;
                  if (amt <= 0) return;
                  Navigator.pop(ctx);
                  await c.addPayment(selectedUid, amt, method);
                },
                child: const Text('সেভ করুন', style: TextStyle(fontWeight: FontWeight.w700)),
              ),
            ],
          ),
        );
      },
    );
  }
}

class MessagesTab extends StatefulWidget {
  final MessController controller;
  const MessagesTab({super.key, required this.controller});

  @override
  State<MessagesTab> createState() => _MessagesTabState();
}

class _MessagesTabState extends State<MessagesTab> {
  final _msgCtrl = TextEditingController();
  final _scrollCtrl = ScrollController();

  @override
  void dispose() {
    _msgCtrl.dispose();
    _scrollCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    final otherMembers = c.members.where((m) => m['uid'] != c.myUid).toList();
    final threadMemberUid = c.isAdmin
        ? (c.selectedChatMemberUid ?? (otherMembers.isNotEmpty ? otherMembers.first['uid'].toString() : c.myUid))
        : c.myUid;
    final convId = '${c.mess?['id'] ?? ''}_$threadMemberUid';

    final threadMsgs = c.messages.where((m) {
      return (m['conversation_id'] ?? '').toString() == convId;
    }).toList();

    return Column(
      children: [
        if (c.isAdmin && otherMembers.isNotEmpty)
          SizedBox(
            height: 46,
            child: ListView.separated(
              padding: const EdgeInsets.symmetric(horizontal: 16),
              scrollDirection: Axis.horizontal,
              itemCount: otherMembers.length,
              separatorBuilder: (_, __) => const SizedBox(width: 8),
              itemBuilder: (_, idx) {
                final m = otherMembers[idx];
                final uid = m['uid'].toString();
                final active = uid == threadMemberUid;
                return ChoiceChip(
                  selected: active,
                  label: Text((m['full_name'] ?? 'Member').toString()),
                  selectedColor: LiquidGlassColors.accent.withOpacity(0.24),
                  backgroundColor: const Color(0xFF1C1C1E),
                  side: BorderSide(
                    color: active ? LiquidGlassColors.accent : Colors.white.withOpacity(0.14),
                  ),
                  onSelected: (_) => setState(() => c.selectedChatMemberUid = uid),
                );
              },
            ),
          ),
        Expanded(
          child: threadMsgs.isEmpty
              ? Center(
                  child: Text(
                    'এখনো কোনো মেসেজ নেই',
                    style: TextStyle(color: Colors.white.withOpacity(0.55)),
                  ),
                )
              : ListView.builder(
                  controller: _scrollCtrl,
                  physics: const BouncingScrollPhysics(),
                  padding: const EdgeInsets.fromLTRB(16, 12, 16, 16),
                  itemCount: threadMsgs.length,
                  itemBuilder: (_, idx) {
                    final m = threadMsgs[idx];
                    final isMine = m['sender_uid'] == c.myUid;
                    return Align(
                      alignment: isMine ? Alignment.centerRight : Alignment.centerLeft,
                      child: Container(
                        margin: const EdgeInsets.only(bottom: 8),
                        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
                        constraints: BoxConstraints(maxWidth: MediaQuery.of(context).size.width * 0.76),
                        decoration: BoxDecoration(
                          color: isMine
                              ? LiquidGlassColors.accent.withOpacity(0.22)
                              : const Color(0xFF242428),
                          borderRadius: BorderRadius.circular(18),
                          border: Border.all(
                            color: isMine
                                ? LiquidGlassColors.accent.withOpacity(0.45)
                                : Colors.white.withOpacity(0.14),
                          ),
                        ),
                        child: Text(
                          (m['text'] ?? m['body'] ?? '').toString(),
                          style: const TextStyle(fontSize: 14, height: 1.35),
                        ),
                      ),
                    );
                  },
                ),
        ),
        Padding(
          padding: EdgeInsets.fromLTRB(
            14,
            6,
            14,
            MediaQuery.of(context).viewInsets.bottom > 0 ? 10 : 96,
          ),
          child: LiquidGlassCard(
            borderRadius: 50,
            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 4),
            child: Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _msgCtrl,
                    decoration: const InputDecoration(
                      hintText: 'মেসেজ লিখুন...',
                      border: InputBorder.none,
                      enabledBorder: InputBorder.none,
                      focusedBorder: InputBorder.none,
                      filled: false,
                    ),
                    onSubmitted: (_) => _send(threadMemberUid),
                  ),
                ),
                IconButton(
                  onPressed: () => _send(threadMemberUid),
                  icon: const Icon(Icons.send_rounded, color: LiquidGlassColors.accent),
                ),
              ],
            ),
          ),
        ),
      ],
    );
  }

  Future<void> _send(String targetUid) async {
    final txt = _msgCtrl.text.trim();
    if (txt.isEmpty || targetUid.isEmpty) return;
    _msgCtrl.clear();
    await widget.controller.sendChatMessage(targetUid, txt);
    setState(() {});
  }
}

class BanglaAiScreen extends StatefulWidget {
  final MessController controller;
  const BanglaAiScreen({super.key, required this.controller});

  @override
  State<BanglaAiScreen> createState() => _BanglaAiScreenState();
}

class _BanglaAiScreenState extends State<BanglaAiScreen> {
  final _inputCtrl = TextEditingController();
  final _scrollCtrl = ScrollController();

  @override
  void dispose() {
    _inputCtrl.dispose();
    _scrollCtrl.dispose();
    super.dispose();
  }

  void _scrollToBottom() {
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (_scrollCtrl.hasClients) {
        _scrollCtrl.animateTo(
          _scrollCtrl.position.maxScrollExtent,
          duration: const Duration(milliseconds: 220),
          curve: Curves.easeOut,
        );
      }
    });
  }

  Future<void> _send([String? preset]) async {
    final txt = (preset ?? _inputCtrl.text).trim();
    if (txt.isEmpty || widget.controller.aiLoading) return;
    if (preset == null) _inputCtrl.clear();
    HapticFeedback.selectionClick();
    _scrollToBottom();
    await widget.controller.sendAiMessage(txt);
    _scrollToBottom();
  }

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    final quickPrompts = c.isAdmin
        ? const [
            'এই মাসে আমার কয়টা মিল হয়েছে?',
            'আজকের দুপুরের মিল অফ করে দাও',
            'আজকের বাজার মোট কত হয়েছে?',
            'ডার্ক থিম চালু করো',
          ]
        : const [
            'এই মাসে আমার কয়টা মিল হয়েছে?',
            'কাল দুপুরের মিল বন্ধের রিকোয়েস্ট পাঠাও',
            'আজকের বাজার মোট কত হয়েছে?',
            'ডার্ক থিম চালু করো',
          ];

    return AnimatedBuilder(
      animation: c,
      builder: (context, _) {
        return Scaffold(
          resizeToAvoidBottomInset: true,
          backgroundColor: Theme.of(context).scaffoldBackgroundColor,
          appBar: AppBar(
            backgroundColor: Colors.transparent,
            title: const Row(
              children: [
                Text('বাংলা AI', style: TextStyle(fontWeight: FontWeight.w700, fontSize: 18)),
                SizedBox(width: 8),
                Text('LIVE', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w800, color: LiquidGlassColors.accent)),
              ],
            ),
            actions: [
              TextButton.icon(
                onPressed: c.resetAiChat,
                icon: const Icon(Icons.refresh_rounded, size: 17, color: LiquidGlassColors.accent),
                label: const Text('নতুন চ্যাট', style: TextStyle(color: LiquidGlassColors.accent, fontSize: 12)),
              ),
            ],
          ),
          body: SafeArea(
            child: Column(
              children: [
                Expanded(
                  child: ListView(
                    controller: _scrollCtrl,
                    physics: const BouncingScrollPhysics(),
                    padding: const EdgeInsets.fromLTRB(16, 8, 16, 12),
                    children: [
                      if (c.aiMessages.isEmpty) ...[
                        LiquidGlassCard(
                          animateKey: 'ai_welcome_card',
                          padding: const EdgeInsets.all(16),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              const Row(
                                children: [
                                  Icon(Icons.auto_awesome_rounded, color: LiquidGlassColors.accent, size: 20),
                                  SizedBox(width: 8),
                                  Text('বাংলা এআই অ্যাসিস্ট্যান্ট', style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
                                ],
                              ),
                              const SizedBox(height: 6),
                              Text(
                                c.isAdmin
                                    ? 'এডমিন মোড: বাজার এন্ট্রি, সরাসরি মিল অন/অফ, হিসাব ও সেটিংস বাংলায় বলুন।'
                                    : 'বাজার এন্ট্রি, মিল বন্ধের রিকোয়েস্ট, হিসাব ও সেটিংস বাংলায় বলুন।',
                                style: TextStyle(fontSize: 13, color: Colors.white.withOpacity(0.72)),
                              ),
                            ],
                          ),
                        ),
                        const SizedBox(height: 12),
                        Text(
                          'শুরু করতে নিচের যেকোনো একটিতে ট্যাপ করুন:',
                          style: TextStyle(fontSize: 12, color: Colors.white.withOpacity(0.6)),
                        ),
                        const SizedBox(height: 8),
                        ...quickPrompts.map(
                          (q) => Padding(
                            padding: const EdgeInsets.only(bottom: 8),
                            child: LiquidGlassCard(
                              borderRadius: 18,
                              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
                              onTap: () => _send(q),
                              child: Row(
                                children: [
                                  const Icon(Icons.auto_awesome, size: 16, color: LiquidGlassColors.accent),
                                  const SizedBox(width: 10),
                                  Expanded(child: Text(q, style: const TextStyle(fontSize: 13.5))),
                                  Icon(Icons.chevron_right_rounded, color: Colors.white.withOpacity(0.45), size: 18),
                                ],
                              ),
                            ),
                          ),
                        ),
                      ],
                      ...c.aiMessages.map((m) {
                        return Align(
                          alignment: m.isUser ? Alignment.centerRight : Alignment.centerLeft,
                          child: Container(
                            margin: const EdgeInsets.only(bottom: 10),
                            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 11),
                            constraints: BoxConstraints(maxWidth: MediaQuery.of(context).size.width * 0.82),
                            decoration: BoxDecoration(
                              color: m.isUser
                                  ? LiquidGlassColors.accent.withOpacity(0.20)
                                  : const Color(0xFF242428),
                              borderRadius: BorderRadius.circular(18),
                              border: Border.all(
                                color: m.isUser
                                    ? LiquidGlassColors.accent.withOpacity(0.45)
                                    : Colors.white.withOpacity(0.14),
                              ),
                            ),
                            child: Text(m.text, style: const TextStyle(fontSize: 14, height: 1.4)),
                          ),
                        );
                      }),
                      if (c.aiLoading)
                        const Padding(
                          padding: EdgeInsets.symmetric(vertical: 8),
                          child: Row(
                            children: [
                              SizedBox(
                                width: 16,
                                height: 16,
                                child: CircularProgressIndicator(strokeWidth: 2, color: LiquidGlassColors.accent),
                              ),
                              SizedBox(width: 10),
                              Text('বাংলা AI ভাবছে...', style: TextStyle(fontSize: 12.5, color: Colors.white70)),
                            ],
                          ),
                        ),
                      if (c.aiError != null)
                        LiquidGlassCard(
                          padding: const EdgeInsets.all(12),
                          child: Text(
                            c.aiError!,
                            style: const TextStyle(color: LiquidGlassColors.negative, fontSize: 12.5),
                          ),
                        ),
                      if (c.aiPendingTool != null)
                        Padding(
                          padding: const EdgeInsets.only(top: 8),
                          child: LiquidGlassCard(
                            elevated: true,
                            padding: const EdgeInsets.all(14),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(c.aiPendingTool!.confirmText, style: const TextStyle(fontSize: 13.5, fontWeight: FontWeight.w600)),
                                const SizedBox(height: 10),
                                Row(
                                  mainAxisAlignment: MainAxisAlignment.end,
                                  children: [
                                    TextButton(
                                      onPressed: c.cancelPendingAiTool,
                                      child: const Text('বাতিল'),
                                    ),
                                    const SizedBox(width: 8),
                                    FilledButton(
                                      style: FilledButton.styleFrom(
                                        backgroundColor: LiquidGlassColors.accent,
                                        foregroundColor: Colors.black,
                                      ),
                                      onPressed: c.confirmPendingAiTool,
                                      child: const Text('নিশ্চিত করুন', style: TextStyle(fontWeight: FontWeight.w700)),
                                    ),
                                  ],
                                ),
                              ],
                            ),
                          ),
                        ),
                    ],
                  ),
                ),
                Padding(
                  padding: const EdgeInsets.fromLTRB(14, 6, 14, 12),
                  child: ClipRRect(
                    borderRadius: BorderRadius.circular(50),
                    child: BackdropFilter(
                      filter: ImageFilter.blur(sigmaX: 20, sigmaY: 20),
                      child: Container(
                        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 4),
                        decoration: BoxDecoration(
                          color: const Color(0xD9242428),
                          borderRadius: BorderRadius.circular(50),
                          border: Border.all(color: Colors.white.withOpacity(0.20)),
                        ),
                        child: Row(
                          children: [
                            Expanded(
                              child: TextField(
                                controller: _inputCtrl,
                                textInputAction: TextInputAction.send,
                                onSubmitted: (_) => _send(),
                                decoration: const InputDecoration(
                                  hintText: 'বাংলায় লিখুন...',
                                  border: InputBorder.none,
                                  enabledBorder: InputBorder.none,
                                  focusedBorder: InputBorder.none,
                                  filled: false,
                                ),
                              ),
                            ),
                            IconButton(
                              onPressed: c.aiLoading ? null : () => _send(),
                              icon: const Icon(Icons.send_rounded, color: LiquidGlassColors.accent),
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                ),
              ],
            ),
          ),
        );
      },
    );
  }
}

class SettingsPopupContent extends StatelessWidget {
  final MessController controller;
  const SettingsPopupContent({super.key, required this.controller});

  @override
  Widget build(BuildContext context) {
    final c = controller;
    final name = (c.userProfile?['full_name'] ?? 'User').toString();
    final email = c.authUser?.email ?? '';
    final invite = (c.mess?['invite_code'] ?? '').toString();

    return AnimatedBuilder(
      animation: c,
      builder: (context, _) {
        return Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            const Text('সেটিংস ও প্রোফাইল', style: TextStyle(fontSize: 17, fontWeight: FontWeight.bold)),
            const SizedBox(height: 12),
            LiquidGlassCard(
              padding: const EdgeInsets.all(12),
              borderRadius: 16,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(name, style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
                  if (email.isNotEmpty)
                    Text(email, style: TextStyle(fontSize: 12, color: Colors.white.withOpacity(0.65))),
                  if (invite.isNotEmpty) ...[
                    const SizedBox(height: 6),
                    Text('মেস কোড: $invite', style: const TextStyle(fontSize: 12, color: LiquidGlassColors.accent, fontWeight: FontWeight.w600)),
                  ],
                ],
              ),
            ),
            const SizedBox(height: 12),
            const Text('থিম', style: TextStyle(fontSize: 12.5, fontWeight: FontWeight.w600)),
            const SizedBox(height: 6),
            SegmentedButton<String>(
              segments: const [
                ButtonSegment(value: 'DARK', label: Text('ডার্ক')),
                ButtonSegment(value: 'LIGHT', label: Text('লাইট')),
                ButtonSegment(value: 'SYSTEM', label: Text('সিস্টেম')),
              ],
              selected: {c.themeMode == ThemeMode.light ? 'LIGHT' : (c.themeMode == ThemeMode.system ? 'SYSTEM' : 'DARK')},
              onSelectionChanged: (s) => c.setTheme(s.first),
            ),
            const SizedBox(height: 12),
            const Text('ভাষা', style: TextStyle(fontSize: 12.5, fontWeight: FontWeight.w600)),
            const SizedBox(height: 6),
            SegmentedButton<String>(
              segments: const [
                ButtonSegment(value: 'bn', label: Text('বাংলা')),
                ButtonSegment(value: 'en', label: Text('English')),
              ],
              selected: {c.lang},
              onSelectionChanged: (s) => c.setLang(s.first),
            ),
            const SizedBox(height: 16),
            OutlinedButton.icon(
              style: OutlinedButton.styleFrom(
                foregroundColor: LiquidGlassColors.negative,
                side: const BorderSide(color: LiquidGlassColors.negative),
              ),
              onPressed: () async {
                Navigator.pop(context);
                await c.signOut();
              },
              icon: const Icon(Icons.logout_rounded, size: 18),
              label: const Text('লগআউট'),
            ),
          ],
        );
      },
    );
  }
}
