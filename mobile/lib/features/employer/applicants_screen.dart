import 'package:go_router/go_router.dart';
import '../../shared/rating_sheet.dart';
import '../../shared/report_dialog.dart';
import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';
import 'package:url_launcher/url_launcher.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import '../../core/api_error.dart';
import '../../core/di.dart';
import '../../core/models/application.dart';
import '../../core/models/job.dart';
import '../../core/theme.dart';
import '../../shared/categories.dart';
import '../../shared/state_views.dart';

class _Data {
  final Job job;
  final List<Application> apps;
  const _Data(this.job, this.apps);
}

class ApplicantsScreen extends StatefulWidget {
  final int jobId;
  const ApplicantsScreen({super.key, required this.jobId});

  @override
  State<ApplicantsScreen> createState() => _ApplicantsScreenState();
}

class _ApplicantsScreenState extends State<ApplicantsScreen> {
  late Future<_Data> _future;
  int? _busyId;
  bool _completing = false;
  final Set<int> _rated = {};

  @override
  void initState() {
    super.initState();
    _future = _load();
  }

  Future<_Data> _load() async {
    final d = context.read<Deps>();
    final results = await Future.wait<Object>([
      d.jobs.getJob(widget.jobId),
      d.applications.jobApplications(widget.jobId),
    ]);
    return _Data(results[0] as Job, results[1] as List<Application>);
  }

  void _reload() => setState(() => _future = _load());

  void _toast(String m) =>
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(m)));

  String _errorText(AppLocalizations t, ApiError e) {
    switch (e.code) {
      case 'JOB_FULL':
        return t.applicants_job_full;
      case 'INVALID_STATE':
        return t.worker_job_closed;
      case 'TIMEOUT':
        return t.common_server_waking;
      case 'NETWORK':
        return t.common_no_network;
      default:
        return t.common_something_wrong;
    }
  }

  Future<void> _decide(Application a, String status) async {
    final t = AppLocalizations.of(context)!;
    final repo = context.read<Deps>().applications;
    setState(() => _busyId = a.id);
    try {
      await repo.setStatus(a.id, status);
      if (mounted) _reload();
    } on ApiError catch (e) {
      if (mounted) _toast(_errorText(t, e));
    } finally {
      if (mounted) setState(() => _busyId = null);
    }
  }

  Future<void> _complete() async {
    final t = AppLocalizations.of(context)!;
    final jobs = context.read<Deps>().jobs;
    final ok = await showDialog<bool>(
      context: context,
      builder: (d) => AlertDialog(
        title: Text(t.employer_complete),
        content: Text(t.employer_complete_confirm),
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
    setState(() => _completing = true);
    try {
      await jobs.completeJob(widget.jobId);
      if (mounted) {
        _toast(t.employer_completed);
        _reload();
      }
    } on ApiError catch (e) {
      if (mounted) {
        _toast(e.code == 'INVALID_STATE'
            ? t.employer_complete_invalid
            : _errorText(t, e));
      }
    } finally {
      if (mounted) setState(() => _completing = false);
    }
  }

  String _statusText(AppLocalizations t, String s) {
    switch (s) {
      case 'ACCEPTED':
        return t.status_accepted;
      case 'REJECTED':
        return t.status_rejected;
      case 'WITHDRAWN':
        return t.status_withdrawn;
      default:
        return t.status_pending;
    }
  }

  Color _statusColor(String s) {
    switch (s) {
      case 'ACCEPTED':
        return const Color(0xFF2E7D32);
      case 'REJECTED':
        return const Color(0xFFC62828);
      case 'WITHDRAWN':
        return const Color(0xFF757575);
      default:
        return const Color(0xFFEF6C00);
    }
  }

  Future<void> _call(String phone) =>
      launchUrl(Uri(scheme: 'tel', path: phone));

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    return FutureBuilder<_Data>(
      future: _future,
      builder: (context, snap) {
        if (snap.connectionState != ConnectionState.done) {
          return Scaffold(
            appBar: AppBar(title: Text(t.employer_applicants)),
            body: const LoadingView(),
          );
        }
        if (snap.hasError) {
          final err = snap.error is ApiError
              ? snap.error as ApiError
              : const ApiError('UNKNOWN', '');
          return Scaffold(
            appBar: AppBar(title: Text(t.employer_applicants)),
            body: ErrorView(error: err, onRetry: _reload),
          );
        }
        return _content(snap.data!, t);
      },
    );
  }

  Widget _content(_Data data, AppLocalizations t) {
    final job = data.job;
    final canComplete = job.status == 'OPEN' || job.status == 'ASSIGNED';
    final color = categoryColor(job.category);
    return Scaffold(
      appBar: AppBar(title: Text(t.employer_applicants)),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Container(
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              gradient: const LinearGradient(
                colors: [KColors.greenDark, KColors.green],
              ),
              borderRadius: BorderRadius.circular(20),
            ),
            child: Row(
              children: [
                Container(
                  width: 48,
                  height: 48,
                  decoration: BoxDecoration(
                    color: Colors.white,
                    borderRadius: BorderRadius.circular(14),
                  ),
                  child: Icon(categoryIcon(job.category), color: color),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        job.title,
                        style: const TextStyle(
                          color: Colors.white,
                          fontSize: 18,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                      Text(
                        '${job.acceptedCount}/${job.workersRequired}  |  ${job.village}',
                        style: const TextStyle(color: KColors.wheat),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 16),
          if (data.apps.isEmpty)
            Padding(
              padding: const EdgeInsets.only(top: 40),
              child: EmptyView(message: t.applicants_none),
            )
          else
            for (final a in data.apps) _card(a, t),
        ],
      ),
      bottomNavigationBar: canComplete
          ? SafeArea(
              child: Padding(
                padding: const EdgeInsets.fromLTRB(20, 8, 20, 12),
                child: ElevatedButton.icon(
                  onPressed: _completing ? null : _complete,
                  icon: _completing
                      ? const SizedBox(
                          height: 20,
                          width: 20,
                          child: CircularProgressIndicator(
                              strokeWidth: 2, color: Colors.white),
                        )
                      : const Icon(Icons.task_alt),
                  label: Text(t.employer_complete),
                ),
              ),
            )
          : null,
    );
  }

  Widget _card(Application a, AppLocalizations t) {
    final w = a.worker;
    final sc = _statusColor(a.status);
    final busy = _busyId == a.id;
    final name = w?.name ?? '#${a.id}';
    final initial = name.isEmpty ? '?' : String.fromCharCode(name.runes.first);
    final stars = (w?.ratingAvg ?? 0).round();
    final phone = w?.phone;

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
              CircleAvatar(
                radius: 26,
                backgroundColor: KColors.green.withValues(alpha: 0.12),
                child: Text(
                  initial,
                  style: const TextStyle(
                    fontSize: 22,
                    fontWeight: FontWeight.w700,
                    color: KColors.green,
                  ),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      name,
                      style: const TextStyle(
                          fontSize: 18, fontWeight: FontWeight.w700),
                    ),
                    if (w != null)
                      Text(
                        '${w.village}, ${w.taluka}',
                        style: const TextStyle(color: Colors.black54),
                      ),
                  ],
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
                  _statusText(t, a.status),
                  style: TextStyle(color: sc, fontWeight: FontWeight.w700),
                ),
              ),
            ],
          ),
          if (w != null) ...[
            const SizedBox(height: 10),
            Row(
              children: [
                for (var i = 0; i < 5; i++)
                  Icon(
                    i < stars ? Icons.star : Icons.star_border,
                    color: KColors.wheat,
                    size: 18,
                  ),
                const SizedBox(width: 6),
                Text('${w.ratingAvg.toStringAsFixed(1)} (${w.ratingCount})'),
                const Spacer(),
                if (w.expectedWage != null)
                  Text(
                    '\u20B9${w.expectedWage}',
                    style: const TextStyle(
                      fontWeight: FontWeight.w700,
                      color: KColors.green,
                    ),
                  ),
              ],
            ),
            if (w.skills.isNotEmpty) ...[
              const SizedBox(height: 10),
              Wrap(
                spacing: 6,
                runSpacing: 6,
                children: [
                  for (final s in w.skills)
                    Container(
                      padding: const EdgeInsets.symmetric(
                          horizontal: 10, vertical: 4),
                      decoration: BoxDecoration(
                        color: categoryColor(s).withValues(alpha: 0.12),
                        borderRadius: BorderRadius.circular(16),
                      ),
                      child: Text(
                        categoryLabel(t, s),
                        style: TextStyle(
                          fontSize: 12,
                          fontWeight: FontWeight.w600,
                          color: categoryColor(s),
                        ),
                      ),
                    ),
                ],
              ),
            ],
          ],
          if (a.status == 'PENDING') ...[
            const SizedBox(height: 14),
            Row(
              children: [
                Expanded(
                  child: OutlinedButton(
                    style: OutlinedButton.styleFrom(
                      minimumSize: const Size.fromHeight(46),
                      foregroundColor: Colors.red.shade700,
                      shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(14)),
                    ),
                    onPressed: busy ? null : () => _decide(a, 'REJECTED'),
                    child: Text(t.applicants_decline),
                  ),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: ElevatedButton(
                    style: ElevatedButton.styleFrom(
                      minimumSize: const Size.fromHeight(46),
                    ),
                    onPressed: busy ? null : () => _decide(a, 'ACCEPTED'),
                    child: busy
                        ? const SizedBox(
                            height: 20,
                            width: 20,
                            child: CircularProgressIndicator(
                                strokeWidth: 2, color: Colors.white),
                          )
                        : Text(t.applicants_accept),
                  ),
                ),
              ],
            ),
          ],
          if (a.status == 'ACCEPTED' && phone != null) ...[
            const SizedBox(height: 14),
            ElevatedButton.icon(
              style: ElevatedButton.styleFrom(
                minimumSize: const Size.fromHeight(46),
              ),
              onPressed: () => _call(phone),
              icon: const Icon(Icons.call),
              label: Text('${t.worker_call}  $phone'),
            ),
          ],
                    if (w != null) ...[
            const SizedBox(height: 10),
            Row(
              children: [
                if (a.status == 'ACCEPTED' &&
                    a.job?.status == 'COMPLETED' &&
                    !_rated.contains(a.id)) ...[
                  Expanded(
                    child: ElevatedButton.icon(
                      style: ElevatedButton.styleFrom(
                        minimumSize: const Size.fromHeight(46),
                      ),
                      onPressed: () async {
                        final ok = await showRatingSheet(
                          context,
                          jobId: a.jobId,
                          reviewedUserId: w.id,
                          name: w.name,
                          title: t.review_rate_worker,
                        );
                        if (ok && mounted) setState(() => _rated.add(a.id));
                      },
                      icon: const Icon(Icons.star_outline),
                      label: Text(t.review_rate_worker),
                    ),
                  ),
                  const SizedBox(width: 8),
                ],
                TextButton.icon(
                  onPressed: () => showReportDialog(
                    context,
                    targetType: 'USER',
                    targetId: w.id,
                  ),
                  icon: const Icon(Icons.flag_outlined, size: 18),
                  label: Text(t.report_user),
                ),
                                TextButton.icon(
                  onPressed: () => context.push('/users/${w.id}'),
                  icon: const Icon(Icons.person_outline, size: 18),
                  label: Text(t.profile_view),
                ),
              ],
            ),
          ],
        ],
      ),
    );
  }
}