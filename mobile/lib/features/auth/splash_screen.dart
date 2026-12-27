import 'package:material_ui/material_ui.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import '../../core/auth_state.dart';
import '../../core/locale_state.dart';
import '../../core/theme.dart';

class SplashScreen extends StatefulWidget {
  const SplashScreen({super.key});

  @override
  State<SplashScreen> createState() => _SplashScreenState();
}

class _SplashScreenState extends State<SplashScreen> {
  @override
  void initState() {
    super.initState();
    _next(context.read<AuthState>(), context.read<LocaleState>());
  }

  Future<void> _next(AuthState auth, LocaleState locale) async {
    await Future.delayed(const Duration(milliseconds: 2000));
    while (auth.loading) {
      await Future.delayed(const Duration(milliseconds: 100));
    }
    if (!mounted) return;
    if (!auth.isLoggedIn && !locale.chosen) {
      context.go('/language');
      return;
    }
    context.go(auth.isLoggedIn ? '/home' : '/login');
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    return Scaffold(
      body: Container(
        width: double.infinity,
        decoration: const BoxDecoration(
          gradient: LinearGradient(
            begin: Alignment.topCenter,
            end: Alignment.bottomCenter,
            colors: [KColors.greenDark, KColors.green],
          ),
        ),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Container(
              padding: const EdgeInsets.all(24),
              decoration: const BoxDecoration(
                color: KColors.cream,
                shape: BoxShape.circle,
              ),
              child: const Icon(Icons.agriculture,
                  size: 72, color: KColors.green),
            ),
            const SizedBox(height: 24),
            const Text(
              'KaamSetu',
              style: TextStyle(
                fontSize: 38,
                fontWeight: FontWeight.bold,
                color: KColors.cream,
                letterSpacing: 1,
              ),
            ),
            const SizedBox(height: 8),
            Text(
              t.app_tagline,
              style: const TextStyle(fontSize: 18, color: KColors.wheat),
            ),
            const SizedBox(height: 40),
            const CircularProgressIndicator(color: KColors.wheat),
          ],
        ),
      ),
    );
  }
}