import 'package:material_ui/material_ui.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import '../../core/api_error.dart';
import '../../core/auth_state.dart';
import '../../core/theme.dart';
import '../../shared/categories.dart';
import 'account_actions.dart';

class ProfileScreen extends StatefulWidget {
  const ProfileScreen({super.key});

  @override
  State<ProfileScreen> createState() => _ProfileScreenState();
}

class _ProfileScreenState extends State<ProfileScreen> {
  final _form = GlobalKey<FormState>();
  late final TextEditingController _name;
  late final TextEditingController _district;
  late final TextEditingController _taluka;
  late final TextEditingController _village;
  late final TextEditingController _wage;
  late Set<String> _skills;
  late bool _available;
  bool _busy = false;

  @override
  void initState() {
    super.initState();
    final u = context.read<AuthState>().user!;
    _name = TextEditingController(text: u.name);
    _district = TextEditingController(text: u.district);
    _taluka = TextEditingController(text: u.taluka);
    _village = TextEditingController(text: u.village);
    _wage = TextEditingController(text: u.expectedWage?.toString() ?? '');
    _skills = {...u.skills};
    _available = u.isAvailable;
  }

  @override
  void dispose() {
    for (final c in [_name, _district, _taluka, _village, _wage]) {
      c.dispose();
    }
    super.dispose();
  }

  void _toast(String m) =>
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(m)));

  Future<void> _save() async {
    final t = AppLocalizations.of(context)!;
    if (!_form.currentState!.validate()) return;
    setState(() => _busy = true);
    try {
            await context.read<AuthState>().updateProfile({
        'name': _name.text.trim(),
        'district': _district.text.trim(),
        'taluka': _taluka.text.trim(),
        'village': _village.text.trim(),
        'skills': _skills.toList(),
        'expectedWage': int.tryParse(_wage.text.trim()),
        'isAvailable': _available,
        'preferredLanguage': context.read<AuthState>().user!.preferredLanguage,
      });
      if (!mounted) return;
      _toast(t.profile_saved);
      context.pop();
    } on ApiError catch (e) {
      if (mounted) {
        _toast(e.code == 'NETWORK'
            ? t.common_no_network
            : e.code == 'TIMEOUT'
                ? t.common_server_waking
                : t.common_something_wrong);
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Widget _field(TextEditingController c, String label, IconData icon,
      {TextInputType? type, bool required = true}) {
    final t = AppLocalizations.of(context)!;
    return Padding(
      padding: const EdgeInsets.only(bottom: 14),
      child: TextFormField(
        controller: c,
        keyboardType: type,
        decoration: InputDecoration(labelText: label, prefixIcon: Icon(icon)),
        validator: (v) => required && (v == null || v.trim().isEmpty)
            ? t.auth_required
            : null,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final u = context.watch<AuthState>().user!;
    final stars = u.ratingAvg.round();
    final initial = u.name.isEmpty ? '?' : u.name.characters.first;

    return Scaffold(
      appBar: AppBar(title: Text(t.profile_title)),
      body: Form(
        key: _form,
        child: ListView(
          padding: const EdgeInsets.all(20),
          children: [
            Container(
              padding: const EdgeInsets.all(20),
              decoration: BoxDecoration(
                gradient: const LinearGradient(
                  begin: Alignment.topLeft,
                  end: Alignment.bottomRight,
                  colors: [KColors.greenDark, KColors.green],
                ),
                borderRadius: BorderRadius.circular(24),
              ),
              child: Row(
                children: [
                  CircleAvatar(
                    radius: 34,
                    backgroundColor: KColors.cream,
                    child: Text(
                      initial,
                      style: const TextStyle(
                        fontSize: 32,
                        fontWeight: FontWeight.w700,
                        color: KColors.green,
                      ),
                    ),
                  ),
                  const SizedBox(width: 16),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          u.name,
                          style: const TextStyle(
                            color: Colors.white,
                            fontSize: 22,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                        if (u.phone != null)
                          Text(u.phone!,
                              style: const TextStyle(color: Colors.white70)),
                        const SizedBox(height: 6),
                        Row(
                          children: [
                            for (var i = 0; i < 5; i++)
                              Icon(
                                i < stars ? Icons.star : Icons.star_border,
                                color: KColors.wheat,
                                size: 20,
                              ),
                            const SizedBox(width: 8),
                            Text(
                              '${u.ratingAvg.toStringAsFixed(1)} (${u.ratingCount})',
                              style: const TextStyle(color: Colors.white),
                            ),
                          ],
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 22),
            _field(_name, t.auth_name, Icons.person_outline),
            _field(_village, t.auth_village, Icons.home_outlined),
            _field(_taluka, t.auth_taluka, Icons.place_outlined),
            _field(_district, t.auth_district, Icons.map_outlined),
            _field(_wage, t.profile_expected_wage, Icons.currency_rupee,
                type: TextInputType.number, required: false),
            const SizedBox(height: 4),
            Text(
              t.profile_skills,
              style: const TextStyle(
                fontSize: 16,
                fontWeight: FontWeight.w700,
                color: KColors.soil,
              ),
            ),
            const SizedBox(height: 10),
            Wrap(
              spacing: 8,
              runSpacing: 8,
              children: [
                for (final c in kCategories)
                  FilterChip(
                    avatar: Icon(
                      categoryIcon(c),
                      size: 18,
                      color:
                          _skills.contains(c) ? Colors.white : categoryColor(c),
                    ),
                    label: Text(categoryLabel(t, c)),
                    selected: _skills.contains(c),
                    selectedColor: categoryColor(c),
                    showCheckmark: false,
                    labelStyle: TextStyle(
                      fontWeight: FontWeight.w600,
                      color:
                          _skills.contains(c) ? Colors.white : KColors.soil,
                    ),
                    onSelected: (on) => setState(() {
                      if (on) {
                        _skills.add(c);
                      } else {
                        _skills.remove(c);
                      }
                    }),
                  ),
              ],
            ),
            const SizedBox(height: 12),
            SwitchListTile(
              value: _available,
              onChanged: (v) => setState(() => _available = v),
              activeThumbColor: KColors.green,
              contentPadding: EdgeInsets.zero,
              title: Text(
                t.profile_available,
                style: const TextStyle(fontWeight: FontWeight.w600),
              ),
            ),
            const SizedBox(height: 16),
            ElevatedButton(
              onPressed: _busy ? null : _save,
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
            const SizedBox(height: 16),
            const AccountActions(),
            const SizedBox(height: 24),
          ],
        ),
      ),
    );
  }
}