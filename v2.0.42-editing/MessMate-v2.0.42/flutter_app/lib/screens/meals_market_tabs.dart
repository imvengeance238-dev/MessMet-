import 'package:flutter/material.dart';
import '../state/mess_controller.dart';
import '../theme/liquid_glass_theme.dart';

class MealsTab extends StatefulWidget {
  final MessController controller;
  const MealsTab({super.key, required this.controller});

  @override
  State<MealsTab> createState() => _MealsTabState();
}

class _MealsTabState extends State<MealsTab> {
  int subTab = 0; // 0 = Meals, 1 = Requests

  void _openRequestDialog() {
    final c = widget.controller;
    String period = 'LUNCH';
    final reasonCtrl = TextEditingController();
    showLiquidMorphPopup(
      context: context,
      heroTag: 'hero_meal_req_btn',
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setS) => Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Text('মিল অফ রিকোয়েস্ট (${c.selectedDate})', style: const TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
            const SizedBox(height: 12),
            SegmentedButton<String>(
              segments: const [
                ButtonSegment(value: 'BREAKFAST', label: Text('সকাল')),
                ButtonSegment(value: 'LUNCH', label: Text('দুপুর')),
                ButtonSegment(value: 'DINNER', label: Text('রাত')),
              ],
              selected: {period},
              onSelectionChanged: (s) => setS(() => period = s.first),
            ),
            const SizedBox(height: 12),
            TextField(
              controller: reasonCtrl,
              decoration: const InputDecoration(labelText: 'কারণ লিখুন', border: OutlineInputBorder()),
            ),
            const SizedBox(height: 14),
            FilledButton(
              onPressed: () {
                Navigator.pop(ctx);
                c.submitMealRequest(c.selectedDate, period, reasonCtrl.text);
              },
              child: const Text('রিকোয়েস্ট পাঠান'),
            ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    final dayAtt = c.attendance.where((a) => a['date_iso'] == c.selectedDate).toList();
    final pendingReqs = c.mealRequests.where((r) => r['status'] == 'PENDING').toList();

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 108),
      children: [
        Row(
          children: [
            Expanded(
              child: LiquidGlassCard(
                padding: const EdgeInsets.symmetric(vertical: 10),
                elevated: subTab == 0,
                onTap: () => setState(() => subTab = 0),
                child: const Center(child: Text('মিল', style: TextStyle(fontWeight: FontWeight.w700))),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: LiquidGlassCard(
                padding: const EdgeInsets.symmetric(vertical: 10),
                elevated: subTab == 1,
                onTap: () => setState(() => subTab = 1),
                child: Center(
                  child: Text(
                    'রিকোয়েস্ট${pendingReqs.isNotEmpty ? ' (${pendingReqs.length})' : ''}',
                    style: const TextStyle(fontWeight: FontWeight.w700),
                  ),
                ),
              ),
            ),
          ],
        ),
        const SizedBox(height: 12),
        if (subTab == 0) ...[
          LiquidGlassCard(
            animateKey: 'meals_date_card',
            child: Column(
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    IconButton(onPressed: () => c.shiftDate(-1), icon: const Icon(Icons.chevron_left_rounded)),
                    Column(
                      children: [
                        Text(c.selectedDate, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                        Text('০.৫ / ১.০ / ০.৫ • কাট-অফ ${c.cutoffHour}:00',
                            style: TextStyle(fontSize: 11, color: Theme.of(context).colorScheme.onSurfaceVariant)),
                      ],
                    ),
                    IconButton(
                      onPressed: c.selectedDate == c.todayIso ? null : () => c.shiftDate(1),
                      icon: const Icon(Icons.chevron_right_rounded),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                if (c.isAdmin)
                  Row(
                    children: [
                      Expanded(
                        child: FilledButton(
                          onPressed: () => c.setAllMealsForDate('PRESENT'),
                          style: FilledButton.styleFrom(backgroundColor: LiquidGlassColors.accentDeep),
                          child: const Text('সবার মিল অন'),
                        ),
                      ),
                      const SizedBox(width: 8),
                      Expanded(
                        child: OutlinedButton(
                          onPressed: () => c.setAllMealsForDate('ABSENT'),
                          child: const Text('সবার মিল অফ'),
                        ),
                      ),
                    ],
                  )
                else
                  Hero(
                    tag: 'hero_meal_req_btn',
                    child: FilledButton.icon(
                      onPressed: _openRequestDialog,
                      icon: const Icon(Icons.send_outlined, size: 16),
                      label: const Text('মিল বন্ধের রিকোয়েস্ট পাঠান'),
                    ),
                  ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          ...c.members.map((m) {
            final uid = m['uid'].toString();
            String statusFor(String p) {
              final found = dayAtt.where((a) => a['member_uid'] == uid && a['meal_period'] == p).toList();
              return found.isNotEmpty ? (found.first['status'] ?? 'NOT_RECORDED').toString() : 'NOT_RECORDED';
            }

            return Padding(
              padding: const EdgeInsets.only(bottom: 10),
              child: LiquidGlassCard(
                animateKey: 'meal_mem_$uid',
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text((m['full_name'] ?? 'Member').toString(), style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
                    const SizedBox(height: 8),
                    for (final p in const [('BREAKFAST', 'সকাল (0.5)'), ('LUNCH', 'দুপুর (1.0)'), ('DINNER', 'রাত (0.5)')])
                      Padding(
                        padding: const EdgeInsets.symmetric(vertical: 4),
                        child: Row(
                          mainAxisAlignment: MainAxisAlignment.spaceBetween,
                          children: [
                            Text(p.$2, style: const TextStyle(fontSize: 13)),
                            Row(
                              children: [
                                _MealChip('চালু', statusFor(p.$1) == 'PRESENT', LiquidGlassColors.positive,
                                    c.isAdmin ? () => c.toggleAttendance(uid, p.$1, 'PRESENT') : null),
                                const SizedBox(width: 6),
                                _MealChip('বন্ধ', statusFor(p.$1) == 'ABSENT', LiquidGlassColors.negative,
                                    c.isAdmin ? () => c.toggleAttendance(uid, p.$1, 'ABSENT') : null),
                              ],
                            ),
                          ],
                        ),
                      ),
                  ],
                ),
              ),
            );
          }),
        ] else ...[
          if (c.mealRequests.isEmpty)
            const LiquidGlassCard(child: Center(child: Text('কোনো মিল রিকোয়েস্ট নেই')))
          else
            ...c.mealRequests.map((r) {
              final st = (r['status'] ?? 'PENDING').toString();
              return Padding(
                padding: const EdgeInsets.only(bottom: 10),
                child: LiquidGlassCard(
                  animateKey: 'req_${r['id']}',
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text('${r['member_name']} • ${r['meal_period']}', style: const TextStyle(fontWeight: FontWeight.bold)),
                          Text(st, style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: st == 'PENDING' ? LiquidGlassColors.warning : LiquidGlassColors.accent)),
                        ],
                      ),
                      const SizedBox(height: 4),
                      Text('${r['date_iso']} — ${r['reason'] ?? ''}', style: TextStyle(fontSize: 12, color: Theme.of(context).colorScheme.onSurfaceVariant)),
                      if (c.isAdmin && st == 'PENDING') ...[
                        const SizedBox(height: 10),
                        Row(
                          children: [
                            Expanded(
                              child: OutlinedButton(
                                onPressed: () => c.reviewMealRequest(r, 'REJECTED'),
                                child: const Text('বাতিল'),
                              ),
                            ),
                            const SizedBox(width: 8),
                            Expanded(
                              child: FilledButton(
                                onPressed: () => c.reviewMealRequest(r, 'APPROVED'),
                                style: FilledButton.styleFrom(backgroundColor: LiquidGlassColors.accentDeep),
                                child: const Text('অ্যাপ্রুভ'),
                              ),
                            ),
                          ],
                        ),
                      ],
                    ],
                  ),
                ),
              );
            }),
        ],
      ],
    );
  }
}

class _MealChip extends StatelessWidget {
  final String label;
  final bool active;
  final Color color;
  final VoidCallback? onTap;
  const _MealChip(this.label, this.active, this.color, this.onTap);

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 5),
        decoration: BoxDecoration(
          borderRadius: BorderRadius.circular(12),
          color: active ? color.withOpacity(0.22) : Colors.white.withOpacity(0.05),
          border: Border.all(color: active ? color : Colors.white.withOpacity(0.14)),
        ),
        child: Text(label, style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: active ? color : null)),
      ),
    );
  }
}

class MarketTab extends StatelessWidget {
  final MessController controller;
  const MarketTab({super.key, required this.controller});

  void _openAddMarket(BuildContext context) {
    final c = controller;
    final itemCtrl = TextEditingController();
    final qtyCtrl = TextEditingController(text: '1');
    final priceCtrl = TextEditingController();
    String paidBy = 'MESS_FUND';
    showLiquidMorphPopup(
      context: context,
      heroTag: 'hero_add_market',
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setS) => Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            const Text('নতুন বাজার যোগ করুন', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
            const SizedBox(height: 12),
            TextField(controller: itemCtrl, decoration: const InputDecoration(labelText: 'কী কিনেছেন? (যেমন: আলু, মাছ)', border: OutlineInputBorder())),
            const SizedBox(height: 10),
            Row(
              children: [
                Expanded(child: TextField(controller: qtyCtrl, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'পরিমাণ', border: OutlineInputBorder()))),
                const SizedBox(width: 8),
                Expanded(child: TextField(controller: priceCtrl, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'দর (৳)', border: OutlineInputBorder()))),
              ],
            ),
            const SizedBox(height: 10),
            DropdownButtonFormField<String>(
              value: paidBy,
              decoration: const InputDecoration(labelText: 'কে টাকা দিয়েছেন?', border: OutlineInputBorder()),
              items: [
                const DropdownMenuItem(value: 'MESS_FUND', child: Text('Mess Fund (জমা ফান্ড)')),
                ...c.members.map((m) => DropdownMenuItem(value: m['uid'].toString(), child: Text('${m['full_name']} (নিজের পকেট)'))),
              ],
              onChanged: (v) => setS(() => paidBy = v ?? 'MESS_FUND'),
            ),
            const SizedBox(height: 14),
            FilledButton(
              onPressed: () {
                final q = double.tryParse(qtyCtrl.text) ?? 1;
                final p = double.tryParse(priceCtrl.text) ?? 0;
                if (itemCtrl.text.trim().isEmpty || p <= 0) return;
                Navigator.pop(ctx);
                c.addMarketPurchase(itemCtrl.text, q, 'kg', p, paidBy, c.todayIso);
              },
              child: const Text('সেভ করুন'),
            ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final c = controller;
    final list = c.marketPurchases.where((p) => p['month_key'] == c.monthKey).toList();
    final total = list.fold<double>(0.0, (s, p) => s + (double.tryParse('${p['total_price']}') ?? 0.0));
    final nameByUid = {for (final m in c.members) m['uid'].toString(): m['full_name'].toString()};

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 108),
      children: [
        LiquidGlassCard(
          animateKey: 'market_header',
          elevated: true,
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text('মোট বাজার (${c.monthKey})', style: TextStyle(fontSize: 12, color: Theme.of(context).colorScheme.onSurfaceVariant)),
                  Text('৳${total.toStringAsFixed(2)}', style: const TextStyle(fontSize: 22, fontWeight: FontWeight.w800)),
                  Text('${list.length}টি আইটেম', style: TextStyle(fontSize: 11, color: Theme.of(context).colorScheme.onSurfaceVariant)),
                ],
              ),
              Hero(
                tag: 'hero_add_market',
                child: FilledButton.icon(
                  onPressed: () => _openAddMarket(context),
                  icon: const Icon(Icons.add_shopping_cart_rounded, size: 17),
                  label: const Text('যোগ করুন'),
                  style: FilledButton.styleFrom(backgroundColor: LiquidGlassColors.accentDeep),
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 12),
        if (list.isEmpty)
          const LiquidGlassCard(child: Center(child: Text('এই মাসে কোনো বাজার এন্ট্রি নেই')))
        else
          ...list.map((p) {
            final payer = p['paid_by_uid'] == 'MESS_FUND' ? 'Mess Fund (জমা ফান্ড)' : (nameByUid[p['paid_by_uid']] ?? 'Member');
            return Padding(
              padding: const EdgeInsets.only(bottom: 10),
              child: LiquidGlassCard(
                animateKey: 'mk_${p['id']}',
                child: Row(
                  children: [
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text((p['item_name'] ?? '').toString(), style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
                          Text('${p['purchase_date_iso']} • ${p['quantity']} ${p['unit']} × ৳${p['unit_price']}',
                              style: TextStyle(fontSize: 12, color: Theme.of(context).colorScheme.onSurfaceVariant)),
                          Text('Paid by: $payer', style: const TextStyle(fontSize: 11.5, color: LiquidGlassColors.accent)),
                        ],
                      ),
                    ),
                    Column(
                      crossAxisAlignment: CrossAxisAlignment.end,
                      children: [
                        Text('৳${(double.tryParse('${p['total_price']}') ?? 0).toStringAsFixed(2)}',
                            style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
                        if (c.isAdmin)
                          IconButton(
                            onPressed: () => c.deleteMarketPurchase(p['id']),
                            icon: const Icon(Icons.delete_outline_rounded, size: 18, color: LiquidGlassColors.negative),
                          ),
                      ],
                    ),
                  ],
                ),
              ),
            );
          }),
      ],
    );
  }
}
