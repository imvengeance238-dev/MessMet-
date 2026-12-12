import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:supabase_flutter/supabase_flutter.dart';
import 'theme/liquid_glass_theme.dart';
import 'state/mess_controller.dart';
import 'screens/auth_screen.dart';
import 'screens/home_shell.dart';

const String kSupabaseUrl = 'https://tnimyagmyzpqeocirlwp.supabase.co';
const String kSupabaseAnonKey = 'sb_publishable_GGxylwJA8BdHAARyytOk-Q_t0fh9pXk';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  SystemChrome.setEnabledSystemUIMode(SystemUiMode.edgeToEdge);
  SystemChrome.setSystemUIOverlayStyle(const SystemUiOverlayStyle(
    statusBarColor: Colors.transparent,
    systemNavigationBarColor: Colors.transparent,
    statusBarIconBrightness: Brightness.light,
    systemNavigationBarIconBrightness: Brightness.light,
  ));

  await Supabase.initialize(
    url: kSupabaseUrl,
    anonKey: kSupabaseAnonKey,
  );

  runApp(const MessMateFlutterApp());
}

class MessMateFlutterApp extends StatefulWidget {
  const MessMateFlutterApp({super.key});

  @override
  State<MessMateFlutterApp> createState() => _MessMateFlutterAppState();
}

class _MessMateFlutterAppState extends State<MessMateFlutterApp> {
  final MessController controller = MessController();

  @override
  void initState() {
    super.initState();
    controller.bootstrap();
  }

  @override
  void dispose() {
    controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return AnimatedBuilder(
      animation: controller,
      builder: (context, _) {
        return MaterialApp(
          title: 'MessMate',
          debugShowCheckedModeBanner: false,
          themeMode: controller.themeMode,
          theme: LiquidGlassTheme.light(),
          darkTheme: LiquidGlassTheme.dark(),
          home: _RootRouter(key: const ValueKey('root_router'), controller: controller),
        );
      },
    );
  }
}

class _RootRouter extends StatelessWidget {
  final MessController controller;
  const _RootRouter({super.key, required this.controller});

  @override
  Widget build(BuildContext context) {
    if (controller.bootstrapping) {
      return const LiquidGlassScaffold(
        body: Center(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              LiquidGlassLogoBadge(size: 84),
              SizedBox(height: 18),
              Text(
                'MessMate',
                style: TextStyle(fontSize: 24, fontWeight: FontWeight.w700, letterSpacing: -0.4),
              ),
              SizedBox(height: 14),
              SizedBox(
                width: 24,
                height: 24,
                child: CircularProgressIndicator(strokeWidth: 2.2, color: LiquidGlassColors.accent),
              ),
            ],
          ),
        ),
      );
    }
    if (!controller.isLoggedIn || controller.needsProfile || controller.needsWorkspace) {
      return AuthAndOnboardingScreen(controller: controller);
    }
    return HomeShellScreen(controller: controller);
  }
}
