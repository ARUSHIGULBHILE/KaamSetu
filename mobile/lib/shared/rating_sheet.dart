import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import '../core/api_error.dart';
import '../core/di.dart';
import '../core/theme.dart';

Future<bool> showRatingSheet(
  BuildContext context, {
  required int jobId,
  required int reviewedUserId,
  required String name,
  required String title,
}) async {
  final result = await showModalBottomSheet<bool>(
    context: context,
    isScrollControlled: true,
    backgroundColor: KColors.cream,
    shape: const RoundedRectangleBorder(
      borderRadius: BorderRadius.vertical(top: Radius.circular(28)),
    ),
    builder: (_) => _RatingSheet(
      jobId: jobId,
      reviewedUserId: reviewedUserId,
      name: name,
      title: title,
    ),
  );
  return result == true;
}

class _RatingSheet extends StatefulWidget {
  final int jobId;
  final int reviewedUserId;
  final String name;
  final String title;
  const _RatingSheet({
    required this.jobId,
    required this.reviewedUserId,
    required this.name,
    required this.title,
  });

  @override
  State<_RatingSheet> createState() => _RatingSheetState();
}

class _RatingSheetState extends State<_RatingSheet> {
  final _comment = TextEditingController();
  int _stars = 0;
  bool _busy = false;
  String? _error;

  @override
  void dispose() {
    _comment.dispose();
    super.dispose();
  }

  String _label(AppLocalizations t, int n) {
    switch (n) {
      case 1:
        return t.rating_1;
      case 2:
        return t.rating_2;
      case 3:
        return t.rating_3;
      case 4:
        return t.rating_4;
      default:
        return t.rating_5;
    }
  }

  String _message(AppLocalizations t, ApiError e) {
    switch (e.code) {
      case 'INVALID_STATE':
      case 'FORBIDDEN':
        return t.review_not_allowed;
      case 'VALIDATION_FAILED':
        return t.review_pick_stars;
      case 'TIMEOUT':
        return t.common_server_waking;
      case 'NETWORK':
        return t.common_no_network;
      default:
        return t.common_something_wrong;
    }
  }

  Future<void> _submit() async {
    final t = AppLocalizations.of(context)!;
    if (_stars == 0) {
      setState(() => _error = t.review_pick_stars);
      return;
    }
    final messenger = ScaffoldMessenger.of(context);
    final nav = Navigator.of(context);
    final repo = context.read<Deps>().reviews;
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      await repo.createReview(
        jobId: widget.jobId,
        reviewedUserId: widget.reviewedUserId,
        rating: _stars,
        comment: _comment.text,
      );
      messenger.showSnackBar(SnackBar(content: Text(t.review_thanks)));
      nav.pop(true);
    } on ApiError catch (e) {
      if (mounted) setState(() => _error = _message(t, e));
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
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
              widget.title,
              style: const TextStyle(
                fontSize: 22,
                fontWeight: FontWeight.w700,
                color: KColors.soil,
              ),
            ),
            const SizedBox(height: 4),
            Text(
              widget.name,
              style: const TextStyle(fontSize: 16, color: Colors.black54),
            ),
            const SizedBox(height: 16),
            Row(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                for (var i = 1; i <= 5; i++)
                  IconButton(
                    iconSize: 40,
                    onPressed: () => setState(() => _stars = i),
                    icon: Icon(
                      i <= _stars ? Icons.star : Icons.star_border,
                      color: KColors.wheat,
                    ),
                  ),
              ],
            ),
            Center(
              child: Text(
                _stars == 0 ? t.review_pick_stars : _label(t, _stars),
                style: const TextStyle(
                  fontSize: 16,
                  fontWeight: FontWeight.w700,
                  color: KColors.soil,
                ),
              ),
            ),
            const SizedBox(height: 14),
            TextField(
              controller: _comment,
              maxLines: 3,
              decoration: InputDecoration(labelText: t.review_comment),
            ),
            if (_error != null) ...[
              const SizedBox(height: 10),
              Text(
                _error!,
                style: TextStyle(color: Theme.of(context).colorScheme.error),
              ),
            ],
            const SizedBox(height: 16),
            ElevatedButton(
              onPressed: _busy ? null : _submit,
              child: _busy
                  ? const SizedBox(
                      height: 24,
                      width: 24,
                      child: CircularProgressIndicator(
                        strokeWidth: 2,
                        color: Colors.white,
                      ),
                    )
                  : Text(t.review_submit),
            ),
          ],
        ),
      ),
    );
  }
}