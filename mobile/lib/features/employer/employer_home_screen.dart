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

String jobStatusText(AppLocalizations t, String s) {
  switch (s) {
    case 'ASSIGNED':
      return t.job_status_assigned;
    case 'COMPLETED':
      return t.job_status_completed;
    case 'CANCELLED':
      return t.job_status_cancelled;
    default:
      return t.job_status_open;
  }
}

Color jobStatusColor(String s) {
  switch (s) {
    case 'ASSIGNED':
      return const Color(0xFF0277BD);
    case 'COMPLETED':
      return const Color(0xFF2E7D32);
    case 'CANCELLED':
      return const Color(0xFF757575);
    default:
      return const Color(0xFFEF6C00);
  }
}

class EmployerJobsState extends ChangeNotifier {
  final JobRepository repo;
  EmployerJobsState(this.repo);

  List<Job> jobs = [];
  bool loading = false;
  ApiError? error;

  Future<void> load() async {
    loading = true;
    error = null;
    notifyListeners();
    try {
      jobs = await repo.myJobs();
    } on ApiError catch (e) {
      error = e;
    }
    loading = false;
    notifyListeners();
  }

  Future<void> cancel(int id) async {
    await repo.cancelJob(id);
    await load();
  }
}

class EmployerHomeScreen extends StatelessWidget {
  const EmployerHomeScreen({super.key});

  @override
  Widget build(BuildContext context) => ChangeNotifierProvider(
        create: (c) => EmployerJobsState(c.read<Deps>().jobs)..load(),
        child: const _EmployerView(),
      );
}

class _EmployerView extends StatelessWidget {
  const _EmployerView();

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final s = context.watch<EmployerJobsState>();
    final name = context.watch<AuthState>().user?.name ?? '';

    Widget body;
    if (s.loading) {
      body = const LoadingView();
    } else if (s.error != null) {
      body = ErrorView(error: s.error!, onRetry: s.load);
    } else if (s.jobs.isEmpty) {
      body = EmptyView(message: t.employer_no_jobs);
    } else {
      body = RefreshIndicator(
        onRefresh: s.load,
        child: ListView.builder(
          padding: const EdgeInsets.fromLTRB(16, 16, 16, 24),
          itemCount: s.jobs.length,
          itemBuilder: (_, i) => _EmployerJobCard(job: s.jobs[i]),
        ),
      );
    }

    return Scaffold(
      body: Column(
        children: [
          Container(
            width: double.infinity,
            padding: EdgeInsets.fromLTRB(
                20, MediaQuery.of(context).padding.top + 16, 20, 22),
            decoration: const BoxDecoration(
              gradient: LinearGradient(
                begin: Alignment.topLeft,
                end: Alignment.bottomRight,
                colors: [KColors.greenDark, KColors.green],
              ),
              borderRadius:
                  BorderRadius.vertical(bottom: Radius.circular(28)),
            ),
            child: Row(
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
                      const SizedBox(height: 4),
                      Text(
                        t.employer_home_title,
                        style: const TextStyle(
                            color: KColors.wheat, fontSize: 16),
                      ),
                    ],
                  ),
                ),
                _EmpIcon(
                  icon: Icons.person_outline,
                  onTap: () => context.push('/profile'),
                ),
                _EmpIcon(
                  icon: Icons.language,
                  onTap: () => context.read<LocaleState>().toggle(),
                ),
                _EmpIcon(
                  icon: Icons.logout,
                  onTap: () => context.read<AuthState>().logout(),
                ),
              ],
            ),
          ),
          Expanded(child: body),
        ],
      ),
      bottomNavigationBar: SafeArea(
        child: Padding(
          padding: const EdgeInsets.fromLTRB(20, 8, 20, 12),
          child: ElevatedButton.icon(
            onPressed: () async {
              final state = context.read<EmployerJobsState>();
              await context.push('/post-job');
              state.load();
            },
            icon: const Icon(Icons.add),
            label: Text(t.employer_post_job),
          ),
        ),
      ),
    );
  }
}

class _EmpIcon extends StatelessWidget {
  final IconData icon;
  final VoidCallback onTap;
  const _EmpIcon({required this.icon, required this.onTap});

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

class _EmployerJobCard extends StatelessWidget {
  final Job job;
  const _EmployerJobCard({required this.job});

  Future<void> _confirmCancel(BuildContext context) async {
    final t = AppLocalizations.of(context)!;
    final state = context.read<EmployerJobsState>();
    final messenger = ScaffoldMessenger.of(context);
    final ok = await showDialog<bool>(
      context: context,
      builder: (d) => AlertDialog(
        title: Text(t.employer_cancel_job),
        content: Text(t.employer_cancel_confirm),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(d, false),
            child: Text(t.common_no),
          ),
          TextButton(
            onPressed: () => Navigator.pop(d, true),
            child: Text(t.common_yes),
          ),
        ],
      ),
    );
    if (ok != true) return;
    try {
      await state.cancel(job.id);
      messenger.showSnackBar(SnackBar(content: Text(t.employer_cancelled)));
    } on ApiError {
      messenger
          .showSnackBar(SnackBar(content: Text(t.common_something_wrong)));
    }
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final color = categoryColor(job.category);
    final sc = jobStatusColor(job.status);
    final d = job.jobDate;
    final unit = job.wageType == 'PER_DAY' ? t.worker_per_day : t.worker_fixed;
    final canCancel = job.status == 'OPEN' || job.status == 'ASSIGNED';

    return Container(
      margin: const EdgeInsets.only(bottom: 14),
      padding: const EdgeInsets.all(16),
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
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                width: 48,
                height: 48,
                decoration: BoxDecoration(
                  color: color.withValues(alpha: 0.12),
                  borderRadius: BorderRadius.circular(14),
                ),
                child: Icon(categoryIcon(job.category), color: color),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Text(
                  job.title,
                  style: const TextStyle(
                      fontSize: 18, fontWeight: FontWeight.w700),
                ),
              ),
              Container(
                padding:
                    const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                decoration: BoxDecoration(
                  color: sc.withValues(alpha: 0.12),
                  borderRadius: BorderRadius.circular(20),
                ),
                child: Text(
                  jobStatusText(t, job.status),
                  style: TextStyle(color: sc, fontWeight: FontWeight.w700),
                ),
              ),
            ],
          ),
          const SizedBox(height: 12),
          Wrap(
            spacing: 14,
            runSpacing: 6,
            children: [
              _Info(Icons.location_on_outlined, '${job.village}, ${job.taluka}'),
              _Info(Icons.calendar_today_outlined,
                  '${d.day}/${d.month}/${d.year}'),
              _Info(Icons.groups_outlined,
                  '${job.acceptedCount}/${job.workersRequired}'),
            ],
          ),
          const SizedBox(height: 12),
          Row(
            children: [
              Text(
                '\u20B9${job.wage}',
                style: const TextStyle(
                  fontSize: 22,
                  fontWeight: FontWeight.w700,
                  color: KColors.green,
                ),
              ),
              const SizedBox(width: 6),
              Text(unit, style: const TextStyle(color: Colors.black54)),
            ],
          ),
          const SizedBox(height: 12),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: [
              ElevatedButton.icon(
                style: ElevatedButton.styleFrom(
                  minimumSize: const Size(0, 44),
                  padding: const EdgeInsets.symmetric(horizontal: 16),
                ),
                onPressed: () async {
                  final state = context.read<EmployerJobsState>();
                  await context.push('/jobs/${job.id}/applicants');
                  state.load();
                },
                icon: const Icon(Icons.groups_outlined, size: 18),
                label: Text(t.employer_applicants),
              ),
              if (canCancel)
                OutlinedButton(
                  style: OutlinedButton.styleFrom(
                    minimumSize: const Size(0, 44),
                    foregroundColor: Colors.red.shade700,
                    shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(14)),
                  ),
                  onPressed: () => _confirmCancel(context),
                  child: Text(t.employer_cancel_job),
                ),
                              if (job.status == 'OPEN')
                OutlinedButton.icon(
                  style: OutlinedButton.styleFrom(
                    minimumSize: const Size(0, 44),
                    foregroundColor: KColors.green,
                    shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(14)),
                  ),
                  onPressed: () async {
                    final state = context.read<EmployerJobsState>();
                    await context.push('/edit-job', extra: job);
                    state.load();
                  },
                  icon: const Icon(Icons.edit_outlined, size: 18),
                  label: Text(t.employer_edit_job),
                ),
            ],
          ),
        ],
      ),
    );
  }
}

class _Info extends StatelessWidget {
  final IconData icon;
  final String text;
  const _Info(this.icon, this.text);

  @override
  Widget build(BuildContext context) => Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(icon, size: 16, color: KColors.soil),
          const SizedBox(width: 4),
          Text(text, style: const TextStyle(color: KColors.soil)),
        ],
      );
}