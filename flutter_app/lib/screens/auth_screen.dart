import 'package:flutter/material.dart';
import '../state/mess_controller.dart';
import '../theme/liquid_glass_theme.dart';

class AuthAndOnboardingScreen extends StatefulWidget {
  final MessController controller;
  const AuthAndOnboardingScreen({super.key, required this.controller});

  @override
  State<AuthAndOnboardingScreen> createState() => _AuthAndOnboardingScreenState();
}

class _AuthAndOnboardingScreenState extends State<AuthAndOnboardingScreen> {
  bool isRegister = false;
  final emailCtrl = TextEditingController();
  final passCtrl = TextEditingController();
  final nameCtrl = TextEditingController();
  final phoneCtrl = TextEditingController();
  final messNameCtrl = TextEditingController();
  final inviteCtrl = TextEditingController();

  @override
  void dispose() {
    emailCtrl.dispose();
    passCtrl.dispose();
    nameCtrl.dispose();
    phoneCtrl.dispose();
    messNameCtrl.dispose();
    inviteCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    return LiquidGlassScaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(20),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 420),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  const Center(child: LiquidGlassLogoBadge(size: 72)),
                  const SizedBox(height: 14),
                  const Text(
                    'MessMate',
                    textAlign: TextAlign.center,
                    style: TextStyle(fontSize: 28, fontWeight: FontWeight.w800, letterSpacing: -0.5),
                  ),
                  const SizedBox(height: 4),
                  Text(
                    c.needsProfile
                        ? 'আপনার প্রোফাইল সম্পূর্ণ করুন'
                        : (c.needsWorkspace ? 'নতুন মেস তৈরি বা জয়েন করুন' : 'স্মার্ট মেস ম্যানেজমেন্ট ও বাংলা এআই'),
                    textAlign: TextAlign.center,
                    style: TextStyle(color: Theme.of(context).colorScheme.onSurfaceVariant, fontSize: 13),
                  ),
                  const SizedBox(height: 22),
                  if (c.toastMessage != null) ...[
                    LiquidGlassCard(
                      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
                      child: Text(c.toastMessage!, style: const TextStyle(color: LiquidGlassColors.accent, fontSize: 13)),
                    ),
                    const SizedBox(height: 12),
                  ],
                  if (!c.isLoggedIn) ...[
                    LiquidGlassCard(
                      elevated: true,
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          TextField(
                            controller: emailCtrl,
                            keyboardType: TextInputType.emailAddress,
                            decoration: const InputDecoration(labelText: 'ইমেইল', border: OutlineInputBorder()),
                          ),
                          const SizedBox(height: 12),
                          TextField(
                            controller: passCtrl,
                            obscureText: true,
                            decoration: const InputDecoration(labelText: 'পাসওয়ার্ড', border: OutlineInputBorder()),
                          ),
                          const SizedBox(height: 16),
                          FilledButton(
                            onPressed: c.busy ? null : () => c.signInEmail(emailCtrl.text, passCtrl.text, isRegister),
                            style: FilledButton.styleFrom(
                              backgroundColor: LiquidGlassColors.accentDeep,
                              padding: const EdgeInsets.symmetric(vertical: 14),
                              shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                            ),
                            child: Text(isRegister ? 'অ্যাকাউন্ট তৈরি করুন' : 'লগইন করুন'),
                          ),
                          const SizedBox(height: 10),
                          OutlinedButton.icon(
                            onPressed: c.busy ? null : c.signInWithGoogle,
                            icon: const Icon(Icons.g_mobiledata_rounded, size: 24),
                            label: const Text('Google দিয়ে লগইন'),
                            style: OutlinedButton.styleFrom(
                              padding: const EdgeInsets.symmetric(vertical: 12),
                              shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                            ),
                          ),
                          TextButton(
                            onPressed: () => setState(() => isRegister = !isRegister),
                            child: Text(isRegister ? 'আগে থেকেই অ্যাকাউন্ট আছে? লগইন' : 'নতুন অ্যাকাউন্ট তৈরি করুন'),
                          ),
                        ],
                      ),
                    ),
                  ] else if (c.needsProfile) ...[
                    LiquidGlassCard(
                      elevated: true,
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          TextField(
                            controller: nameCtrl,
                            decoration: const InputDecoration(labelText: 'আপনার পুরো নাম', border: OutlineInputBorder()),
                          ),
                          const SizedBox(height: 12),
                          TextField(
                            controller: phoneCtrl,
                            keyboardType: TextInputType.phone,
                            decoration: const InputDecoration(labelText: 'ফোন নম্বর', border: OutlineInputBorder()),
                          ),
                          const SizedBox(height: 16),
                          FilledButton(
                            onPressed: c.busy ? null : () => c.saveProfile(nameCtrl.text, phoneCtrl.text),
                            child: const Text('সেভ করে এগিয়ে যান'),
                          ),
                          TextButton(onPressed: c.signOut, child: const Text('লগআউট')),
                        ],
                      ),
                    ),
                  ] else ...[
                    LiquidGlassCard(
                      elevated: true,
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          const Text('নতুন মেস খুলুন', style: TextStyle(fontWeight: FontWeight.bold)),
                          const SizedBox(height: 8),
                          TextField(
                            controller: messNameCtrl,
                            decoration: const InputDecoration(labelText: 'মেসের নাম (যেমন: Green Mansion)', border: OutlineInputBorder()),
                          ),
                          const SizedBox(height: 10),
                          FilledButton(
                            onPressed: c.busy ? null : () => c.createMess(messNameCtrl.text),
                            child: const Text('মেস তৈরি করুন (Admin)'),
                          ),
                          const Divider(height: 28),
                          const Text('ইনভাইট কোড দিয়ে জয়েন করুন', style: TextStyle(fontWeight: FontWeight.bold)),
                          const SizedBox(height: 8),
                          TextField(
                            controller: inviteCtrl,
                            decoration: const InputDecoration(labelText: '৬ সংখ্যার কোড', border: OutlineInputBorder()),
                          ),
                          const SizedBox(height: 10),
                          OutlinedButton(
                            onPressed: c.busy ? null : () => c.joinMess(inviteCtrl.text),
                            child: const Text('মেসে জয়েন করুন (Member)'),
                          ),
                          TextButton(onPressed: c.signOut, child: const Text('লগআউট')),
                        ],
                      ),
                    ),
                  ],
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}
