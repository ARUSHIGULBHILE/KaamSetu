import 'package:material_ui/material_ui.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import '../../core/api_error.dart';
import '../../core/auth_state.dart';
import '../../core/di.dart';
import '../../core/models/job.dart';
import '../../core/theme.dart';
import '../../shared/categories.dart';

class PostJobScreen extends StatefulWidget {
  final Job? job;
  const PostJobScreen({super.key, this.job});

  @override
  State<PostJobScreen> createState() => _PostJobScreenState();
}

class _PostJobScreenState extends State<PostJobScreen> {
  final _form = GlobalKey<FormState>();
  late final TextEditingController _title;
  late final TextEditingController _desc;
  late final TextEditingController _wage;
  late final TextEditingController _district;
  late final TextEditingController _taluka;
  late final TextEditingController _village;

  String _category = 'HARVESTING';
  String _wageType = 'PER_DAY';
  int _workers = 1;
  DateTime? _date;
  bool _dateMissing = false;
  int _step = 1;
  bool _busy = false;

  bool get _editing => widget.job != null;

  @override
  void initState() {
    super.initState();
    final j = widget.job;
    final u = context.read<AuthState>().user;
    _title = TextEditingController(text: j?.title ?? '');
    _desc = TextEditingController(text: j?.description ?? '');
    _wage = TextEditingController(text: j == null ? '' : '${j.wage}');
    _district = TextEditingController(text: j?.district ?? u?.district ?? '');
    _taluka = TextEditingController(text: j?.taluka ?? u?.taluka ?? '');
    _village = TextEditingController(text: j?.village ?? u?.village ?? '');
    if (j != null) {
      _category = j.category;
      _wageType = j.wageType;
      _workers = j.workersRequired;
      _date = j.jobDate;
    }
  }

  @override
  void dispose() {
    for (final c in [_title, _desc, _wage, _district, _taluka, _village]) {
      c.dispose();
    }
    super.dispose();
  }

  String _iso(DateTime d) =>
      '${d.year}-${d.month.toString().padLeft(2, '0')}-${d.day.toString().padLeft(2, '0')}';

  Future<void> _pickDate() async {
    final now = DateTime.now();
    final today = DateTime(now.year, now.month, now.day);
    final cur = _date;
    final first = (cur != null && cur.isBefore(today)) ? cur : today;
    final picked = await showDatePicker(
      context: context,
      initialDate: cur ?? today,
      firstDate: first,
      lastDate: DateTime(now.year + 2),
    );
    if (picked != null) {
      setState(() {
        _date = picked;
        _dateMissing = false;
      });
    }
  }

  void _toast(String m) =>
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(m)));

  void _review() {
    final ok = _form.currentState!.validate();
    if (_date == null) setState(() => _dateMissing = true);
    if (ok && _date != null) setState(() => _step = 2);
  }

  String _errorText(AppLocalizations t, ApiError e) {
    switch (e.code) {
      case 'INVALID_STATE':
        return t.employer_edit_only_open;
      case 'NETWORK':
        return t.common_no_network;
      case 'TIMEOUT':
        return t.common_server_waking;
      default:
        return t.common_something_wrong;
    }
  }

  Future<void> _publish() async {
    final t = AppLocalizations.of(context)!;
    final repo = context.read<Deps>().jobs;
    setState(() => _busy = true);
    try {
      final body = {
        'title': _title.text.trim(),
        'description': _desc.text.trim(),
        'category': _category,
        'wage': int.parse(_wage.text.trim()),
        'wageType': _wageType,
        'district': _district.text.trim(),
        'taluka': _taluka.text.trim(),
        'village': _village.text.trim(),
        'jobDate': _iso(_date!),
        'workersRequired': _workers,
      };
      if (_editing) {
        await repo.updateJob(widget.job!.id, body);
      } else {
        await repo.createJob(body);
      }
      if (!mounted) return;
      _toast(_editing ? t.employer_updated : t.employer_published);
      context.pop();
    } on ApiError catch (e) {
      if (mounted) _toast(_errorText(t, e));
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Widget _field(
    TextEditingController c,
    String label,
    IconData icon, {
    TextInputType? type,
    int lines = 1,
    String? Function(String?)? validator,
  }) {
    final t = AppLocalizations.of(context)!;
    return Padding(
      padding: const EdgeInsets.only(bottom: 14),
      child: TextFormField(
        controller: c,
        keyboardType: type,
        maxLines: lines,
        decoration: InputDecoration(labelText: label, prefixIcon: Icon(icon)),
        validator: validator ??
            (v) => (v == null || v.trim().isEmpty) ? t.auth_required : null,
      ),
    );
  }

  Widget _label(String text) => Padding(
        padding: const EdgeInsets.only(bottom: 8),
        child: Text(
          text,
          style: const TextStyle(
            fontSize: 16,
            fontWeight: FontWeight.w700,
            color: KColors.soil,
          ),
        ),
      );

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final firstTitle = _editing ? t.employer_edit_job : t.employer_step1;
    return PopScope(
      canPop: _step == 1,
      onPopInvokedWithResult: (didPop, _) {
        if (!didPop) setState(() => _step = 1);
      },
      child: Scaffold(
        appBar: AppBar(
          title: Text(_step == 1 ? firstTitle : t.employer_step2),
          bottom: PreferredSize(
            preferredSize: const Size.fromHeight(6),
            child: LinearProgressIndicator(
              value: _step / 2,
              minHeight: 6,
              backgroundColor: Colors.white24,
              color: KColors.wheat,
            ),
          ),
        ),
        body: _step == 1 ? _stepOne(t) : _stepTwo(t),
      ),
    );
  }

  Widget _stepOne(AppLocalizations t) {
    return Form(
      key: _form,
      child: ListView(
        padding: const EdgeInsets.all(20),
        children: [
          _field(_title, t.employer_job_title, Icons.work_outline),
          _label(t.employer_category),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: [
              for (final c in kCategories)
                ChoiceChip(
                  avatar: Icon(
                    categoryIcon(c),
                    size: 18,
                    color: _category == c ? Colors.white : categoryColor(c),
                  ),
                  label: Text(categoryLabel(t, c)),
                  selected: _category == c,
                  selectedColor: categoryColor(c),
                  showCheckmark: false,
                  labelStyle: TextStyle(
                    fontWeight: FontWeight.w600,
                    color: _category == c ? Colors.white : KColors.soil,
                  ),
                  onSelected: (_) => setState(() => _category = c),
                ),
            ],
          ),
          const SizedBox(height: 18),
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Expanded(
                child: _field(
                  _wage,
                  t.employer_wage,
                  Icons.currency_rupee,
                  type: TextInputType.number,
                  validator: (v) {
                    final n = int.tryParse((v ?? '').trim());
                    return (n == null || n <= 0) ? t.auth_required : null;
                  },
                ),
              ),
              const SizedBox(width: 12),
              Padding(
                padding: const EdgeInsets.only(top: 6),
                child: SegmentedButton<String>(
                  showSelectedIcon: false,
                  segments: [
                    ButtonSegment(
                        value: 'PER_DAY', label: Text(t.worker_per_day)),
                    ButtonSegment(value: 'FIXED', label: Text(t.worker_fixed)),
                  ],
                  selected: {_wageType},
                  onSelectionChanged: (s) =>
                      setState(() => _wageType = s.first),
                ),
              ),
            ],
          ),
          _label(t.employer_workers),
          Row(
            children: [
              IconButton.filledTonal(
                onPressed:
                    _workers > 1 ? () => setState(() => _workers--) : null,
                icon: const Icon(Icons.remove),
              ),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 20),
                child: Text(
                  '$_workers',
                  style: const TextStyle(
                      fontSize: 24, fontWeight: FontWeight.w700),
                ),
              ),
              IconButton.filledTonal(
                onPressed: () => setState(() => _workers++),
                icon: const Icon(Icons.add),
              ),
            ],
          ),
          const SizedBox(height: 18),
          _field(_district, t.auth_district, Icons.map_outlined),
          _field(_taluka, t.auth_taluka, Icons.place_outlined),
          _field(_village, t.auth_village, Icons.home_outlined),
          OutlinedButton.icon(
            style: OutlinedButton.styleFrom(
              minimumSize: const Size.fromHeight(56),
              foregroundColor: KColors.soil,
              backgroundColor: Colors.white,
              side: BorderSide(
                color: _dateMissing ? Colors.red : const Color(0xFFE0D8C3),
              ),
              shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(16)),
            ),
            onPressed: _pickDate,
            icon: const Icon(Icons.calendar_today_outlined),
            label: Text(_date == null
                ? t.employer_date
                : '${t.employer_date}: ${_iso(_date!)}'),
          ),
          if (_dateMissing)
            Padding(
              padding: const EdgeInsets.only(top: 6, left: 12),
              child: Text(
                t.auth_required,
                style: TextStyle(
                    color: Theme.of(context).colorScheme.error, fontSize: 12),
              ),
            ),
          const SizedBox(height: 14),
          _field(_desc, t.employer_description, Icons.notes, lines: 4),
          const SizedBox(height: 8),
          ElevatedButton(
            onPressed: _review,
            child: Text(t.employer_review),
          ),
          const SizedBox(height: 24),
        ],
      ),
    );
  }

  Widget _stepTwo(AppLocalizations t) {
    final color = categoryColor(_category);
    final unit = _wageType == 'PER_DAY' ? t.worker_per_day : t.worker_fixed;
    return ListView(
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
              Container(
                width: 60,
                height: 60,
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(18),
                ),
                child: Icon(categoryIcon(_category), color: color, size: 32),
              ),
              const SizedBox(width: 14),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      _title.text.trim(),
                      style: const TextStyle(
                        color: Colors.white,
                        fontSize: 22,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    Text(
                      categoryLabel(t, _category),
                      style: const TextStyle(color: KColors.wheat),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        _row(Icons.currency_rupee, '\u20B9${_wage.text.trim()} $unit'),
        _row(Icons.groups_outlined, '${t.employer_workers}: $_workers'),
        _row(Icons.calendar_today_outlined, _iso(_date!)),
        _row(Icons.location_on_outlined,
            '${_village.text.trim()}, ${_taluka.text.trim()}, ${_district.text.trim()}'),
        if (_desc.text.trim().isNotEmpty) _row(Icons.notes, _desc.text.trim()),
        const SizedBox(height: 20),
        ElevatedButton.icon(
          onPressed: _busy ? null : _publish,
          icon: _busy
              ? const SizedBox(
                  height: 20,
                  width: 20,
                  child: CircularProgressIndicator(
                      strokeWidth: 2, color: Colors.white),
                )
              : const Icon(Icons.check_circle_outline),
          label: Text(_editing ? t.employer_save_changes : t.employer_publish),
        ),
        const SizedBox(height: 12),
        OutlinedButton(
          style: OutlinedButton.styleFrom(
            minimumSize: const Size.fromHeight(54),
            shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(16)),
          ),
          onPressed: () => setState(() => _step = 1),
          child: Text(t.employer_edit),
        ),
      ],
    );
  }

  Widget _row(IconData icon, String text) => Container(
        margin: const EdgeInsets.only(bottom: 10),
        padding: const EdgeInsets.all(14),
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(16),
        ),
        child: Row(
          children: [
            Icon(icon, color: KColors.soil),
            const SizedBox(width: 12),
            Expanded(child: Text(text, style: const TextStyle(fontSize: 16))),
          ],
        ),
      );
}