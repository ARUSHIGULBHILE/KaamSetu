import '../../shared/report_dialog.dart';
import 'package:material_ui/material_ui.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import '../../core/api_error.dart';
import '../../core/di.dart';
import '../../core/models/job.dart';
import '../../core/theme.dart';
import '../../shared/categories.dart';
import '../../shared/state_views.dart';

class JobDetailScreen extends StatefulWidget {
  final int jobId;
  const JobDetailScreen({super.key, required this.jobId});

  @override
  State<JobDetailScreen> createState() => _JobDetailScreenState();
}

class _JobDetailScreenState extends State<JobDetailScreen> {
  late Future<Job> _future;
  bool _applying = false;

  @override
  void initState() {
    super.initState();
    _future = _load();
  }

  Future<Job> _load() => context.read<Deps>().jobs.getJob(widget.jobId);

  void _toast(String m) =>
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(m)));

  Future<void> _apply() async {
    final t = AppLocalizations.of(context)!;
    final apps = context.read<Deps>().applications;
    setState(() => _applying = true);
    try {
      await apps.apply(widget.jobId);
      if (mounted) context.push('/applied');
    } on ApiError catch (e) {
      _toast(switch (e.code) {
        'ALREADY_APPLIED' => t.worker_already_applied,
        'JOB_FULL' => t.worker_job_full,
        'INVALID_STATE' => t.worker_job_closed,
        'TIMEOUT' => t.common_server_waking,
        'NETWORK' => t.common_no_network,
        _ => '${t.common_something_wrong} (${e.status ?? e.code})',
      });
    } finally {
      if (mounted) setState(() => _applying = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    return FutureBuilder<Job>(
      future: _future,
      builder: (context, snap) {
        if (snap.connectionState != ConnectionState.done) {
          return Scaffold(
            appBar: AppBar(title: Text(t.worker_jobs)),
            body: const LoadingView(),
          );
        }
        if (snap.hasError) {
          final err = snap.error is ApiError
              ? snap.error as ApiError
              : const ApiError('UNKNOWN', '');
          return Scaffold(
            appBar: AppBar(title: Text(t.worker_jobs)),
            body: ErrorView(
              error: err,
              onRetry: () => setState(() => _future = _load()),
            ),
          );
        }
        return _content(snap.data!, t);
      },
    );
  }

  Widget _content(Job job, AppLocalizations t) {
    final color = categoryColor(job.category);
    final unit = job.wageType == 'PER_DAY' ? t.worker_per_day : t.worker_fixed;
    final d = job.jobDate;
    final progress = job.workersRequired == 0
        ? 0.0
        : (job.acceptedCount / job.workersRequired).clamp(0.0, 1.0);

    return Scaffold(
      body: Column(
        children: [
          Container(
            width: double.infinity,
            padding: EdgeInsets.fromLTRB(
                12, MediaQuery.of(context).padding.top + 8, 20, 24),
            decoration: const BoxDecoration(
              gradient: LinearGradient(
                begin: Alignment.topLeft,
                end: Alignment.bottomRight,
                colors: [KColors.greenDark, KColors.green],
              ),
              borderRadius:
                  BorderRadius.vertical(bottom: Radius.circular(28)),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    IconButton(
                      icon:
                          const Icon(Icons.arrow_back, color: Colors.white),
                      onPressed: () => context.pop(),
                    ),
                    const Spacer(),
                    IconButton(
                      tooltip: t.report_job,
                      icon: const Icon(Icons.flag_outlined,
                          color: Colors.white),
                      onPressed: () => showReportDialog(
                        context,
                        targetType: 'JOB',
                        targetId: job.id,
                      ),
                    ),
                  ],
                ),
                Padding(
                  padding: const EdgeInsets.only(left: 8),
                  child: Row(
                    children: [
                      Container(
                        width: 64,
                        height: 64,
                        decoration: BoxDecoration(
                          color: Colors.white,
                          borderRadius: BorderRadius.circular(18),
                        ),
                        child: Icon(categoryIcon(job.category),
                            color: color, size: 34),
                      ),
                      const SizedBox(width: 14),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              job.title,
                              style: const TextStyle(
                                color: Colors.white,
                                fontSize: 24,
                                fontWeight: FontWeight.w700,
                              ),
                            ),
                            Text(
                              job.employerName,
                              style: const TextStyle(
                                  color: Colors.white70, fontSize: 16),
                            ),
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
          Expanded(
            child: ListView(
              padding: const EdgeInsets.all(20),
              children: [
                Row(
                  children: [
                    Expanded(
                      child: _InfoBox(
                        icon: Icons.currency_rupee,
                        value: '${job.wage}',
                        sub: unit,
                        color: KColors.green,
                      ),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: _InfoBox(
                        icon: Icons.calendar_today_outlined,
                        value: '${d.day}/${d.month}/${d.year}',
                        sub: categoryLabel(t, job.category),
                        color: color,
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 16),
                _Panel(
                  child: Row(
                    children: [
                      const Icon(Icons.location_on, color: KColors.soil),
                      const SizedBox(width: 10),
                      Expanded(
                        child: Text(
                          '${job.village}, ${job.taluka}, ${job.district}',
                          style: const TextStyle(fontSize: 16),
                        ),
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 16),
                _Panel(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        children: [
                          const Icon(Icons.groups_outlined,
                              color: KColors.soil),
                          const SizedBox(width: 10),
                          Text(
                            '${job.acceptedCount} / ${job.workersRequired}',
                            style: const TextStyle(
                                fontSize: 18, fontWeight: FontWeight.w700),
                          ),
                        ],
                      ),
                      const SizedBox(height: 12),
                      ClipRRect(
                        borderRadius: BorderRadius.circular(8),
                        child: LinearProgressIndicator(
                          value: progress,
                          minHeight: 10,
                          backgroundColor: KColors.cream,
                          color: KColors.wheat,
                        ),
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 16),
                _Panel(
                  child: Text(
                    job.description,
                    style: const TextStyle(fontSize: 16, height: 1.4),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
      bottomNavigationBar: SafeArea(
        child: Padding(
          padding: const EdgeInsets.fromLTRB(20, 8, 20, 12),
          child: ElevatedButton.icon(
            onPressed: (job.isOpen && !_applying) ? _apply : null,
            icon: _applying
                ? const SizedBox(
                    height: 20,
                    width: 20,
                    child: CircularProgressIndicator(
                        strokeWidth: 2, color: Colors.white),
                  )
                : const Icon(Icons.check_circle_outline),
            label: Text(t.worker_apply),
          ),
        ),
      ),
    );
  }
}

class _Panel extends StatelessWidget {
  final Widget child;
  const _Panel({required this.child});

  @override
  Widget build(BuildContext context) => Container(
        width: double.infinity,
        padding: const EdgeInsets.all(16),
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(18),
          boxShadow: [
            BoxShadow(
              color: Colors.black.withValues(alpha: 0.05),
              blurRadius: 10,
              offset: const Offset(0, 3),
            ),
          ],
        ),
        child: child,
      );
}

class _InfoBox extends StatelessWidget {
  final IconData icon;
  final String value;
  final String sub;
  final Color color;
  const _InfoBox({
    required this.icon,
    required this.value,
    required this.sub,
    required this.color,
  });

  @override
  Widget build(BuildContext context) => Container(
        padding: const EdgeInsets.all(16),
        decoration: BoxDecoration(
          color: color.withValues(alpha: 0.10),
          borderRadius: BorderRadius.circular(18),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Icon(icon, color: color),
            const SizedBox(height: 8),
            Text(
              value,
              style: TextStyle(
                fontSize: 22,
                fontWeight: FontWeight.w700,
                color: color,
              ),
            ),
            Text(sub, style: const TextStyle(color: Colors.black54)),
          ],
        ),
      );
}