import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';
import '../../core/api_error.dart';
import '../../core/auth_state.dart';
import '../../core/di.dart';
import '../../core/theme.dart';
import '../../shared/state_views.dart';
import 'admin_jobs_screen.dart';
import 'admin_reports_screen.dart';
import 'admin_repository.dart';
import 'admin_users_screen.dart';

class _AdminStatsState extends ChangeNotifier {
  final AdminRepository repo;
  _AdminStatsState(this.repo);

  AdminStats? stats;
  bool loading = false;
  ApiError? error;

  Future<void> load() async {
    loading = true;
    error = null;
    notifyListeners();
    try {
      stats = await repo.getStats();
    } on ApiError catch (e) {
      error = e;
    }
    loading = false;
    notifyListeners();
  }
}

class AdminHomeScreen extends StatelessWidget {
  const AdminHomeScreen({super.key});

  @override
  Widget build(BuildContext context) => ChangeNotifierProvider(
        create: (c) =>
            _AdminStatsState(AdminRepository(c.read<Deps>().api))..load(),
        child: const _AdminHomeView(),
      );
}

class _AdminHomeView extends StatelessWidget {
  const _AdminHomeView();

  Future<void> _openAndRefresh(BuildContext context, Widget screen) async {
    final state = context.read<_AdminStatsState>();
    await Navigator.push(context, MaterialPageRoute(builder: (_) => screen));
    await state.load();
  }

  @override
  Widget build(BuildContext context) {
    final state = context.watch<_AdminStatsState>();
    final adminName = context.watch<AuthState>().user?.name ?? '';

    Widget body;
    if (state.loading && state.stats == null) {
      body = const LoadingView();
    } else if (state.error != null && state.stats == null) {
      body = ErrorView(error: state.error!, onRetry: state.load);
    } else {
      final s = state.stats;
      if (s == null) {
        body = const EmptyView(message: 'No statistics available');
      } else {
        final cards = [
          _StatItem('Workers', s.workers, Icons.engineering_outlined, KColors.green),
          _StatItem('Employers', s.employers, Icons.storefront_outlined, KColors.sky),
          _StatItem('Jobs', s.jobs, Icons.work_outline, const Color(0xFFEF6C00)),
          _StatItem('Applications', s.applications, Icons.assignment_outlined, KColors.soil),
          _StatItem('Accepted', s.acceptedApplications, Icons.check_circle_outline, KColors.greenDark),
          _StatItem('Completed', s.completedJobs, Icons.task_alt_outlined, const Color(0xFF00897B)),
          if (s.openReports != null)
            _StatItem('Open Reports', s.openReports!, Icons.flag_outlined, Colors.red.shade700),
        ];

        body = RefreshIndicator(
          onRefresh: state.load,
          child: ListView(
            padding: const EdgeInsets.fromLTRB(16, 16, 16, 28),
            children: [
              GridView.builder(
                shrinkWrap: true,
                physics: const NeverScrollableScrollPhysics(),
                itemCount: cards.length,
                gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
                  crossAxisCount: 2,
                  mainAxisSpacing: 12,
                  crossAxisSpacing: 12,
                  childAspectRatio: 1.45,
                ),
                itemBuilder: (_, i) => _StatCard(item: cards[i]),
              ),
              const SizedBox(height: 20),
              const Text(
                'Management',
                style: TextStyle(
                  fontSize: 18,
                  fontWeight: FontWeight.w700,
                  color: KColors.soil,
                ),
              ),
              const SizedBox(height: 10),
              _NavCard(
                icon: Icons.people_outline,
                color: KColors.green,
                title: 'Users',
                subtitle: 'Search users, block/unblock accounts, reset passwords',
                onTap: () => _openAndRefresh(context, const AdminUsersScreen()),
              ),
              _NavCard(
                icon: Icons.work_outline,
                color: const Color(0xFFEF6C00),
                title: 'Jobs Moderation',
                subtitle: 'Inspect active job listings and remove violations',
                onTap: () => _openAndRefresh(context, const AdminJobsScreen()),
              ),
              _NavCard(
                icon: Icons.flag_outlined,
                color: Colors.red.shade700,
                title: 'Reports Moderation',
                subtitle: 'Review user and job reports and mark resolved',
                onTap: () => _openAndRefresh(context, const AdminReportsScreen()),
              ),
            ],
          ),
        );
      }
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
              borderRadius: BorderRadius.vertical(bottom: Radius.circular(28)),
            ),
            child: Row(
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      if (adminName.isNotEmpty)
                        Text(
                          adminName,
                          style: const TextStyle(
                            color: Colors.white70,
                            fontSize: 15,
                          ),
                        ),
                      const Text(
                        'Admin Dashboard',
                        style: TextStyle(
                          color: Colors.white,
                          fontSize: 26,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                      const SizedBox(height: 2),
                      const Text(
                        'Platform overview & moderation',
                        style: TextStyle(color: KColors.wheat, fontSize: 15),
                      ),
                    ],
                  ),
                ),
                Padding(
                  padding: const EdgeInsets.only(left: 8),
                  child: Material(
                    color: Colors.white.withValues(alpha: 0.18),
                    shape: const CircleBorder(),
                    child: InkWell(
                      customBorder: const CircleBorder(),
                      onTap: () => context.read<AuthState>().logout(),
                      child: const Padding(
                        padding: EdgeInsets.all(10),
                        child: Icon(Icons.logout, color: Colors.white, size: 22),
                      ),
                    ),
                  ),
                ),
              ],
            ),
          ),
          Expanded(child: body),
        ],
      ),
    );
  }
}

class _StatItem {
  final String label;
  final int count;
  final IconData icon;
  final Color color;
  const _StatItem(this.label, this.count, this.icon, this.color);
}

class _StatCard extends StatelessWidget {
  final _StatItem item;
  const _StatCard({required this.item});

  @override
  Widget build(BuildContext context) => Container(
        padding: const EdgeInsets.all(14),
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
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Row(
              children: [
                Container(
                  width: 36,
                  height: 36,
                  decoration: BoxDecoration(
                    color: item.color.withValues(alpha: 0.12),
                    borderRadius: BorderRadius.circular(12),
                  ),
                  child: Icon(item.icon, color: item.color, size: 20),
                ),
                const Spacer(),
                Text(
                  '${item.count}',
                  style: TextStyle(
                    fontSize: 26,
                    fontWeight: FontWeight.w700,
                    color: item.color,
                  ),
                ),
              ],
            ),
            Text(
              item.label,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: const TextStyle(
                fontSize: 15,
                fontWeight: FontWeight.w700,
                color: KColors.soil,
              ),
            ),
          ],
        ),
      );
}

class _NavCard extends StatelessWidget {
  final IconData icon;
  final Color color;
  final String title;
  final String subtitle;
  final VoidCallback onTap;

  const _NavCard({
    required this.icon,
    required this.color,
    required this.title,
    required this.subtitle,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) => Container(
        margin: const EdgeInsets.only(bottom: 12),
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
          borderRadius: BorderRadius.circular(20),
          child: InkWell(
            borderRadius: BorderRadius.circular(20),
            onTap: onTap,
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Row(
                children: [
                  Container(
                    width: 52,
                    height: 52,
                    decoration: BoxDecoration(
                      color: color.withValues(alpha: 0.12),
                      borderRadius: BorderRadius.circular(16),
                    ),
                    child: Icon(icon, color: color, size: 26),
                  ),
                  const SizedBox(width: 14),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          title,
                          style: const TextStyle(
                            fontSize: 18,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                        const SizedBox(height: 2),
                        Text(
                          subtitle,
                          style: const TextStyle(
                            fontSize: 14,
                            color: Colors.black54,
                          ),
                        ),
                      ],
                    ),
                  ),
                  const Icon(Icons.chevron_right, color: KColors.soil),
                ],
              ),
            ),
          ),
        ),
      );
}
