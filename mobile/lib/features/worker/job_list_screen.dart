import 'package:material_ui/material_ui.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import '../../core/api_error.dart';
import '../../core/auth_state.dart';
import '../../core/di.dart';
import '../../core/locale_state.dart';
import '../../core/models/job.dart';
import '../../core/repositories/job_repository.dart';
import '../../core/theme.dart';
import '../../shared/categories.dart';
import '../../shared/state_views.dart';

class JobListState extends ChangeNotifier {
  final JobRepository repo;
  JobListState(this.repo);

  List<Job> jobs = [];
  bool loading = false;
  ApiError? error;
  String? category, district, taluka, q;
  int? minWage;
  DateTime? fromDate;

  bool get hasFilters =>
      district != null ||
      taluka != null ||
      minWage != null ||
      fromDate != null;

  Future<void> load() async {
    loading = true;
    error = null;
    notifyListeners();
    try {
      jobs = await repo.listJobs(
        category: category,
        district: district,
        taluka: taluka,
        q: q,
        minWage: minWage,
        fromDate: fromDate,
      );
    } on ApiError catch (e) {
      error = e;
    }
    loading = false;
    notifyListeners();
  }

  void setCategory(String? c) {
    category = c;
    load();
  }

  void setQuery(String v) {
    q = v.trim().isEmpty ? null : v.trim();
    load();
  }

  void applyFilters({
    String? district,
    String? taluka,
    int? minWage,
    DateTime? fromDate,
  }) {
    this.district = district;
    this.taluka = taluka;
    this.minWage = minWage;
    this.fromDate = fromDate;
    load();
  }

  void clearFilters() => applyFilters();
}

class JobListScreen extends StatelessWidget {
  const JobListScreen({super.key});

  @override
  Widget build(BuildContext context) => ChangeNotifierProvider(
        create: (c) => JobListState(c.read<Deps>().jobs)..load(),
        child: const _JobListView(),
      );
}

class _JobListView extends StatelessWidget {
  const _JobListView();

  @override
  Widget build(BuildContext context) {
    final s = context.watch<JobListState>();
    final t = AppLocalizations.of(context)!;
    return Scaffold(
      body: Column(
        children: [
          const _Header(),
          const _CategoryBar(),
          Expanded(child: _body(s, t)),
        ],
      ),
    );
  }

  Widget _body(JobListState s, AppLocalizations t) {
    if (s.loading) return const LoadingView();
    if (s.error != null) return ErrorView(error: s.error!, onRetry: s.load);
    if (s.jobs.isEmpty) return EmptyView(message: t.worker_no_jobs);
    return RefreshIndicator(
      onRefresh: s.load,
      child: ListView.builder(
        padding: const EdgeInsets.fromLTRB(16, 4, 16, 24),
        itemCount: s.jobs.length,
        itemBuilder: (_, i) => JobCard(job: s.jobs[i]),
      ),
    );
  }
}

class _Header extends StatelessWidget {
  const _Header();

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final name = context.watch<AuthState>().user?.name ?? '';
    final state = context.watch<JobListState>();
    return Container(
      padding: EdgeInsets.fromLTRB(
          20, MediaQuery.of(context).padding.top + 16, 20, 20),
      decoration: const BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: [KColors.greenDark, KColors.green],
        ),
        borderRadius: BorderRadius.vertical(bottom: Radius.circular(28)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      '${t.worker_hello} \u{1F44B}',
                      style: const TextStyle(
                          color: Colors.white70, fontSize: 15),
                    ),
                    Text(
                      name,
                      style: const TextStyle(
                        color: Colors.white,
                        fontSize: 26,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  ],
                ),
              ),
              _HeaderIcon(
                icon: Icons.person_outline,
                onTap: () => context.push('/profile'),
              ),
              _HeaderIcon(
                icon: Icons.assignment_outlined,
                onTap: () => context.push('/my-applications'),
              ),
              _HeaderIcon(
                icon: Icons.language,
                onTap: () => context.read<LocaleState>().toggle(),
              ),
              _HeaderIcon(
                icon: Icons.logout,
                onTap: () => context.read<AuthState>().logout(),
              ),
            ],
          ),
          const SizedBox(height: 16),
          Row(
            children: [
              Expanded(
                child: TextField(
                  onSubmitted: state.setQuery,
                  textInputAction: TextInputAction.search,
                  decoration: InputDecoration(
                    hintText: t.worker_search,
                    prefixIcon: const Icon(Icons.search),
                    border: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(16),
                      borderSide: BorderSide.none,
                    ),
                    enabledBorder: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(16),
                      borderSide: BorderSide.none,
                    ),
                  ),
                ),
              ),
              const SizedBox(width: 10),
              Badge(
                isLabelVisible: state.hasFilters,
                backgroundColor: KColors.wheat,
                smallSize: 12,
                child: Material(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(16),
                  child: InkWell(
                    borderRadius: BorderRadius.circular(16),
                    onTap: () => openFilterSheet(context, state),
                    child: const Padding(
                      padding: EdgeInsets.all(15),
                      child: Icon(Icons.tune, color: KColors.green),
                    ),
                  ),
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _HeaderIcon extends StatelessWidget {
  final IconData icon;
  final VoidCallback onTap;
  const _HeaderIcon({required this.icon, required this.onTap});

  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.only(left: 8),
        child: Material(
          color: Colors.white.withValues(alpha: 0.18),
          shape: const CircleBorder(),
          child: InkWell(
            customBorder: const CircleBorder(),
            onTap: onTap,
            child: Padding(
              padding: const EdgeInsets.all(10),
              child: Icon(icon, color: Colors.white, size: 22),
            ),
          ),
        ),
      );
}

class _CategoryBar extends StatelessWidget {
  const _CategoryBar();

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final s = context.watch<JobListState>();
    return SizedBox(
      height: 62,
      child: ListView(
        scrollDirection: Axis.horizontal,
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
        children: [
          _CatChip(
            label: t.common_all,
            icon: Icons.apps,
            color: KColors.green,
            selected: s.category == null,
            onTap: () => s.setCategory(null),
          ),
          for (final c in kCategories)
            _CatChip(
              label: categoryLabel(t, c),
              icon: categoryIcon(c),
              color: categoryColor(c),
              selected: s.category == c,
              onTap: () => s.setCategory(c),
            ),
        ],
      ),
    );
  }
}

class _CatChip extends StatelessWidget {
  final String label;
  final IconData icon;
  final Color color;
  final bool selected;
  final VoidCallback onTap;
  const _CatChip({
    required this.label,
    required this.icon,
    required this.color,
    required this.selected,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.only(right: 8),
        child: GestureDetector(
          onTap: onTap,
          child: AnimatedContainer(
            duration: const Duration(milliseconds: 200),
            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
            decoration: BoxDecoration(
              color: selected ? color : Colors.white,
              borderRadius: BorderRadius.circular(24),
              border: Border.all(color: color.withValues(alpha: 0.4)),
            ),
            child: Row(
              children: [
                Icon(icon, size: 18, color: selected ? Colors.white : color),
                const SizedBox(width: 6),
                Text(
                  label,
                  style: TextStyle(
                    fontWeight: FontWeight.w600,
                    color: selected ? Colors.white : KColors.soil,
                  ),
                ),
              ],
            ),
          ),
        ),
      );
}

class _Tag extends StatelessWidget {
  final IconData icon;
  final String text;
  const _Tag({required this.icon, required this.text});

  @override
  Widget build(BuildContext context) => Container(
        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
        decoration: BoxDecoration(
          color: KColors.cream,
          borderRadius: BorderRadius.circular(20),
        ),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(icon, size: 15, color: KColors.soil),
            const SizedBox(width: 4),
            Text(text,
                style: const TextStyle(fontSize: 13, color: KColors.soil)),
          ],
        ),
      );
}

class JobCard extends StatelessWidget {
  final Job job;
  const JobCard({super.key, required this.job});

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final unit = job.wageType == 'PER_DAY' ? t.worker_per_day : t.worker_fixed;
    final color = categoryColor(job.category);
    final d = job.jobDate;
    return Container(
      margin: const EdgeInsets.only(bottom: 14),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(20),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha: 0.06),
            blurRadius: 12,
            offset: const Offset(0, 4),
          ),
        ],
      ),
      child: Material(
        color: Colors.transparent,
        child: InkWell(
          borderRadius: BorderRadius.circular(20),
          onTap: () => context.push('/jobs/${job.id}'),
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Container(
                      width: 52,
                      height: 52,
                      decoration: BoxDecoration(
                        color: color.withValues(alpha: 0.12),
                        borderRadius: BorderRadius.circular(16),
                      ),
                      child: Icon(categoryIcon(job.category),
                          color: color, size: 28),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            job.title,
                            style: const TextStyle(
                                fontSize: 18, fontWeight: FontWeight.w700),
                          ),
                          Text(
                            job.employerName,
                            style: const TextStyle(color: Colors.black54),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 12),
                Wrap(
                  spacing: 8,
                  runSpacing: 6,
                  children: [
                    _Tag(
                        icon: Icons.location_on_outlined,
                        text: '${job.village}, ${job.taluka}'),
                    _Tag(
                        icon: Icons.calendar_today_outlined,
                        text: '${d.day}/${d.month}/${d.year}'),
                    _Tag(
                        icon: Icons.groups_outlined,
                        text: '${job.acceptedCount}/${job.workersRequired}'),
                  ],
                ),
                const SizedBox(height: 14),
                Row(
                  children: [
                    Text(
                      '\u20B9${job.wage}',
                      style: const TextStyle(
                        fontSize: 24,
                        fontWeight: FontWeight.w700,
                        color: KColors.green,
                      ),
                    ),
                    const SizedBox(width: 6),
                    Text(unit,
                        style: const TextStyle(color: Colors.black54)),
                    const Spacer(),
                    Container(
                      padding: const EdgeInsets.symmetric(
                          horizontal: 14, vertical: 8),
                      decoration: BoxDecoration(
                        color: KColors.green,
                        borderRadius: BorderRadius.circular(20),
                      ),
                      child: Row(
                        children: [
                          Text(
                            t.worker_apply,
                            style: const TextStyle(
                              color: Colors.white,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                          const SizedBox(width: 4),
                          const Icon(Icons.arrow_forward,
                              color: Colors.white, size: 16),
                        ],
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

void openFilterSheet(BuildContext context, JobListState state) {
  showModalBottomSheet(
    context: context,
    isScrollControlled: true,
    backgroundColor: KColors.cream,
    shape: const RoundedRectangleBorder(
      borderRadius: BorderRadius.vertical(top: Radius.circular(28)),
    ),
    builder: (_) => FilterSheet(state: state),
  );
}

class FilterSheet extends StatefulWidget {
  final JobListState state;
  const FilterSheet({super.key, required this.state});

  @override
  State<FilterSheet> createState() => _FilterSheetState();
}

class _FilterSheetState extends State<FilterSheet> {
  late final TextEditingController _district;
  late final TextEditingController _taluka;
  late final TextEditingController _wage;
  DateTime? _date;

  @override
  void initState() {
    super.initState();
    final s = widget.state;
    _district = TextEditingController(text: s.district ?? '');
    _taluka = TextEditingController(text: s.taluka ?? '');
    _wage = TextEditingController(text: s.minWage?.toString() ?? '');
    _date = s.fromDate;
  }

  @override
  void dispose() {
    _district.dispose();
    _taluka.dispose();
    _wage.dispose();
    super.dispose();
  }

  String? _clean(String v) => v.trim().isEmpty ? null : v.trim();

  Future<void> _pickDate() async {
    final now = DateTime.now();
    final picked = await showDatePicker(
      context: context,
      initialDate: _date ?? now,
      firstDate: DateTime(now.year - 1),
      lastDate: DateTime(now.year + 2),
    );
    if (picked != null) setState(() => _date = picked);
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final d = _date;
    return Padding(
      padding: EdgeInsets.fromLTRB(
        20,
        20,
        20,
        MediaQuery.of(context).viewInsets.bottom + 20,
      ),
      child: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              t.filter_title,
              style: const TextStyle(
                fontSize: 22,
                fontWeight: FontWeight.w700,
                color: KColors.soil,
              ),
            ),
            const SizedBox(height: 16),
            TextField(
              controller: _district,
              decoration: InputDecoration(
                labelText: t.filter_district,
                prefixIcon: const Icon(Icons.map_outlined),
              ),
            ),
            const SizedBox(height: 12),
            TextField(
              controller: _taluka,
              decoration: InputDecoration(
                labelText: t.filter_taluka,
                prefixIcon: const Icon(Icons.place_outlined),
              ),
            ),
            const SizedBox(height: 12),
            TextField(
              controller: _wage,
              keyboardType: TextInputType.number,
              decoration: InputDecoration(
                labelText: t.filter_min_wage,
                prefixIcon: const Icon(Icons.currency_rupee),
              ),
            ),
            const SizedBox(height: 12),
            OutlinedButton.icon(
              style: OutlinedButton.styleFrom(
                minimumSize: const Size.fromHeight(56),
                foregroundColor: KColors.soil,
                backgroundColor: Colors.white,
                shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(16)),
              ),
              onPressed: _pickDate,
              icon: const Icon(Icons.calendar_today_outlined),
              label: Text(
                d == null
                    ? t.filter_date
                    : '${t.filter_date}: ${d.day}/${d.month}/${d.year}',
              ),
            ),
            const SizedBox(height: 20),
            Row(
              children: [
                Expanded(
                  child: OutlinedButton(
                    style: OutlinedButton.styleFrom(
                      minimumSize: const Size.fromHeight(54),
                      shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(16)),
                    ),
                    onPressed: () {
                      widget.state.clearFilters();
                      Navigator.pop(context);
                    },
                    child: Text(t.filter_clear),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  flex: 2,
                  child: ElevatedButton(
                    onPressed: () {
                      widget.state.applyFilters(
                        district: _clean(_district.text),
                        taluka: _clean(_taluka.text),
                        minWage: int.tryParse(_wage.text.trim()),
                        fromDate: _date,
                      );
                      Navigator.pop(context);
                    },
                    child: Text(t.filter_apply),
                  ),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}