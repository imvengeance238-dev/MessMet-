import 'dart:ui';
import 'package:flutter/material.dart';

class LiquidGlassColors {
  // Deep Neutral Charcoal Dark (Apple-style neutral dark, zero teal mud)
  static const Color darkBgTop = Color(0xFF141416);
  static const Color darkBgBottom = Color(0xFF1C1C1E);
  static const Color darkGlass = Color(0xCC242428);
  static const Color darkGlassElevated = Color(0xD92C2C30);
  static const Color darkBorderTop = Color(0x3DFFFFFF);
  static const Color darkBorderBottom = Color(0x12FFFFFF);

  // Clean Frosted Light
  static const Color lightBgTop = Color(0xFFF2F4F7);
  static const Color lightBgBottom = Color(0xFFE5E9F0);
  static const Color lightGlass = Color(0xCCFFFFFF);
  static const Color lightGlassElevated = Color(0xE6FFFFFF);
  static const Color lightBorderTop = Color(0xCCFFFFFF);
  static const Color lightBorderBottom = Color(0x220F172A);

  static const Color accent = Color(0xFF2DD4BF);
  static const Color accentDeep = Color(0xFF0F766E);
  static const Color positive = Color(0xFF34D399);
  static const Color warning = Color(0xFFFBBF24);
  static const Color negative = Color(0xFFF87171);
}

class LiquidGlassTheme {
  static ThemeData dark() {
    return ThemeData(
      useMaterial3: true,
      brightness: Brightness.dark,
      scaffoldBackgroundColor: LiquidGlassColors.darkBgTop,
      colorScheme: const ColorScheme.dark(
        primary: LiquidGlassColors.accent,
        secondary: Color(0xFF38BDF8),
        surface: LiquidGlassColors.darkGlass,
        onSurface: Color(0xFFF5F5F7),
        onSurfaceVariant: Color(0xFFA1A1AA),
        error: LiquidGlassColors.negative,
      ),
      fontFamily: 'Roboto',
      appBarTheme: const AppBarTheme(
        backgroundColor: Colors.transparent,
        elevation: 0,
        scrolledUnderElevation: 0,
        foregroundColor: Color(0xFFF5F5F7),
      ),
    );
  }

  static ThemeData light() {
    return ThemeData(
      useMaterial3: true,
      brightness: Brightness.light,
      scaffoldBackgroundColor: LiquidGlassColors.lightBgTop,
      colorScheme: const ColorScheme.light(
        primary: LiquidGlassColors.accentDeep,
        secondary: Color(0xFF0284C7),
        surface: LiquidGlassColors.lightGlass,
        onSurface: Color(0xFF111827),
        onSurfaceVariant: Color(0xFF6B7280),
        error: Color(0xFFDC2626),
      ),
      fontFamily: 'Roboto',
      appBarTheme: const AppBarTheme(
        backgroundColor: Colors.transparent,
        elevation: 0,
        scrolledUnderElevation: 0,
        foregroundColor: Color(0xFF111827),
      ),
    );
  }
}

class AnimatedCardRegistry extends InheritedWidget {
  final Set<String> seenKeys;
  const AnimatedCardRegistry({super.key, required this.seenKeys, required super.child});

  static Set<String>? maybeOf(BuildContext context) {
    return context.dependOnInheritedWidgetOfExactType<AnimatedCardRegistry>()?.seenKeys;
  }

  @override
  bool updateShouldNotify(AnimatedCardRegistry oldWidget) => seenKeys != oldWidget.seenKeys;
}

class LiquidGlassScaffold extends StatelessWidget {
  final PreferredSizeWidget? appBar;
  final Widget body;
  final Widget? bottomOverlay;
  final bool extendBody;

  const LiquidGlassScaffold({
    super.key,
    this.appBar,
    required this.body,
    this.bottomOverlay,
    this.extendBody = true,
  });

  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    return Container(
      decoration: BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: isDark
              ? const [LiquidGlassColors.darkBgTop, LiquidGlassColors.darkBgBottom]
              : const [LiquidGlassColors.lightBgTop, LiquidGlassColors.lightBgBottom],
        ),
      ),
      child: Stack(
        children: [
          // Subtle neutral-charcoal ambient depth orbs for refractive glass
          Positioned(
            top: -50,
            right: -40,
            child: Container(
              width: 240,
              height: 240,
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                gradient: RadialGradient(
                  colors: [
                    LiquidGlassColors.accent.withOpacity(isDark ? 0.08 : 0.14),
                    Colors.transparent,
                  ],
                ),
              ),
            ),
          ),
          Positioned(
            bottom: 60,
            left: -60,
            child: Container(
              width: 260,
              height: 260,
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                gradient: RadialGradient(
                  colors: [
                    const Color(0xFF38BDF8).withOpacity(isDark ? 0.06 : 0.10),
                    Colors.transparent,
                  ],
                ),
              ),
            ),
          ),
          Scaffold(
            backgroundColor: Colors.transparent,
            extendBody: extendBody,
            appBar: appBar,
            body: body,
          ),
          if (bottomOverlay != null) bottomOverlay!,
        ],
      ),
    );
  }
}

class LiquidGlassLogoBadge extends StatelessWidget {
  final double size;
  const LiquidGlassLogoBadge({super.key, this.size = 44});

  @override
  Widget build(BuildContext context) {
    return Container(
      width: size,
      height: size,
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(size * 0.28),
        gradient: const LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: [Color(0xFF2DD4BF), Color(0xFF0F766E)],
        ),
        border: Border.all(color: Colors.white.withOpacity(0.32), width: 1.2),
        boxShadow: [
          BoxShadow(
            color: LiquidGlassColors.accent.withOpacity(0.28),
            blurRadius: 18,
            offset: const Offset(0, 6),
          ),
        ],
      ),
      child: Icon(Icons.restaurant_menu_rounded, color: Colors.white, size: size * 0.52),
    );
  }
}

class LiquidGlassCard extends StatefulWidget {
  final Widget child;
  final EdgeInsetsGeometry padding;
  final double borderRadius;
  final bool elevated;
  final VoidCallback? onTap;
  final String? animateKey;
  final Object? heroTag;

  const LiquidGlassCard({
    super.key,
    required this.child,
    this.padding = const EdgeInsets.all(16),
    this.borderRadius = 22,
    this.elevated = false,
    this.onTap,
    this.animateKey,
    this.heroTag,
  });

  @override
  State<LiquidGlassCard> createState() => _LiquidGlassCardState();
}

class _LiquidGlassCardState extends State<LiquidGlassCard> with SingleTickerProviderStateMixin {
  late final AnimationController _enterCtrl;
  late final Animation<double> _enterCurve;
  Alignment? _pointerAlign;
  bool _pressed = false;
  bool _alreadyAnimated = false;

  @override
  void initState() {
    super.initState();
    _enterCtrl = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 340),
    );
    _enterCurve = CurvedAnimation(parent: _enterCtrl, curve: Curves.easeOutCubic);
  }

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    if (!_alreadyAnimated) {
      final seen = AnimatedCardRegistry.maybeOf(context);
      final k = widget.animateKey ?? widget.key?.toString();
      if (k != null && seen != null && seen.contains(k)) {
        _enterCtrl.value = 1.0;
        _alreadyAnimated = true;
      } else {
        if (k != null) seen?.add(k);
        _alreadyAnimated = true;
        _enterCtrl.forward();
      }
    }
  }

  @override
  void dispose() {
    _enterCtrl.dispose();
    super.dispose();
  }

  void _updatePointer(Offset localPos, Size size) {
    if (size.width <= 0 || size.height <= 0) return;
    final nx = ((localPos.dx / size.width) * 2 - 1).clamp(-1.0, 1.0);
    final ny = ((localPos.dy / size.height) * 2 - 1).clamp(-1.0, 1.0);
    setState(() {
      _pointerAlign = Alignment(nx, ny);
    });
  }

  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    final bg = widget.elevated
        ? (isDark ? LiquidGlassColors.darkGlassElevated : LiquidGlassColors.lightGlassElevated)
        : (isDark ? LiquidGlassColors.darkGlass : LiquidGlassColors.lightGlass);
    final topRim = isDark ? LiquidGlassColors.darkBorderTop : LiquidGlassColors.lightBorderTop;
    final radius = BorderRadius.circular(widget.borderRadius);

    final double tiltX = (_pointerAlign?.y ?? 0) * -0.025;
    final double tiltY = (_pointerAlign?.x ?? 0) * 0.025;

    Widget cardBody = AnimatedScale(
      scale: _pressed ? 0.972 : 1.0,
      duration: const Duration(milliseconds: 140),
      curve: Curves.easeOutCubic,
      child: Transform(
        alignment: Alignment.center,
        transform: Matrix4.identity()
          ..setEntry(3, 2, 0.0012)
          ..rotateX(_pressed ? tiltX : 0)
          ..rotateY(_pressed ? tiltY : 0),
        child: ClipRRect(
          borderRadius: radius,
          child: BackdropFilter(
            filter: ImageFilter.blur(sigmaX: 20, sigmaY: 20),
            child: Container(
              decoration: BoxDecoration(
                borderRadius: radius,
                color: bg,
                border: Border.all(color: topRim.withOpacity(isDark ? 0.22 : 0.75), width: 1.05),
                gradient: LinearGradient(
                  begin: Alignment.topCenter,
                  end: Alignment.bottomCenter,
                  colors: [
                    Colors.white.withOpacity(isDark ? 0.075 : 0.65),
                    bg,
                    Colors.black.withOpacity(isDark ? 0.14 : 0.02),
                  ],
                ),
                boxShadow: [
                  BoxShadow(
                    color: Colors.black.withOpacity(isDark ? 0.34 : 0.08),
                    blurRadius: 20,
                    offset: const Offset(0, 8),
                  ),
                ],
              ),
              child: Stack(
                children: [
                  if (_pointerAlign != null)
                    Positioned.fill(
                      child: IgnorePointer(
                        child: DecoratedBox(
                          decoration: BoxDecoration(
                            borderRadius: radius,
                            gradient: RadialGradient(
                              center: _pointerAlign!,
                              radius: 1.15,
                              colors: [
                                Colors.white.withOpacity(isDark ? 0.14 : 0.32),
                                Colors.transparent,
                              ],
                            ),
                          ),
                        ),
                      ),
                    ),
                  // Top specular inner hairline
                  Positioned(
                    top: 0,
                    left: 14,
                    right: 14,
                    height: 1,
                    child: DecoratedBox(
                      decoration: BoxDecoration(
                        gradient: LinearGradient(
                          colors: [Colors.transparent, topRim, Colors.transparent],
                        ),
                      ),
                    ),
                  ),
                  Padding(
                    padding: widget.padding,
                    child: widget.child,
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );

    if (widget.onTap != null) {
      cardBody = LayoutBuilder(
        builder: (ctx, constraints) => Listener(
          onPointerDown: (e) {
            setState(() => _pressed = true);
            _updatePointer(e.localPosition, ctx.size ?? Size.zero);
          },
          onPointerMove: (e) {
            if (_pressed) _updatePointer(e.localPosition, ctx.size ?? Size.zero);
          },
          onPointerUp: (_) => setState(() {
            _pressed = false;
            _pointerAlign = null;
          }),
          onPointerCancel: (_) => setState(() {
            _pressed = false;
            _pointerAlign = null;
          }),
          child: GestureDetector(
            onTap: widget.onTap,
            behavior: HitTestBehavior.opaque,
            child: cardBody,
          ),
        ),
      );
    }

    if (widget.heroTag != null) {
      cardBody = Hero(
        tag: widget.heroTag!,
        createRectTween: (begin, end) => MaterialRectArcTween(begin: begin, end: end),
        child: Material(type: MaterialType.transparency, child: cardBody),
      );
    }

    return AnimatedBuilder(
      animation: _enterCurve,
      builder: (context, child) {
        final v = _enterCurve.value;
        return Opacity(
          opacity: (0.4 + 0.6 * v).clamp(0.0, 1.0),
          child: Transform.translate(
            offset: Offset(0, (1 - v) * 28),
            child: Transform.scale(
              scale: 0.96 + 0.04 * v,
              child: child,
            ),
          ),
        );
      },
      child: cardBody,
    );
  }
}

/// Opens a Hero-morphed 3D Liquid Glass popup directly from a tapped card/button rect
Future<T?> showLiquidMorphPopup<T>({
  required BuildContext context,
  required Object heroTag,
  required WidgetBuilder builder,
}) {
  return Navigator.of(context).push<T>(
    PageRouteBuilder<T>(
      opaque: false,
      barrierDismissible: true,
      barrierColor: Colors.black.withOpacity(0.54),
      transitionDuration: const Duration(milliseconds: 300),
      reverseTransitionDuration: const Duration(milliseconds: 240),
      pageBuilder: (ctx, anim, _) {
        return FadeTransition(
          opacity: CurvedAnimation(parent: anim, curve: Curves.easeOutCubic),
          child: GestureDetector(
            onTap: () => Navigator.of(ctx).pop(),
            behavior: HitTestBehavior.opaque,
            child: SafeArea(
              child: Center(
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 24),
                  child: GestureDetector(
                    onTap: () {},
                    child: Hero(
                      tag: heroTag,
                      createRectTween: (begin, end) => MaterialRectArcTween(begin: begin, end: end),
                      child: Material(
                        type: MaterialType.transparency,
                        child: ClipRRect(
                          borderRadius: BorderRadius.circular(28),
                          child: BackdropFilter(
                            filter: ImageFilter.blur(sigmaX: 28, sigmaY: 28),
                            child: Container(
                              constraints: const BoxConstraints(maxWidth: 420),
                              decoration: BoxDecoration(
                                borderRadius: BorderRadius.circular(28),
                                color: Theme.of(ctx).brightness == Brightness.dark
                                    ? const Color(0xE626262A)
                                    : const Color(0xF2FFFFFF),
                                border: Border.all(color: Colors.white.withOpacity(0.24), width: 1.2),
                                boxShadow: [
                                  BoxShadow(
                                    color: Colors.black.withOpacity(0.42),
                                    blurRadius: 32,
                                    offset: const Offset(0, 14),
                                  ),
                                ],
                              ),
                              padding: const EdgeInsets.all(18),
                              child: builder(ctx),
                            ),
                          ),
                        ),
                      ),
                    ),
                  ),
                ),
              ),
            ),
          ),
        );
      },
    ),
  );
}
