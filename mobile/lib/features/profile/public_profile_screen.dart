import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import '../../core/api_error.dart';
import '../../core/di.dart';
import '../../core/models/review.dart';
import '../../core/models/user.dart';
import '../../core/theme.dart';
import '../../shared/categories.dart';
import '../../shared/state_views.dart';

class _ProfileData {
  final User user;
  final List<Review>? reviews;
  const _ProfileData(this.user, this.reviews);
}

class PublicProfileScreen extends StatefulWidget {
  final int userId;
  const PublicProfileScreen({super.key, required this.userId});

  @override
  State<PublicProfileScreen> createState() => _PublicProfileScreenState();
}

class _PublicProfileScreenState extends State<PublicProfileScreen> {
  late Future<_ProfileData> _future;

  @override
  void initState() {
    super.initState();
    _future = _load();
  }

  Future<_ProfileData> _load() async {
    final repo = context.read<Deps>().users;
    final user = await repo.getUser(widget.userId);
    List<Review>? reviews;
    try {
      reviews = await repo.getReviews(widget.userId);
    } on ApiError {
      reviews = null;
    }
    return _ProfileData(user, reviews);
  }

  Widget _stars(double rating, {double size = 20}) {
    final n = rating.round();
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        for (var i = 0; i < 5; i++)
          Icon(
            i < n ? Icons.star : Icons.star_border,
            color: KColors.wheat,
            size: size,
          ),
      ],
    );
  }

  Widget _panel(Widget child) => Container(
        width: double.infinity,
        margin: const EdgeInsets.only(bottom: 14),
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

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    return Scaffold(
      appBar: AppBar(title: Text(t.public_profile_title)),
      body: FutureBuilder<_ProfileData>(
        future: _future,
        builder: (context, snap) {
          if (snap.connectionState != ConnectionState.done) {
            return const LoadingView();
          }
          if (snap.hasError) {
            final err = snap.error is ApiError
                ? snap.error as ApiError
                : const ApiError('UNKNOWN', '');
            return ErrorView(
              error: err,
              onRetry: () => setState(() => _future = _load()),
            );
          }
          return _content(snap.data!, t);
        },
      ),
    );
  }

  Widget _content(_ProfileData data, AppLocalizations t) {
    final u = data.user;
    final isWorker = u.role == 'WORKER';
    final initial =
        u.name.isEmpty ? '?' : String.fromCharCode(u.name.runes.first);

    return ListView(
      padding: const EdgeInsets.all(16),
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
              CircleAvatar(
                radius: 34,
                backgroundColor: KColors.cream,
                child: Text(
                  initial,
                  style: const TextStyle(
                    fontSize: 32,
                    fontWeight: FontWeight.w700,
                    color: KColors.green,
                  ),
                ),
              ),
              const SizedBox(width: 16),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      u.name,
                      style: const TextStyle(
                        color: Colors.white,
                        fontSize: 22,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    Text(
                      isWorker ? t.auth_role_worker : t.auth_role_employer,
                      style: const TextStyle(color: KColors.wheat),
                    ),
                    const SizedBox(height: 6),
                    Row(
                      children: [
                        _stars(u.ratingAvg),
                        const SizedBox(width: 8),
                        Text(
                          '${u.ratingAvg.toStringAsFixed(1)} (${u.ratingCount})',
                          style: const TextStyle(color: Colors.white),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        _panel(
          Row(
            children: [
              const Icon(Icons.location_on, color: KColors.soil),
              const SizedBox(width: 10),
              Expanded(
                child: Text(
                  '${u.village}, ${u.taluka}, ${u.district}',
                  style: const TextStyle(fontSize: 16),
                ),
              ),
            ],
          ),
        ),
        if (isWorker)
          _panel(
            Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                if (u.expectedWage != null)
                  Row(
                    children: [
                      const Icon(Icons.currency_rupee, color: KColors.soil),
                      const SizedBox(width: 10),
                      Text(
                        '${u.expectedWage}',
                        style: const TextStyle(
                          fontSize: 20,
                          fontWeight: FontWeight.w700,
                          color: KColors.green,
                        ),
                      ),
                      const SizedBox(width: 6),
                      Text(t.worker_per_day,
                          style: const TextStyle(color: Colors.black54)),
                    ],
                  ),
                if (u.isAvailable) ...[
                  const SizedBox(height: 10),
                  Container(
                    padding: const EdgeInsets.symmetric(
                        horizontal: 12, vertical: 6),
                    decoration: BoxDecoration(
                      color: KColors.green.withValues(alpha: 0.12),
                      borderRadius: BorderRadius.circular(20),
                    ),
                    child: Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        const Icon(Icons.check_circle,
                            size: 16, color: KColors.green),
                        const SizedBox(width: 6),
                        Text(
                          t.profile_available,
                          style: const TextStyle(
                            color: KColors.green,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
                if (u.skills.isNotEmpty) ...[
                  const SizedBox(height: 14),
                  Text(
                    t.profile_skills,
                    style: const TextStyle(
                      fontWeight: FontWeight.w700,
                      color: KColors.soil,
                    ),
                  ),
                  const SizedBox(height: 8),
                  Wrap(
                    spacing: 8,
                    runSpacing: 8,
                    children: [
                      for (final s in u.skills)
                        Container(
                          padding: const EdgeInsets.symmetric(
                              horizontal: 12, vertical: 6),
                          decoration: BoxDecoration(
                            color: categoryColor(s).withValues(alpha: 0.12),
                            borderRadius: BorderRadius.circular(16),
                          ),
                          child: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Icon(categoryIcon(s),
                                  size: 16, color: categoryColor(s)),
                              const SizedBox(width: 6),
                              Text(
                                categoryLabel(t, s),
                                style: TextStyle(
                                  fontWeight: FontWeight.w600,
                                  color: categoryColor(s),
                                ),
                              ),
                            ],
                          ),
                        ),
                    ],
                  ),
                ],
              ],
            ),
          ),
        Padding(
          padding: const EdgeInsets.fromLTRB(4, 6, 4, 10),
          child: Text(
            t.profile_reviews,
            style: const TextStyle(
              fontSize: 18,
              fontWeight: FontWeight.w700,
              color: KColors.soil,
            ),
          ),
        ),
        if (data.reviews == null)
          _panel(Text(t.reviews_unavailable))
        else if (data.reviews!.isEmpty)
          _panel(Text(t.reviews_none))
        else
          for (final r in data.reviews!)
            _panel(
              Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Expanded(
                        child: Text(
                          r.reviewerName,
                          style: const TextStyle(
                              fontWeight: FontWeight.w700, fontSize: 16),
                        ),
                      ),
                      Text(
                        '${r.createdAt.day}/${r.createdAt.month}/${r.createdAt.year}',
                        style: const TextStyle(color: Colors.black45),
                      ),
                    ],
                  ),
                  const SizedBox(height: 6),
                  _stars(r.rating.toDouble(), size: 18),
                  if (r.comment != null && r.comment!.trim().isNotEmpty) ...[
                    const SizedBox(height: 8),
                    Text(r.comment!),
                  ],
                ],
              ),
            ),
        const SizedBox(height: 16),
      ],
    );
  }
}