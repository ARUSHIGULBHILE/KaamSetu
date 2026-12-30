import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';
import '../../core/api_error.dart';
import '../../core/di.dart';
import '../../core/theme.dart';
import '../../shared/state_views.dart';
import 'admin_repository.dart';

class AdminReportsScreen extends StatefulWidget {
  const AdminReportsScreen({super.key});

  @override
  State<AdminReportsScreen> createState() => _AdminReportsScreenState();
}

class _AdminReportsScreenState extends State<AdminReportsScreen> {
  late final AdminRepository _repo = AdminRepository(context.read<Deps>().api);

  List<AdminReport> _reports = [];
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
      final list = await _repo.getReports();
      if (mounted) {
        setState(() {
          _reports = list;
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

  Future<void> _resolveReport(AdminReport report) async {
    setState(() => _busy = true);
    final messenger = ScaffoldMessenger.of(context);
    try {
      await _repo.resolveReport(report.id);
      await _load();
      messenger.showSnackBar(
        const SnackBar(content: Text('Report marked as resolved')),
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
    } else if (_reports.isEmpty) {
      body = RefreshIndicator(
        onRefresh: _load,
        child: ListView(
          children: const [
            SizedBox(height: 140),
            EmptyView(message: 'No reports found'),
          ],
        ),
      );
    } else {
      body = RefreshIndicator(
        onRefresh: _load,
        child: ListView.builder(
          padding: const EdgeInsets.fromLTRB(16, 16, 16, 24),
          itemCount: _reports.length,
          itemBuilder: (_, i) {
            final report = _reports[i];
            return _AdminReportCard(
              report: report,
              busy: _busy,
              onResolve: () => _resolveReport(report),
            );
          },
        ),
      );
    }

    return Scaffold(
      appBar: AppBar(title: const Text('Reports Moderation')),
      body: body,
    );
  }
}

class _AdminReportCard extends StatelessWidget {
  final AdminReport report;
  final bool busy;
  final VoidCallback onResolve;

  const _AdminReportCard({
    required this.report,
    required this.busy,
    required this.onResolve,
  });

  @override
  Widget build(BuildContext context) {
    final targetColor = report.targetType == 'USER' ? KColors.sky : const Color(0xFFEF6C00);
    final statusColor = report.isOpen ? Colors.red.shade700 : KColors.green;
    final date = report.createdAt;
    final dateText = date == null ? '-' : '${date.day}/${date.month}/${date.year}';
    final reporterText = (report.reporterName != null && report.reporterName!.isNotEmpty)
        ? '${report.reporterName} (#${report.reporterId})'
        : 'Reporter #${report.reporterId}';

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
              _Badge(label: report.targetType, color: targetColor),
              const SizedBox(width: 8),
              Expanded(
                child: Text(
                  'Target #${report.targetId}',
                  style: const TextStyle(
                    fontSize: 17,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ),
              _Badge(label: report.status, color: statusColor),
            ],
          ),
          const SizedBox(height: 8),
          Wrap(
            spacing: 14,
            runSpacing: 4,
            children: [
              _Meta(Icons.person_outline, reporterText),
              _Meta(Icons.calendar_today_outlined, dateText),
            ],
          ),
          const SizedBox(height: 10),
          Container(
            width: double.infinity,
            padding: const EdgeInsets.all(12),
            decoration: BoxDecoration(
              color: KColors.cream,
              borderRadius: BorderRadius.circular(14),
            ),
            child: Text(
              report.reason,
              style: const TextStyle(fontSize: 15, color: KColors.soil),
            ),
          ),
          if (report.isOpen) ...[
            const SizedBox(height: 12),
            Align(
              alignment: Alignment.centerRight,
              child: ElevatedButton.icon(
                style: ElevatedButton.styleFrom(
                  minimumSize: const Size(0, 44),
                  padding: const EdgeInsets.symmetric(horizontal: 16),
                ),
                onPressed: busy ? null : onResolve,
                icon: const Icon(Icons.check, size: 18),
                label: const Text('Resolve'),
              ),
            ),
          ],
        ],
      ),
    );
  }
}

class _Badge extends StatelessWidget {
  final String label;
  final Color color;
  const _Badge({required this.label, required this.color});

  @override
  Widget build(BuildContext context) => Container(
        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
        decoration: BoxDecoration(
          color: color.withValues(alpha: 0.12),
          borderRadius: BorderRadius.circular(20),
        ),
        child: Text(
          label,
          style: TextStyle(
            color: color,
            fontSize: 12,
            fontWeight: FontWeight.w700,
          ),
        ),
      );
}

class _Meta extends StatelessWidget {
  final IconData icon;
  final String text;
  const _Meta(this.icon, this.text);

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
