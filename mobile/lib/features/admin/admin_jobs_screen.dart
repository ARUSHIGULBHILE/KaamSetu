import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';
import '../../core/api_error.dart';
import '../../core/di.dart';
import '../../core/theme.dart';
import '../../shared/categories.dart';
import '../../shared/state_views.dart';
import 'admin_repository.dart';

class AdminJobsScreen extends StatefulWidget {
  const AdminJobsScreen({super.key});

  @override
  State<AdminJobsScreen> createState() => _AdminJobsScreenState();
}

class _AdminJobsScreenState extends State<AdminJobsScreen> {
  late final AdminRepository _repo = AdminRepository(context.read<Deps>().api);

  List<AdminJob> _jobs = [];
  bool _loading = true;
  bool _busy = false;
  ApiError? _error;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final list = await _repo.getJobs();
      if (mounted) {
        setState(() {
          _jobs = list;
          _loading = false;
        });
      }
    } on ApiError catch (e) {
      if (mounted) {
        setState(() {
          _error = e;
          _loading = false;
        });
      }
    }
  }

  Future<void> _removeJob(AdminJob job) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (d) => AlertDialog(
        title: const Text('Remove job?'),
        content: Text(
          'Cancel and hide "${job.title}" from worker search?',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(d, false),
            child: const Text('Cancel'),
          ),
          TextButton(
            onPressed: () => Navigator.pop(d, true),
            child: const Text('Remove'),
          ),
        ],
      ),
    );
    if (confirmed != true || !mounted) return;

    setState(() => _busy = true);
    final messenger = ScaffoldMessenger.of(context);
    try {
      await _repo.removeJob(job.id);
      await _load();
      messenger.showSnackBar(
        const SnackBar(content: Text('Job removed from search')),
      );
    } on ApiError catch (e) {
      messenger.showSnackBar(SnackBar(content: Text(e.message)));
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    Widget body;
    if (_loading) {
      body = const LoadingView();
    } else if (_error != null) {
      body = ErrorView(error: _error!, onRetry: _load);
    } else if (_jobs.isEmpty) {
      body = RefreshIndicator(
        onRefresh: _load,
        child: ListView(
          children: const [
            SizedBox(height: 140),
            EmptyView(message: 'No jobs found'),
          ],
        ),
      );
    } else {
      body = RefreshIndicator(
        onRefresh: _load,
        child: ListView.builder(
          padding: const EdgeInsets.fromLTRB(16, 16, 16, 24),
          itemCount: _jobs.length,
          itemBuilder: (_, i) {
            final job = _jobs[i];
            return _AdminJobCard(
              job: job,
              busy: _busy,
              onRemove: () => _removeJob(job),
            );
          },
        ),
      );
    }

    return Scaffold(
      appBar: AppBar(title: const Text('Jobs Moderation')),
      body: body,
    );
  }
}

class _AdminJobCard extends StatelessWidget {
  final AdminJob job;
  final bool busy;
  final VoidCallback onRemove;

  const _AdminJobCard({
    required this.job,
    required this.busy,
    required this.onRemove,
  });

  Color _statusColor(String status) {
    switch (status) {
      case 'ASSIGNED':
        return KColors.sky;
      case 'COMPLETED':
        return KColors.green;
      case 'CANCELLED':
        return const Color(0xFF757575);
      default:
        return const Color(0xFFEF6C00);
    }
  }

  @override
  Widget build(BuildContext context) {
    final catColor = categoryColor(job.category);
    final statusColor = _statusColor(job.status);
    final date = job.jobDate;
    final dateText = date == null ? '-' : '${date.day}/${date.month}/${date.year}';
    final location = [job.village, job.taluka]
        .where((part) => part.trim().isNotEmpty)
        .join(', ');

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
                width: 46,
                height: 46,
                decoration: BoxDecoration(
                  color: catColor.withValues(alpha: 0.12),
                  borderRadius: BorderRadius.circular(14),
                ),
                child: Icon(categoryIcon(job.category), color: catColor),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      job.title,
                      style: const TextStyle(
                        fontSize: 18,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    if (job.employerName.isNotEmpty)
                      Text(
                        job.employerName,
                        style: const TextStyle(color: Colors.black54),
                      ),
                  ],
                ),
              ),
              Container(
                padding:
                    const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
                decoration: BoxDecoration(
                  color: statusColor.withValues(alpha: 0.12),
                  borderRadius: BorderRadius.circular(20),
                ),
                child: Text(
                  job.status,
                  style: TextStyle(
                    color: statusColor,
                    fontWeight: FontWeight.w700,
                    fontSize: 12,
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 10),
          Wrap(
            spacing: 14,
            runSpacing: 6,
            children: [
              if (location.isNotEmpty) _Info(Icons.location_on_outlined, location),
              _Info(Icons.category_outlined, job.category),
              _Info(Icons.calendar_today_outlined, dateText),
              _Info(
                Icons.groups_outlined,
                '${job.acceptedCount}/${job.workersRequired}',
              ),
            ],
          ),
          const SizedBox(height: 12),
          Row(
            children: [
              Text(
                '\u20B9${job.wage}',
                style: const TextStyle(
                  fontSize: 21,
                  fontWeight: FontWeight.w700,
                  color: KColors.green,
                ),
              ),
              const SizedBox(width: 6),
              Text(
                job.wageType == 'PER_DAY' ? 'per day' : 'fixed',
                style: const TextStyle(color: Colors.black54),
              ),
              const Spacer(),
              if (job.isActive)
                OutlinedButton.icon(
                  style: OutlinedButton.styleFrom(
                    minimumSize: const Size(0, 44),
                    foregroundColor: Colors.red.shade700,
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(14),
                    ),
                  ),
                  onPressed: busy ? null : onRemove,
                  icon: const Icon(Icons.delete_outline, size: 18),
                  label: const Text('Remove'),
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
