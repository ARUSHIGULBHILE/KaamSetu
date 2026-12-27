import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import '../core/api_error.dart';
import '../core/di.dart';

Future<void> showReportDialog(
  BuildContext context, {
  required String targetType,
  required int targetId,
}) {
  return showDialog<void>(
    context: context,
    builder: (_) => _ReportDialog(targetType: targetType, targetId: targetId),
  );
}

class _ReportDialog extends StatefulWidget {
  final String targetType;
  final int targetId;
  const _ReportDialog({required this.targetType, required this.targetId});

  @override
  State<_ReportDialog> createState() => _ReportDialogState();
}

class _ReportDialogState extends State<_ReportDialog> {
  final _reason = TextEditingController();
  bool _busy = false;
  String? _error;

  @override
  void dispose() {
    _reason.dispose();
    super.dispose();
  }

  Future<void> _send() async {
    final t = AppLocalizations.of(context)!;
    if (_reason.text.trim().length < 3) {
      setState(() => _error = t.report_reason_short);
      return;
    }
    final messenger = ScaffoldMessenger.of(context);
    final nav = Navigator.of(context);
    final repo = context.read<Deps>().reports;
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      await repo.createReport(
        targetType: widget.targetType,
        targetId: widget.targetId,
        reason: _reason.text,
      );
      messenger.showSnackBar(SnackBar(content: Text(t.report_sent)));
      nav.pop();
    } on ApiError catch (e) {
      if (mounted) {
        setState(() => _error = e.code == 'NETWORK'
            ? t.common_no_network
            : e.code == 'TIMEOUT'
                ? t.common_server_waking
                : t.common_something_wrong);
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    return AlertDialog(
      title: Text(t.report_title),
      content: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          TextField(
            controller: _reason,
            maxLines: 4,
            decoration: InputDecoration(labelText: t.report_reason),
          ),
          if (_error != null) ...[
            const SizedBox(height: 10),
            Text(
              _error!,
              style: TextStyle(color: Theme.of(context).colorScheme.error),
            ),
          ],
        ],
      ),
      actions: [
        TextButton(
          onPressed: _busy ? null : () => Navigator.pop(context),
          child: Text(t.common_cancel),
        ),
        TextButton(
          onPressed: _busy ? null : _send,
          child: Text(
            t.report_submit,
            style: const TextStyle(fontWeight: FontWeight.w700),
          ),
        ),
      ],
    );
  }
}