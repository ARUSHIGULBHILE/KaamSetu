import 'package:material_ui/material_ui.dart';
import 'package:url_launcher/url_launcher.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import '../../core/config.dart';
import '../../core/theme.dart';

class HelpScreen extends StatelessWidget {
  const HelpScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final items = [
      (t.help_faq_apply_q, t.help_faq_apply_a),
      (t.help_faq_phone_q, t.help_faq_phone_a),
      (t.help_faq_pay_q, t.help_faq_pay_a),
      (t.help_faq_report_q, t.help_faq_report_a),
    ];
    return Scaffold(
      appBar: AppBar(title: Text(t.help_title)),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          for (final item in items)
            Container(
              margin: const EdgeInsets.only(bottom: 12),
              decoration: BoxDecoration(
                color: Colors.white,
                borderRadius: BorderRadius.circular(18),
              ),
              child: Theme(
                data: Theme.of(context)
                    .copyWith(dividerColor: Colors.transparent),
                child: ExpansionTile(
                  leading:
                      const Icon(Icons.help_outline, color: KColors.green),
                  title: Text(
                    item.$1,
                    style: const TextStyle(fontWeight: FontWeight.w700),
                  ),
                  childrenPadding:
                      const EdgeInsets.fromLTRB(16, 0, 16, 16),
                  expandedAlignment: Alignment.centerLeft,
                  children: [Text(item.$2)],
                ),
              ),
            ),
          const SizedBox(height: 8),
          ElevatedButton.icon(
            onPressed: () =>
                launchUrl(Uri(scheme: 'tel', path: Config.supportPhone)),
            icon: const Icon(Icons.call),
            label: Text('${t.help_call_support}  ${Config.supportPhone}'),
          ),
        ],
      ),
    );
  }
}