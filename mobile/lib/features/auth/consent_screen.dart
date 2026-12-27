import 'package:material_ui/material_ui.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import '../../core/locale_state.dart';
import '../../core/theme.dart';

class ConsentScreen extends StatefulWidget {
  const ConsentScreen({super.key});

  @override
  State<ConsentScreen> createState() => _ConsentScreenState();
}

class _ConsentScreenState extends State<ConsentScreen> {
  bool _consent = false;
  bool _age = false;

  Widget _point(IconData icon, String text) => Padding(
        padding: const EdgeInsets.only(bottom: 14),
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Container(
              width: 40,
              height: 40,
              decoration: BoxDecoration(
                color: KColors.green.withValues(alpha: 0.12),
                borderRadius: BorderRadius.circular(12),
              ),
              child: Icon(icon, color: KColors.green, size: 22),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Padding(
                padding: const EdgeInsets.only(top: 2),
                child: Text(
                  text,
                  style: const TextStyle(fontSize: 16, height: 1.35),
                ),
              ),
            ),
          ],
        ),
      );

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    return Scaffold(
      appBar: AppBar(
        title: Text(t.consent_title),
        actions: [
          IconButton(
            icon: const Icon(Icons.language),
            onPressed: () => context.read<LocaleState>().toggle(),
          ),
        ],
      ),
      body: ListView(
        padding: const EdgeInsets.all(20),
        children: [
          Text(
            t.consent_intro,
            style: const TextStyle(
              fontSize: 18,
              fontWeight: FontWeight.w700,
              color: KColors.soil,
            ),
          ),
          const SizedBox(height: 18),
          _point(Icons.badge_outlined, t.consent_point_1),
          _point(Icons.phone_locked_outlined, t.consent_point_2),
          _point(Icons.payments_outlined, t.consent_point_3),
          _point(Icons.delete_outline, t.consent_point_4),
          const SizedBox(height: 8),
          CheckboxListTile(
            value: _consent,
            onChanged: (v) => setState(() => _consent = v ?? false),
            activeColor: KColors.green,
            controlAffinity: ListTileControlAffinity.leading,
            contentPadding: EdgeInsets.zero,
            title: Text(t.auth_consent),
          ),
          CheckboxListTile(
            value: _age,
            onChanged: (v) => setState(() => _age = v ?? false),
            activeColor: KColors.green,
            controlAffinity: ListTileControlAffinity.leading,
            contentPadding: EdgeInsets.zero,
            title: Text(t.auth_age),
          ),
          const SizedBox(height: 16),
          ElevatedButton(
            onPressed: (_consent && _age)
                ? () => context.push('/register', extra: true)
                : null,
            child: Text(t.consent_continue),
          ),
          const SizedBox(height: 24),
        ],
      ),
    );
  }
}