import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';
import 'package:url_launcher/url_launcher.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import '../../core/api_error.dart';
import '../../core/di.dart';
import '../../core/models/application.dart';
import '../../core/theme.dart';
import '../../shared/categories.dart';
import '../../shared/rating_sheet.dart';
import '../../shared/state_views.dart';

class MyApplicationsScreen extends StatefulWidget {
  const MyApplicationsScreen({super.key});

  @override
  State<MyApplicationsScreen> createState() => _MyApplicationsScreenState();
}

class _MyApplicationsScreenState extends State<MyApplicationsScreen> {
  late Future<List<Application>> _future;
  final Set<int> _rated = {};
  String _filter = 'ALL';

  @override
  void initState() {
    super.initState();
    _future = _load();
  }

  Future<List<Application>> _load() =>
      context.read<Deps>().applications.myApplications();

  void _reload() {
    setState(() {
      _future = _load();
    });
  }

  Future<void> _call(String phone) =>
      launchUrl(Uri(scheme: 'tel', path: phone));

  Future<void> _withdraw(Application a) async {
    final t = AppLocalizations.of(context)!;
    final messenger = ScaffoldMessenger.of(context);
    final repo = context.read<Deps>().applications;
    try {
      await repo.withdraw(a.id);
      if (mounted) _reload();
    } on ApiError {
      messenger
          .showSnackBar(SnackBar(content: Text(t.common_something_wrong)));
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

  IconData _statusIcon(String s) {
    switch (s) {
      case 'ACCEPTED':
        return Icons.check_circle;
      case 'REJECTED':
        return Icons.cancel;
      case 'WITHDRAWN':
        return Icons.undo;
      default:
        return Icons.hourglass_top;
    }
  }

  Widget _tab(String value, String label) {
    final selected = _filter == value;
    return Padding(
      padding: const EdgeInsets.only(right: 8),
      child: GestureDetector(
        onTap: () => setState(() => _filter = value),
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 200),
          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 9),
          decoration: BoxDecoration(
            color: selected ? KColors.green : Colors.white,
            borderRadius: BorderRadius.circular(24),
            border: Border.all(
              color: selected ? KColors.green : const Color(0xFFE0D8C3),
            ),
          ),
          child: Text(
            label,
            style: TextStyle(
              fontWeight: FontWeight.w700,
              color: selected ? Colors.white : KColors.soil,
            ),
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
        title: Text(t.worker_my_applications),
        shape: const RoundedRectangleBorder(
          borderRadius: BorderRadius.vertical(bottom: Radius.circular(20)),
        ),
      ),
      body: FutureBuilder<List<Application>>(
        future: _future,
        builder: (context, snap) {
          if (snap.connectionState != ConnectionState.done) {
            return const LoadingView();
          }
          if (snap.hasError) {
            final err = snap.error is ApiError
                ? snap.error as ApiError
                : const ApiError('UNKNOWN', '');
            return ErrorView(error: err, onRetry: _reload);
          }
          final all = snap.data!;
          final list = _filter == 'ALL'
              ? all
              : all.where((a) => a.status == _filter).toList();
          return Column(
            children: [
              SingleChildScrollView(
                scrollDirection: Axis.horizontal,
                padding: const EdgeInsets.fromLTRB(16, 14, 8, 6),
                child: Row(
                  children: [
                    _tab('ALL', t.common_all),
                    _tab('PENDING', t.status_pending),
                    _tab('ACCEPTED', t.status_accepted),
                  ],
                ),
              ),
              Expanded(
                child: list.isEmpty
                    ? EmptyView(message: t.worker_no_jobs)
                    : RefreshIndicator(
                        onRefresh: () async => _reload(),
                        child: ListView(
                          padding: const EdgeInsets.all(16),
                          children: [for (final a in list) _card(a, t)],
                        ),
                      ),
              ),
            ],
          );
        },
      ),
    );
  }

  Widget _card(Application a, AppLocalizations t) {
    final job = a.job;
    final color = job == null ? KColors.green : categoryColor(job.category);
    final sc = _statusColor(a.status);
    final d = a.appliedAt;
    final canWithdraw = a.status == 'PENDING' || a.status == 'ACCEPTED';
    final canRate = a.status == 'ACCEPTED' &&
        job != null &&
        job.status == 'COMPLETED' &&
        !_rated.contains(a.id);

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
                child: Icon(
                  job == null ? Icons.work_outline : categoryIcon(job.category),
                  color: color,
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      job?.title ?? '#${a.jobId}',
                      style: const TextStyle(
                          fontSize: 18, fontWeight: FontWeight.w700),
                    ),
                    if (job != null)
                      Text(job.employerName,
                          style: const TextStyle(color: Colors.black54)),
                  ],
                ),
              ),
            ],
          ),
          const SizedBox(height: 12),
          Row(
            children: [
              Container(
                padding:
                    const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                decoration: BoxDecoration(
                  color: sc.withValues(alpha: 0.12),
                  borderRadius: BorderRadius.circular(20),
                ),
                child: Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Icon(_statusIcon(a.status), size: 16, color: sc),
                    const SizedBox(width: 6),
                    Text(
                      _statusText(t, a.status),
                      style: TextStyle(
                          color: sc, fontWeight: FontWeight.w700),
                    ),
                  ],
                ),
              ),
              const Spacer(),
              const Icon(Icons.calendar_today_outlined,
                  size: 15, color: Colors.black45),
              const SizedBox(width: 4),
              Text('${d.day}/${d.month}/${d.year}',
                  style: const TextStyle(color: Colors.black54)),
            ],
          ),
          if (a.canCall || canWithdraw) ...[
            const SizedBox(height: 14),
            Row(
              children: [
                if (a.canCall)
                  Expanded(
                    child: ElevatedButton.icon(
                      style: ElevatedButton.styleFrom(
                        minimumSize: const Size.fromHeight(46),
                      ),
                      onPressed: () => _call(a.employerPhone!),
                      icon: const Icon(Icons.call),
                      label: Text('${t.worker_call}  ${a.employerPhone}'),
                    ),
                  ),
                if (a.canCall && canWithdraw) const SizedBox(width: 10),
                if (canWithdraw)
                  OutlinedButton(
                    style: OutlinedButton.styleFrom(
                      minimumSize: const Size(0, 46),
                      foregroundColor: KColors.soil,
                      shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(14)),
                    ),
                    onPressed: () => _withdraw(a),
                    child: Text(t.worker_withdraw),
                  ),
              ],
            ),
          ],
          if (canRate) ...[
            const SizedBox(height: 10),
            OutlinedButton.icon(
              style: OutlinedButton.styleFrom(
                minimumSize: const Size.fromHeight(46),
                foregroundColor: KColors.green,
                shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(14)),
              ),
              onPressed: () async {
                final ok = await showRatingSheet(
                  context,
                  jobId: a.jobId,
                  reviewedUserId: job.employerId,
                  name: job.employerName,
                  title: t.review_rate_employer,
                );
                if (ok && mounted) setState(() => _rated.add(a.id));
              },
              icon: const Icon(Icons.star_outline),
              label: Text(t.review_rate_employer),
            ),
          ],
        ],
      ),
    );
  }
}