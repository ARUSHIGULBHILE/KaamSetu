import 'package:material_ui/material_ui.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import '../../core/api_error.dart';
import '../../core/auth_state.dart';
import '../../core/theme.dart';

class ChangePasswordScreen extends StatefulWidget {
  const ChangePasswordScreen({super.key});

  @override
  State<ChangePasswordScreen> createState() => _ChangePasswordScreenState();
}

class _ChangePasswordScreenState extends State<ChangePasswordScreen> {
  final _form = GlobalKey<FormState>();
  final _old = TextEditingController();
  final _new = TextEditingController();
  final _confirm = TextEditingController();
  bool _busy = false;
  String? _error;

  @override
  void dispose() {
    _old.dispose();
    _new.dispose();
    _confirm.dispose();
    super.dispose();
  }

  String _message(AppLocalizations t, ApiError e) {
    switch (e.code) {
      case 'UNAUTHORIZED':
      case 'FORBIDDEN':
        return t.account_wrong_old;
      case 'VALIDATION_FAILED':
        return t.account_password_short;
      case 'TIMEOUT':
        return t.common_server_waking;
      case 'NETWORK':
        return t.common_no_network;
      default:
        return t.common_something_wrong;
    }
  }

  Future<void> _submit(bool forced) async {
    final t = AppLocalizations.of(context)!;
    if (!_form.currentState!.validate()) return;
    final auth = context.read<AuthState>();
    final messenger = ScaffoldMessenger.of(context);
    final router = GoRouter.of(context);
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      await auth.changePassword(_old.text, _new.text);
      messenger
          .showSnackBar(SnackBar(content: Text(t.account_password_changed)));
      if (forced) {
        router.go('/home');
      } else {
        router.pop();
      }
    } on ApiError catch (e) {
      if (mounted) setState(() => _error = _message(t, e));
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Widget _field(TextEditingController c, String label,
      String? Function(String?) validator) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 14),
      child: TextFormField(
        controller: c,
        obscureText: true,
        decoration: InputDecoration(
          labelText: label,
          prefixIcon: const Icon(Icons.lock_outline),
        ),
        validator: validator,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final forced = context.watch<AuthState>().user?.mustChangePassword == true;
    return Scaffold(
      appBar: AppBar(
        title: Text(t.account_change_password),
        automaticallyImplyLeading: !forced,
        actions: [
          if (forced)
            IconButton(
              icon: const Icon(Icons.logout),
              onPressed: () => context.read<AuthState>().logout(),
            ),
        ],
      ),
      body: Form(
        key: _form,
        child: ListView(
          padding: const EdgeInsets.all(20),
          children: [
            if (forced)
              Container(
                margin: const EdgeInsets.only(bottom: 18),
                padding: const EdgeInsets.all(14),
                decoration: BoxDecoration(
                  color: KColors.wheat.withValues(alpha: 0.25),
                  borderRadius: BorderRadius.circular(16),
                ),
                child: Row(
                  children: [
                    const Icon(Icons.info_outline, color: KColors.soil),
                    const SizedBox(width: 10),
                    Expanded(child: Text(t.account_must_change)),
                  ],
                ),
              ),
            _field(
              _old,
              t.account_old_password,
              (v) => (v == null || v.isEmpty) ? t.auth_required : null,
            ),
            _field(
              _new,
              t.account_new_password,
              (v) => (v == null || v.length < 6)
                  ? t.account_password_short
                  : null,
            ),
            _field(
              _confirm,
              t.account_confirm_password,
              (v) => v != _new.text ? t.account_password_mismatch : null,
            ),
            if (_error != null) ...[
              Text(
                _error!,
                style: TextStyle(color: Theme.of(context).colorScheme.error),
              ),
              const SizedBox(height: 12),
            ],
            const SizedBox(height: 8),
            ElevatedButton(
              onPressed: _busy ? null : () => _submit(forced),
              child: _busy
                  ? const SizedBox(
                      height: 24,
                      width: 24,
                      child: CircularProgressIndicator(
                        strokeWidth: 2,
                        color: Colors.white,
                      ),
                    )
                  : Text(t.profile_save),
            ),
          ],
        ),
      ),
    );
  }
}