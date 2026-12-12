import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../state/mess_controller.dart';
import '../theme/liquid_glass_theme.dart';

class DashboardTab extends StatelessWidget {
  final MessController controller;
  final ValueChanged<int> onNavigateTab;
  final VoidCallback onOpenAi;

  const DashboardTab({
    super.key,
    required this.controller,
    required this.onNavigateTab,
    required this.onOpenAi,
  });

  @override
  Widget build(BuildContext context) {
    final c = controller;
    final mess = c.mess ?? {};
    final summary = c.computeSummary();
    final rows = summary['rows'] as List<MemberBillRow>;
    final myRow = rows.where((r) => r.uid == c.myUid).firstOrNull;
    final roster = c.bazarRoster();
    final totalMeals = (summary['totalMeals'] as double);
    final todayMeals = (summary['todayMeals'] as double);
    final totalMarket = (summary['totalMarket'] as double);
    final mealRate = (summary['mealRate'] as double);
    final totalPayments = (summary['totalPayments'] as double);
    final totalOther = (summary['totalOther'] as double);

    final bal = myRow?.balance ?? 0.0;
    final balColor = bal >= 0 ? LiquidGlassColors.positive : LiquidGlassColors.warning;

    return RefreshIndicator(
      color: LiquidGlassColors.accent,
      onRefresh: c.loadMessData,
      child: ListView(
        padding: const EdgeInsets.fromLTRB(16, 8, 16, 108),
        children: [
          LiquidGlassCard(
            animateKey: 'dash_mess',
            child: Row(
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        (mess['name'] ?? 'Mess').toString(),
                        style: const TextStyle(fontSize: 20, fontWeight: FontWeight.w700),
                      ),
                      const SizedBox(height: 4),
                      Row(
                        children: [
                          Text(
                            '${c.isAdmin ? 'এডমিন' : 'মেম্বার'} • কোড: ${mess['invite_code'] ?? ''}',
                            style: TextStyle(fontSize: 12.5, color: Theme.of(context).colorScheme.onSurfaceVariant),
                          ),
                          const SizedBox(width: 6),
                          GestureDetector(
                            onTap: () {
                              Clipboard.setData(ClipboardData(text: (mess['invite_code'] ?? '').toString()));
                              c.showToast('কোড কপি হয়েছে');
                            },
                            child: const Icon(Icons.copy_rounded, size: 15),
                          ),
                        ],
                      ),
                    ],
                  ),
                ),
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                  decoration: BoxDecoration(
                    borderRadius: BorderRadius.circular(50),
                    border: Border.all(color: LiquidGlassColors.accent.withOpacity(0.45)),
                    color: LiquidGlassColors.accent.withOpacity(0.10),
                  ),
                  child: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      const Icon(Icons.verified_user_outlined, size: 14, color: LiquidGlassColors.accent),
                      const SizedBox(width: 5),
                      Text(
                        c.isAdmin ? 'এডমিন' : 'মেম্বার',
                        style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: LiquidGlassColors.accent),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          LiquidGlassCard(
            animateKey: 'dash_month',
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
            child: Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                IconButton(onPressed: () => c.shiftMonth(-1), icon: const Icon(Icons.chevron_left_rounded)),
                Column(
                  children: [
                    Text(c.monthKey, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w700)),
                    const SizedBox(height: 2),
                    Container(
                      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 2),
                      decoration: BoxDecoration(
                        borderRadius: BorderRadius.circular(50),
                        color: LiquidGlassColors.accent.withOpacity(0.14),
                      ),
                      child: Text(
                        c.isMonthClosed ? 'CLOSED' : 'CURRENT MONTH',
                        style: const TextStyle(fontSize: 10, fontWeight: FontWeight.w700, color: LiquidGlassColors.accent),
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
          LiquidGlassCard(
            animateKey: 'dash_balance',
            elevated: true,
            heroTag: 'hero_live_balance',
            onTap: () => showLiquidMorphPopup(
              context: context,
              heroTag: 'hero_live_balance',
              builder: (_) => Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text('আমার চলতি ব্যালেন্স', style: TextStyle(fontSize: 17, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 12),
                  Text('মোট জমা (ক্যাশ): ৳${(myRow?.paidCash ?? 0).toStringAsFixed(2)}'),
                  Text('বাজার ক্রেডিট: ৳${(myRow?.marketCredit ?? 0).toStringAsFixed(2)}'),
                  Text('আমার মিল (${(myRow?.weightedMeals ?? 0).toStringAsFixed(1)}): ৳${(myRow?.mealCost ?? 0).toStringAsFixed(2)}'),
                  Text('গ্যাস ও ভাড়া: ৳${((myRow?.gasCharge ?? 0) + (myRow?.rentCharge ?? 0)).toStringAsFixed(2)}'),
                  const Divider(height: 20),
                  Text(
                    'নিট ব্যালেন্স: ${bal >= 0 ? '+' : ''}৳${bal.toStringAsFixed(2)}',
                    style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: balColor),
                  ),
                ],
              ),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    const Text('আমার চলতি ব্যালেন্স', style: TextStyle(fontSize: 14, fontWeight: FontWeight.w600)),
                    Container(
                      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                      decoration: BoxDecoration(
                        borderRadius: BorderRadius.circular(50),
                        color: balColor.withOpacity(0.16),
                      ),
                      child: Text(
                        '${bal >= 0 ? '+' : '-'}৳${bal.abs().toStringAsFixed(2)}',
                        style: TextStyle(fontWeight: FontWeight.w700, fontSize: 13, color: balColor),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 12),
                Row(
                  children: [
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text('মোট জমা', style: TextStyle(fontSize: 11, color: Theme.of(context).colorScheme.onSurfaceVariant)),
                          Text('৳${(myRow?.totalCredited ?? 0).toStringAsFixed(2)}',
                              style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700, color: LiquidGlassColors.positive)),
                          Text('(বাজার ৳${(myRow?.marketCredit ?? 0).toStringAsFixed(0)})',
                              style: TextStyle(fontSize: 10.5, color: Theme.of(context).colorScheme.onSurfaceVariant)),
                        ],
                      ),
                    ),
                    Expanded(
                      child: Column(
                        children: [
                          Text('আমার মিল', style: TextStyle(fontSize: 11, color: Theme.of(context).colorScheme.onSurfaceVariant)),
                          Text((myRow?.weightedMeals ?? 0).toStringAsFixed(1),
                              style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w700)),
                        ],
                      ),
                    ),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.end,
                        children: [
                          Text('সম্ভাব্য বিল', style: TextStyle(fontSize: 11, color: Theme.of(context).colorScheme.onSurfaceVariant)),
                          Text('৳${(myRow?.totalCharge ?? 0).toStringAsFixed(2)}',
                              style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
                        ],
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          LiquidGlassCard(
            animateKey: 'dash_bazar_roster',
            onTap: (roster['todayUid'] ?? '').isNotEmpty && roster['todayUid'] != c.myUid
                ? () => c.sendBazarReminder(roster['todayUid']!, roster['todayName']!)
                : null,
            child: Row(
              children: [
                const Icon(Icons.shopping_bag_outlined, color: LiquidGlassColors.accent),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('আজকের বাজারের পালা: ${roster['todayName']}', style: const TextStyle(fontWeight: FontWeight.w600)),
                      Text('আগামীকাল: ${roster['tomorrowName']}',
                          style: TextStyle(fontSize: 12, color: Theme.of(context).colorScheme.onSurfaceVariant)),
                    ],
                  ),
                ),
                if ((roster['todayUid'] ?? '').isNotEmpty && roster['todayUid'] != c.myUid)
                  const Icon(Icons.notifications_active_outlined, size: 18, color: LiquidGlassColors.accent),
              ],
            ),
          ),
          const SizedBox(height: 12),
          LiquidGlassCard(
            animateKey: 'dash_shortcuts',
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text('সহজ শর্টকাট', style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
                const SizedBox(height: 12),
                GridView.count(
                  shrinkWrap: true,
                  physics: const NeverScrollableScrollPhysics(),
                  crossAxisCount: 3,
                  mainAxisSpacing: 10,
                  crossAxisSpacing: 10,
                  childAspectRatio: 1.15,
                  children: [
                    _ShortcutTile('মিল', Icons.restaurant_rounded, () => onNavigateTab(1)),
                    _ShortcutTile('বাজার', Icons.shopping_basket_outlined, () => onNavigateTab(2)),
                    _ShortcutTile('জমা ও বিল', Icons.payments_outlined, () => onNavigateTab(3)),
                    _ShortcutTile('মেসেজ', Icons.chat_bubble_outline_rounded, () => onNavigateTab(4)),
                    _ShortcutTile('মিল রেট', Icons.analytics_outlined, () => onNavigateTab(3)),
                    _ShortcutTile('বাংলা AI (বেটা)', Icons.auto_awesome_rounded, onOpenAi),
                  ],
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          Row(
            children: [
              Expanded(child: _MetricCard('মেম্বার', '${c.members.length}', Icons.group_outlined, 'dash_m1')),
              const SizedBox(width: 10),
              Expanded(child: _MetricCard('আজকের মিল', todayMeals.toStringAsFixed(1), Icons.restaurant_outlined, 'dash_m2', sub: 'মোট ${totalMeals.toStringAsFixed(1)}')),
            ],
          ),
          const SizedBox(height: 10),
          Row(
            children: [
              Expanded(child: _MetricCard('মিল রেট', c.isMonthClosed ? '৳${mealRate.toStringAsFixed(2)}' : 'মাস শেষে', Icons.calculate_outlined, 'dash_m3', sub: 'বাজার ৳${totalMarket.toStringAsFixed(0)}')),
              const SizedBox(width: 10),
              Expanded(child: _MetricCard('অন্যান্য খরচ', '৳${totalOther.toStringAsFixed(0)}', Icons.receipt_long_outlined, 'dash_m4')),
            ],
          ),
          const SizedBox(height: 10),
          Row(
            children: [
              Expanded(child: _MetricCard('জমা', '৳${totalPayments.toStringAsFixed(0)}', Icons.account_balance_wallet_outlined, 'dash_m5')),
              const SizedBox(width: 10),
              Expanded(child: _MetricCard('বকেয়া', '৳${bal < 0 ? bal.abs().toStringAsFixed(2) : '0.00'}', Icons.warning_amber_rounded, 'dash_m6')),
            ],
          ),
        ],
      ),
    );
  }
}

class _ShortcutTile extends StatelessWidget {
  final String label;
  final IconData icon;
  final VoidCallback onTap;
  const _ShortcutTile(this.label, this.icon, this.onTap);

  @override
  Widget build(BuildContext context) {
    return LiquidGlassCard(
      padding: const EdgeInsets.all(8),
      borderRadius: 16,
      onTap: onTap,
      child: Column(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Icon(icon, color: LiquidGlassColors.accent, size: 22),
          const SizedBox(height: 6),
          Text(label, textAlign: TextAlign.center, style: const TextStyle(fontSize: 11.5, fontWeight: FontWeight.w600), maxLines: 1, overflow: TextOverflow.ellipsis),
        ],
      ),
    );
  }
}

class _MetricCard extends StatelessWidget {
  final String label;
  final String value;
  final IconData icon;
  final String animKey;
  final String? sub;
  const _MetricCard(this.label, this.value, this.icon, this.animKey, {this.sub});

  @override
  Widget build(BuildContext context) {
    return LiquidGlassCard(
      animateKey: animKey,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Icon(icon, size: 17, color: LiquidGlassColors.accent),
              const SizedBox(width: 6),
              Expanded(child: Text(label, style: TextStyle(fontSize: 12, color: Theme.of(context).colorScheme.onSurfaceVariant), maxLines: 1, overflow: TextOverflow.ellipsis)),
            ],
          ),
          const SizedBox(height: 6),
          Text(value, style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w700)),
          if (sub != null) Text(sub!, style: TextStyle(fontSize: 11, color: Theme.of(context).colorScheme.onSurfaceVariant)),
        ],
      ),
    );
  }
}
