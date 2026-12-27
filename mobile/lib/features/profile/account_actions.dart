import 'package:material_ui/material_ui.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import '../../core/api_error.dart';
import '../../core/auth_state.dart';
import '../../core/theme.dart';

class AccountActions extends StatelessWidget {
  const AccountActions({super.key});

  Future<void> _delete(BuildContext context) async {
    final t = AppLocalizations.of(context)!;
    final auth = context.read<AuthState>();
    final messenger = ScaffoldMessenger.of(context);
    final ok = await showDialog<bool>(
      context: context,
      builder: (d) => AlertDialog(
        title: Text(t.account_delete),
        content: Text(t.account_delete_confirm),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(d, false),
            child: Text(t.common_no),
          ),
          TextButton(
            onPressed: () => Navigator.pop(d, true),
            child: Text(
              t.common_yes,
              style: TextStyle(color: Colors.red.shade700),
            ),
          ),
        ],
      ),
    );
    if (ok != true) return;
    try {
      await auth.deleteAccount();
      messenger.showSnackBar(SnackBar(content: Text(t.account_deleted)));
    } on ApiError {
      messenger
          .showSnackBar(SnackBar(content: Text(t.common_something_wrong)));
    }
  }

  Widget _tile(IconData icon, String label, VoidCallback onTap,
      {Color? color}) {
    return ListTile(
      leading: Icon(icon, color: color ?? KColors.green),
      title: Text(
        label,
        style: TextStyle(fontWeight: FontWeight.w600, color: color),
      ),
      trailing: const Icon(Icons.chevron_right),
      onTap: onTap,
    );
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    return Container(
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(20),
      ),
      child: Column(
        children: [
          _tile(Icons.lock_reset, t.account_change_password,
              () => context.push('/change-password')),
          const Divider(height: 1),
          _tile(Icons.help_outline, t.help_title,
              () => context.push('/help')),
          const Divider(height: 1),
          _tile(
            Icons.delete_outline,
            t.account_delete,
            () => _delete(context),
            color: Colors.red.shade700,
          ),
        ],
      ),
    );
  }
}