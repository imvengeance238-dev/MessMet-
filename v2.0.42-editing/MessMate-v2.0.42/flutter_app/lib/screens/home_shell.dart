import 'dart:ui';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../state/mess_controller.dart';
import '../theme/liquid_glass_theme.dart';
import 'dashboard_tab.dart';
import 'meals_market_tabs.dart';
import 'bills_messages_ai_tabs.dart';

class HomeShellScreen extends StatefulWidget {
  final MessController controller;
  const HomeShellScreen({super.key, required this.controller});

  @override
  State<HomeShellScreen> createState() => _HomeShellScreenState();
}

class _HomeShellScreenState extends State<HomeShellScreen> {
  int _tabIdx = 0;
  final List<Set<String>> _tabCardKeys = List.generate(5, (_) => <String>{});

  // Interactive 3D pointer-tracking state on bottom Liquid Glass bar
  double _navLightX = -0.8;
  bool _navTouching = false;

  void _openBanglaAiPage() {
    Navigator.of(context).push(
      MaterialPageRoute(
        builder: (_) => BanglaAiScreen(controller: widget.controller),
      ),
    );
  }

  void _openSettingsSheet() {
    showLiquidMorphPopup(
      context: context,
      heroTag: 'top_settings_btn',
      builder: (_) => SettingsPopupContent(controller: widget.controller),
    );
  }

  void _openQuickMenu() {
    HapticFeedback.lightImpact();
    showLiquidMorphPopup(
      context: context,
      heroTag: 'quick_fab_morph',
      builder: (ctx) {
        final items = [
          ('মিল', Icons.restaurant_rounded, () {
            Navigator.pop(ctx);
            setState(() => _tabIdx = 1);
          }),
          ('বাজার', Icons.shopping_basket_outlined, () {
            Navigator.pop(ctx);
            setState(() => _tabIdx = 2);
          }),
          ('বিল', Icons.receipt_long_outlined, () {
            Navigator.pop(ctx);
            setState(() => _tabIdx = 3);
          }),
          ('মেসেজ', Icons.chat_bubble_outline_rounded, () {
            Navigator.pop(ctx);
            setState(() => _tabIdx = 4);
          }),
          ('বাংলা AI', Icons.auto_awesome_rounded, () {
            Navigator.pop(ctx);
            _openBanglaAiPage();
          }),
          ('সেটিংস', Icons.settings_outlined, () {
            Navigator.pop(ctx);
            _openSettingsSheet();
          }),
        ];
        return Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            const Text('দ্রুত মেনু', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
            const SizedBox(height: 14),
            GridView.count(
              shrinkWrap: true,
              physics: const NeverScrollableScrollPhysics(),
              crossAxisCount: 3,
              mainAxisSpacing: 10,
              crossAxisSpacing: 10,
              childAspectRatio: 1.05,
              children: items.map((it) {
                return LiquidGlassCard(
                  padding: const EdgeInsets.all(8),
                  borderRadius: 16,
                  onTap: it.$3,
                  child: Column(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      Icon(it.$2, color: LiquidGlassColors.accent, size: 22),
                      const SizedBox(height: 6),
                      Text(it.$1, style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w600)),
                    ],
                  ),
                );
              }).toList(),
            ),
          ],
        );
      },
    );
  }

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    final titles = ['MessMate', 'মিল', 'বাজার', 'বিল', 'মেসেজ'];
    final imeOpen = MediaQuery.of(context).viewInsets.bottom > 0;

    return LiquidGlassScaffold(
      appBar: AppBar(
        titleSpacing: 16,
        title: Text(titles[_tabIdx], style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 21)),
        actions: [
          GestureDetector(
            onTap: c.loadMessData,
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
              decoration: BoxDecoration(
                borderRadius: BorderRadius.circular(50),
                color: LiquidGlassColors.accent.withOpacity(0.14),
                border: Border.all(color: LiquidGlassColors.accent.withOpacity(0.35)),
              ),
              child: Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Icon(
                    c.syncing ? Icons.sync_rounded : Icons.cloud_done_outlined,
                    size: 14,
                    color: LiquidGlassColors.accent,
                  ),
                  const SizedBox(width: 5),
                  Text(
                    c.syncing ? 'সিঙ্ক হচ্ছে' : 'সিঙ্কড',
                    style: const TextStyle(fontSize: 11, fontWeight: FontWeight.w600, color: LiquidGlassColors.accent),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(width: 6),
          Hero(
            tag: 'top_settings_btn',
            child: IconButton(
              onPressed: _openSettingsSheet,
              icon: const Icon(Icons.settings_outlined),
            ),
          ),
          const SizedBox(width: 6),
        ],
      ),
      body: Stack(
        children: [
          IndexedStack(
            index: _tabIdx,
            children: [
              AnimatedCardRegistry(
                seenKeys: _tabCardKeys[0],
                child: DashboardTab(
                  controller: c,
                  onNavigateTab: (i) => setState(() => _tabIdx = i),
                  onOpenAi: _openBanglaAiPage,
                ),
              ),
              AnimatedCardRegistry(
                seenKeys: _tabCardKeys[1],
                child: MealsTab(controller: c),
              ),
              AnimatedCardRegistry(
                seenKeys: _tabCardKeys[2],
                child: MarketTab(controller: c),
              ),
              AnimatedCardRegistry(
                seenKeys: _tabCardKeys[3],
                child: BillsTab(controller: c),
              ),
              AnimatedCardRegistry(
                seenKeys: _tabCardKeys[4],
                child: MessagesTab(controller: c),
              ),
            ],
          ),
          if (c.toastMessage != null)
            Positioned(
              top: 8,
              left: 20,
              right: 20,
              child: Center(
                child: LiquidGlassCard(
                  elevated: true,
                  borderRadius: 50,
                  padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
                  child: Text(c.toastMessage!, style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w600)),
                ),
              ),
            ),
        ],
      ),
      bottomOverlay: imeOpen
          ? null
          : SafeArea(
              top: false,
              child: Padding(
                padding: const EdgeInsets.fromLTRB(14, 0, 14, 10),
                child: Align(
                  alignment: Alignment.bottomCenter,
                  child: Row(
                    children: [
                      Expanded(child: _build3DLiquidNavBar()),
                      const SizedBox(width: 10),
                      Hero(
                        tag: 'quick_fab_morph',
                        createRectTween: (b, e) => MaterialRectArcTween(begin: b, end: e),
                        child: Material(
                          type: MaterialType.transparency,
                          child: GestureDetector(
                            onTap: _openQuickMenu,
                            child: ClipOval(
                              child: BackdropFilter(
                                filter: ImageFilter.blur(sigmaX: 22, sigmaY: 22),
                                child: Container(
                                  width: 56,
                                  height: 56,
                                  decoration: BoxDecoration(
                                    shape: BoxShape.circle,
                                    color: const Color(0xD928282C),
                                    border: Border.all(color: Colors.white.withOpacity(0.24), width: 1.1),
                                    boxShadow: [
                                      BoxShadow(
                                        color: Colors.black.withOpacity(0.38),
                                        blurRadius: 18,
                                        offset: const Offset(0, 8),
                                      ),
                                    ],
                                  ),
                                  child: const Icon(Icons.add_rounded, color: Colors.white, size: 26),
                                ),
                              ),
                            ),
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ),
    );
  }

  Widget _build3DLiquidNavBar() {
    const items = [
      ('হোম', Icons.grid_view_rounded),
      ('মিল', Icons.restaurant_rounded),
      ('বাজার', Icons.shopping_basket_outlined),
      ('বিল', Icons.receipt_long_outlined),
      ('মেসেজ', Icons.chat_bubble_outline_rounded),
    ];

    final isDark = Theme.of(context).brightness == Brightness.dark;
    final targetAlignX = _navTouching ? _navLightX : (-0.8 + (_tabIdx * 0.4));

    return LayoutBuilder(
      builder: (ctx, constraints) {
        final w = constraints.maxWidth;
        void handlePointer(Offset localPos) {
          if (w <= 0) return;
          final nx = ((localPos.dx / w) * 2 - 1).clamp(-1.0, 1.0);
          final idx = ((localPos.dx / w) * items.length).floor().clamp(0, items.length - 1);
          setState(() {
            _navTouching = true;
            _navLightX = nx;
            if (_tabIdx != idx) {
              HapticFeedback.selectionClick();
              _tabIdx = idx;
            }
          });
        }

        return Listener(
          onPointerDown: (e) => handlePointer(e.localPosition),
          onPointerMove: (e) => handlePointer(e.localPosition),
          onPointerUp: (_) => setState(() => _navTouching = false),
          onPointerCancel: (_) => setState(() => _navTouching = false),
          child: AnimatedScale(
            scale: _navTouching ? 1.02 : 1.0,
            duration: const Duration(milliseconds: 160),
            curve: Curves.easeOutCubic,
            child: ClipRRect(
              borderRadius: BorderRadius.circular(32),
              child: BackdropFilter(
                filter: ImageFilter.blur(sigmaX: 24, sigmaY: 24),
                child: Container(
                  height: 62,
                  padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 5),
                  decoration: BoxDecoration(
                    borderRadius: BorderRadius.circular(32),
                    color: isDark ? const Color(0xD9242428) : const Color(0xE6FFFFFF),
                    border: Border.all(color: Colors.white.withOpacity(isDark ? 0.24 : 0.8), width: 1.15),
                    boxShadow: [
                      BoxShadow(
                        color: Colors.black.withOpacity(isDark ? 0.42 : 0.12),
                        blurRadius: 24,
                        offset: const Offset(0, 10),
                      ),
                    ],
                  ),
                  child: Stack(
                    children: [
                      // Pointer-tracking 3D light sheen inside the bar
                      Positioned.fill(
                        child: IgnorePointer(
                          child: AnimatedContainer(
                            duration: const Duration(milliseconds: 180),
                            decoration: BoxDecoration(
                              borderRadius: BorderRadius.circular(28),
                              gradient: RadialGradient(
                                center: Alignment(targetAlignX, -0.3),
                                radius: 1.1,
                                colors: [
                                  LiquidGlassColors.accent.withOpacity(_navTouching ? 0.28 : 0.14),
                                  Colors.transparent,
                                ],
                              ),
                            ),
                          ),
                        ),
                      ),
                      Row(
                        children: List.generate(items.length, (i) {
                          final active = i == _tabIdx;
                          final color = active
                              ? LiquidGlassColors.accent
                              : Theme.of(context).colorScheme.onSurfaceVariant;
                          return Expanded(
                            child: GestureDetector(
                              onTap: () {
                                HapticFeedback.selectionClick();
                                setState(() => _tabIdx = i);
                              },
                              behavior: HitTestBehavior.opaque,
                              child: AnimatedContainer(
                                duration: const Duration(milliseconds: 220),
                                curve: Curves.easeOutCubic,
                                decoration: BoxDecoration(
                                  borderRadius: BorderRadius.circular(24),
                                  color: active ? LiquidGlassColors.accent.withOpacity(0.18) : Colors.transparent,
                                  border: active
                                      ? Border.all(color: LiquidGlassColors.accent.withOpacity(0.32), width: 1)
                                      : null,
                                ),
                                child: Column(
                                  mainAxisAlignment: MainAxisAlignment.center,
                                  children: [
                                    Icon(items[i].$2, size: 20, color: color),
                                    const SizedBox(height: 2),
                                    Text(
                                      items[i].$1,
                                      style: TextStyle(fontSize: 10.5, fontWeight: FontWeight.w600, color: color),
                                      maxLines: 1,
                                      overflow: TextOverflow.ellipsis,
                                    ),
                                  ],
                                ),
                              ),
                            ),
                          );
                        }),
                      ),
                    ],
                  ),
                ),
              ),
            ),
          ),
        );
      },
    );
  }
}
