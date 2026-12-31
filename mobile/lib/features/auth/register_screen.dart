import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import '../../core/api_error.dart';
import '../../core/auth_state.dart';
import '../../core/locale_state.dart';
import '../../core/theme.dart';

class RegisterScreen extends StatefulWidget {
  final bool consentAccepted;
  const RegisterScreen({super.key, this.consentAccepted = false});

  @override
  State<RegisterScreen> createState() => _RegisterScreenState();
}

class _RegisterScreenState extends State<RegisterScreen> {
  final _form = GlobalKey<FormState>();
  final _name = TextEditingController();
  final _phone = TextEditingController();
  final _password = TextEditingController();
  final _district = TextEditingController();
  final _taluka = TextEditingController();
  final _village = TextEditingController();
  final _invite = TextEditingController();

  String _role = 'WORKER';
  late bool _consent = widget.consentAccepted;
  late bool _age = widget.consentAccepted;
  bool _busy = false;
  String? _error;

  @override
  void dispose() {
    for (final c in [
      _name, _phone, _password, _district, _taluka, _village, _invite,
    ]) {
      c.dispose();
    }
    super.dispose();
  }

  String _message(ApiError e) {
    final t = AppLocalizations.of(context)!;
    switch (e.code) {
      case 'PHONE_TAKEN':
        return t.auth_phone_taken;
      case 'INVALID_INVITE':
        return t.auth_invite_invalid;
      case 'CONSENT_REQUIRED':
        return e.message.trim().isNotEmpty
            ? e.message
            : t.auth_consent_required;
      case 'VALIDATION_FAILED':
        return e.message.trim().isNotEmpty
            ? e.message
            : t.common_something_wrong;
      case 'TIMEOUT':
        return t.common_server_waking;
      case 'NETWORK':
        return t.common_no_network;
      default:
          return (e.code != 'UNKNOWN' && e.message.isNotEmpty)
            ? e.message
            : t.common_something_wrong;
    }
  }

  Future<void> _submit() async {
    final t = AppLocalizations.of(context)!;
    if (!_form.currentState!.validate()) return;
    if (!_consent || !_age) {
      setState(() => _error = t.auth_consent_required);
      return;
    }
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      await context.read<AuthState>().register({
        'name': _name.text.trim(),
        'phone': _phone.text.trim(),
        'password': _password.text,
        'role': _role,
        'district': _district.text.trim(),
        'taluka': _taluka.text.trim(),
        'village': _village.text.trim(),
        'inviteCode': _invite.text.trim(),
        if (_consent) 'consentVersion': 'v1.0',
        'ageConfirmed': _age,
      });
    } on ApiError catch (e) {
      if (mounted) setState(() => _error = _message(e));
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Widget _field(
    TextEditingController c,
    String label,
    IconData icon, {
    TextInputType? type,
    bool obscure = false,
    String? Function(String?)? validator,
  }) {
    final t = AppLocalizations.of(context)!;
    return Padding(
      padding: const EdgeInsets.only(bottom: 14),
      child: TextFormField(
        controller: c,
        keyboardType: type,
        obscureText: obscure,
        decoration: InputDecoration(
          labelText: label,
          prefixIcon: Icon(icon),
        ),
        validator: validator ??
            (v) => (v == null || v.trim().isEmpty) ? t.auth_required : null,
      ),
    );
  }

  Widget _roleChip(String value, String label, IconData icon) {
    final selected = _role == value;
    return Expanded(
      child: GestureDetector(
        onTap: () => setState(() => _role = value),
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 200),
          padding: const EdgeInsets.symmetric(vertical: 16),
          decoration: BoxDecoration(
            color: selected ? KColors.green : Colors.white,
            borderRadius: BorderRadius.circular(16),
            border: Border.all(
              color: selected ? KColors.green : const Color(0xFFE0D8C3),
              width: 1.5,
            ),
          ),
          child: Column(
            children: [
              Icon(icon,
                  size: 30, color: selected ? Colors.white : KColors.green),
              const SizedBox(height: 6),
              Text(
                label,
                style: TextStyle(
                  fontSize: 16,
                  fontWeight: FontWeight.w700,
                  color: selected ? Colors.white : KColors.soil,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    return Scaffold(
      appBar: AppBar(
        title: Text(t.auth_create_account),
        actions: [
          IconButton(
            icon: const Icon(Icons.language),
            onPressed: () => context.read<LocaleState>().toggle(),
          ),
        ],
      ),
      body: Form(
        key: _form,
        child: ListView(
          padding: const EdgeInsets.all(20),
          children: [
            Text(
              t.auth_role,
              style: const TextStyle(
                fontSize: 16,
                fontWeight: FontWeight.w700,
                color: KColors.soil,
              ),
            ),
            const SizedBox(height: 10),
            Row(
              children: [
                _roleChip('WORKER', t.auth_role_worker, Icons.engineering),
                const SizedBox(width: 12),
                _roleChip('EMPLOYER', t.auth_role_employer, Icons.agriculture),
              ],
            ),
            const SizedBox(height: 20),
            _field(_name, t.auth_name, Icons.person_outline),
            _field(
              _phone,
              t.auth_phone,
              Icons.phone_outlined,
              type: TextInputType.phone,
              validator: (v) => RegExp(r'^[6-9][0-9]{9}$').hasMatch(v ?? '')
                  ? null
                  : t.auth_phone_invalid,
            ),
            _field(
              _password,
              t.auth_password,
              Icons.lock_outline,
              obscure: true,
              validator: (v) =>
                  (v == null || v.length < 8) ? t.auth_required : null,
            ),
            _field(_district, t.auth_district, Icons.map_outlined),
            _field(_taluka, t.auth_taluka, Icons.place_outlined),
            _field(_village, t.auth_village, Icons.home_outlined),
            _field(_invite, t.auth_invite, Icons.vpn_key_outlined),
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
            if (_error != null) ...[
              const SizedBox(height: 8),
              Text(
                _error!,
                style: TextStyle(color: Theme.of(context).colorScheme.error),
              ),
            ],
            const SizedBox(height: 20),
            ElevatedButton(
              onPressed: _busy ? null : _submit,
              child: _busy
                  ? const SizedBox(
                      height: 24,
                      width: 24,
                      child: CircularProgressIndicator(
                        strokeWidth: 2,
                        color: Colors.white,
                      ),
                    )
                  : Text(t.auth_register_button),
            ),
            const SizedBox(height: 24),
          ],
        ),
      ),
    );
  }
}