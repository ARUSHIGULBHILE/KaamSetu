import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';
import '../../core/api_error.dart';
import '../../core/di.dart';
import '../../core/theme.dart';
import '../../shared/state_views.dart';
import 'admin_repository.dart';

class AdminUsersScreen extends StatefulWidget {
  const AdminUsersScreen({super.key});

  @override
  State<AdminUsersScreen> createState() => _AdminUsersScreenState();
}

class _AdminUsersScreenState extends State<AdminUsersScreen> {
  static const _roles = ['All', 'WORKER', 'EMPLOYER', 'ADMIN'];

  final TextEditingController _search = TextEditingController();
  late final AdminRepository _repo = AdminRepository(context.read<Deps>().api);

  List<AdminUser> _users = [];
  String _selectedRole = 'All';
  bool _loading = true;
  bool _busyAction = false;
  ApiError? _error;

  @override
  void initState() {
    super.initState();
    _load();
  }

  @override
  void dispose() {
    _search.dispose();
    super.dispose();
  }

  Future<void> _load() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final list = await _repo.getUsers(
        q: _search.text,
        role: _selectedRole == 'All' ? null : _selectedRole,
      );
      if (mounted) {
        setState(() {
          _users = list;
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

  Future<void> _toggleBlock(AdminUser user) async {
    final willBlock = !user.isBlocked;
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (d) => AlertDialog(
        title: Text(willBlock ? 'Block user?' : 'Unblock user?'),
        content: Text(
          willBlock
              ? 'Block ${user.name} (${user.phone})? They will be signed out immediately.'
              : 'Restore access for ${user.name} (${user.phone})?',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(d, false),
            child: const Text('Cancel'),
          ),
          TextButton(
            onPressed: () => Navigator.pop(d, true),
            child: Text(willBlock ? 'Block' : 'Unblock'),
          ),
        ],
      ),
    );
    if (confirmed != true || !mounted) return;

    setState(() => _busyAction = true);
    final messenger = ScaffoldMessenger.of(context);
    try {
      if (willBlock) {
        await _repo.blockUser(user.id);
      } else {
        await _repo.unblockUser(user.id);
      }
      await _load();
      messenger.showSnackBar(
        SnackBar(
          content: Text(willBlock ? 'User blocked' : 'User unblocked'),
        ),
      );
    } on ApiError catch (e) {
      messenger.showSnackBar(SnackBar(content: Text(e.message)));
    } finally {
      if (mounted) setState(() => _busyAction = false);
    }
  }

  Future<void> _resetPassword(AdminUser user) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (d) => AlertDialog(
        title: const Text('Reset password?'),
        content: Text(
          'Generate a one-time temporary password for ${user.name} (${user.phone})?',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(d, false),
            child: const Text('Cancel'),
          ),
          TextButton(
            onPressed: () => Navigator.pop(d, true),
            child: const Text('Reset'),
          ),
        ],
      ),
    );
    if (confirmed != true || !mounted) return;

    setState(() => _busyAction = true);
    final messenger = ScaffoldMessenger.of(context);
    try {
      final tempPassword = await _repo.resetPassword(user.id);
      await _load();
      if (!mounted) return;
      await showDialog<void>(
        context: context,
        barrierDismissible: false,
        builder: (d) => AlertDialog(
          title: const Text('Temporary Password'),
          content: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text('Account: ${user.name} (${user.phone})'),
              const SizedBox(height: 12),
              Container(
                width: double.infinity,
                padding: const EdgeInsets.all(14),
                decoration: BoxDecoration(
                  color: KColors.cream,
                  borderRadius: BorderRadius.circular(14),
                  border: Border.all(color: KColors.wheat, width: 1.5),
                ),
                child: Row(
                  children: [
                    Expanded(
                      child: SelectableText(
                        tempPassword,
                        style: const TextStyle(
                          fontSize: 20,
                          fontWeight: FontWeight.w700,
                          letterSpacing: 1.2,
                        ),
                      ),
                    ),
                    IconButton(
                      tooltip: 'Copy',
                      icon: const Icon(Icons.copy, color: KColors.green),
                      onPressed: () {
                        Clipboard.setData(ClipboardData(text: tempPassword));
                        messenger.showSnackBar(
                          const SnackBar(
                            content: Text('Temporary password copied'),
                          ),
                        );
                      },
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 12),
              const Text(
                'This password is shown only once. Share it with the user—they must change it on their next login.',
                style: TextStyle(fontSize: 13, color: KColors.soil),
              ),
            ],
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(d),
              child: const Text('Done'),
            ),
          ],
        ),
      );
    } on ApiError catch (e) {
      messenger.showSnackBar(SnackBar(content: Text(e.message)));
    } finally {
      if (mounted) setState(() => _busyAction = false);
    }
  }

  List<AdminUser> get _visibleUsers {
    final q = _search.text.trim().toLowerCase();
    return _users.where((u) {
      if (_selectedRole != 'All' && u.role != _selectedRole) return false;
      if (q.isEmpty) return true;
      return u.name.toLowerCase().contains(q) || u.phone.contains(q);
    }).toList();
  }

  @override
  Widget build(BuildContext context) {
    final filtered = _visibleUsers;

    Widget content;
    if (_loading) {
      content = const LoadingView();
    } else if (_error != null) {
      content = ErrorView(error: _error!, onRetry: _load);
    } else if (filtered.isEmpty) {
      content = RefreshIndicator(
        onRefresh: _load,
        child: ListView(
          children: const [
            SizedBox(height: 120),
            EmptyView(message: 'No matching users found'),
          ],
        ),
      );
    } else {
      content = RefreshIndicator(
        onRefresh: _load,
        child: ListView.builder(
          padding: const EdgeInsets.fromLTRB(16, 4, 16, 24),
          itemCount: filtered.length,
          itemBuilder: (_, i) {
            final user = filtered[i];
            return _UserCard(
              user: user,
              busy: _busyAction,
              onToggleBlock: () => _toggleBlock(user),
              onResetPassword: () => _resetPassword(user),
            );
          },
        ),
      );
    }

    return Scaffold(
      appBar: AppBar(title: const Text('Users')),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 14, 16, 8),
            child: TextField(
              controller: _search,
              textInputAction: TextInputAction.search,
              onSubmitted: (_) => _load(),
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(
                hintText: 'Search by name or phone',
                prefixIcon: const Icon(Icons.search),
                suffixIcon: _search.text.isEmpty
                    ? null
                    : IconButton(
                        icon: const Icon(Icons.clear),
                        onPressed: () {
                          _search.clear();
                          _load();
                        },
                      ),
              ),
            ),
          ),
          SizedBox(
            height: 48,
            child: ListView.separated(
              padding: const EdgeInsets.symmetric(horizontal: 16),
              scrollDirection: Axis.horizontal,
              itemCount: _roles.length,
              separatorBuilder: (_, _) => const SizedBox(width: 8),
              itemBuilder: (_, i) {
                final r = _roles[i];
                final selected = _selectedRole == r;
                return FilterChip(
                  label: Text(r),
                  selected: selected,
                  selectedColor: KColors.wheat.withValues(alpha: 0.45),
                  onSelected: (_) {
                    setState(() => _selectedRole = r);
                    _load();
                  },
                );
              },
            ),
          ),
          const SizedBox(height: 6),
          Expanded(child: content),
        ],
      ),
    );
  }
}

class _UserCard extends StatelessWidget {
  final AdminUser user;
  final bool busy;
  final VoidCallback onToggleBlock;
  final VoidCallback onResetPassword;

  const _UserCard({
    required this.user,
    required this.busy,
    required this.onToggleBlock,
    required this.onResetPassword,
  });

  Color _roleColor(String role) {
    switch (role) {
      case 'ADMIN':
        return Colors.deepPurple;
      case 'EMPLOYER':
        return KColors.sky;
      default:
        return KColors.green;
    }
  }

  @override
  Widget build(BuildContext context) {
    final roleColor = _roleColor(user.role);
    final statusColor = user.isBlocked ? Colors.red.shade700 : KColors.green;
    final location = [user.village, user.taluka, user.district]
        .where((part) => part.trim().isNotEmpty)
        .join(', ');

    return Container(
      margin: const EdgeInsets.only(bottom: 12),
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
              Expanded(
                child: Text(
                  user.name,
                  style: const TextStyle(
                    fontSize: 18,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ),
              _Badge(label: user.role, color: roleColor),
              const SizedBox(width: 6),
              _Badge(
                label: user.isBlocked ? 'Blocked' : 'Active',
                color: statusColor,
              ),
            ],
          ),
          const SizedBox(height: 8),
          Wrap(
            spacing: 14,
            runSpacing: 6,
            children: [
              _InfoChip(Icons.phone_outlined, user.phone),
              if (location.isNotEmpty)
                _InfoChip(Icons.location_on_outlined, location),
            ],
          ),
          if (!user.isAdmin) ...[
            const SizedBox(height: 12),
            Wrap(
              spacing: 8,
              runSpacing: 8,
              children: [
                OutlinedButton.icon(
                  style: OutlinedButton.styleFrom(
                    minimumSize: const Size(0, 44),
                    foregroundColor:
                        user.isBlocked ? KColors.green : Colors.red.shade700,
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(14),
                    ),
                  ),
                  onPressed: busy ? null : onToggleBlock,
                  icon: Icon(
                    user.isBlocked ? Icons.lock_open : Icons.block,
                    size: 18,
                  ),
                  label: Text(user.isBlocked ? 'Unblock' : 'Block'),
                ),
                ElevatedButton.icon(
                  style: ElevatedButton.styleFrom(
                    minimumSize: const Size(0, 44),
                    padding: const EdgeInsets.symmetric(horizontal: 14),
                  ),
                  onPressed: busy ? null : onResetPassword,
                  icon: const Icon(Icons.key_outlined, size: 18),
                  label: const Text('Reset Password'),
                ),
              ],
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

class _InfoChip extends StatelessWidget {
  final IconData icon;
  final String text;
  const _InfoChip(this.icon, this.text);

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
