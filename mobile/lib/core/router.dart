import '../features/worker/application_sent_screen.dart';
import 'package:material_ui/material_ui.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';
import 'auth_state.dart';
import 'models/job.dart';
import '../features/auth/splash_screen.dart';
import '../features/auth/language_screen.dart';
import '../features/auth/consent_screen.dart';
import '../features/auth/login_screen.dart';
import '../features/auth/register_screen.dart';
import '../features/auth/change_password_screen.dart';
import '../features/help/help_screen.dart';
import '../features/profile/profile_screen.dart';
import '../features/profile/public_profile_screen.dart';
import '../features/worker/job_list_screen.dart';
import '../features/worker/job_detail_screen.dart';
import '../features/worker/my_applications_screen.dart';
import '../features/employer/employer_home_screen.dart';
import '../features/employer/post_job_screen.dart';
import '../features/employer/applicants_screen.dart';

GoRouter buildRouter(AuthState auth) => GoRouter(
      refreshListenable: auth,
      initialLocation: '/splash',
      redirect: (context, state) {
        final loc = state.matchedLocation;
        if (loc == '/splash') return null;
        if (auth.loading) return null;
        final onAuthPage = loc == '/login' ||
            loc == '/register' ||
            loc == '/language' ||
            loc == '/consent';
        if (!auth.isLoggedIn) return onAuthPage ? null : '/login';
        if (auth.user?.mustChangePassword == true &&
            loc != '/change-password') {
          return '/change-password';
        }
        if (onAuthPage) return '/home';
        return null;
      },
      routes: [
        GoRoute(path: '/splash', builder: (_, _) => const SplashScreen()),
        GoRoute(path: '/language', builder: (_, _) => const LanguageScreen()),
        GoRoute(path: '/consent', builder: (_, _) => const ConsentScreen()),
        GoRoute(path: '/login', builder: (_, _) => const LoginScreen()),
                GoRoute(
          path: '/applied',
          builder: (_, _) => const ApplicationSentScreen(),
        ),
        GoRoute(
          path: '/register',
          builder: (_, s) => RegisterScreen(consentAccepted: s.extra == true),
        ),
        GoRoute(
          path: '/change-password',
          builder: (_, _) => const ChangePasswordScreen(),
        ),
        GoRoute(path: '/help', builder: (_, _) => const HelpScreen()),
        GoRoute(path: '/home', builder: (_, _) => const RoleHome()),
        GoRoute(path: '/profile', builder: (_, _) => const ProfileScreen()),
        GoRoute(
          path: '/users/:id',
          builder: (_, s) =>
              PublicProfileScreen(userId: int.parse(s.pathParameters['id']!)),
        ),
        GoRoute(path: '/post-job', builder: (_, _) => const PostJobScreen()),
        GoRoute(
          path: '/edit-job',
          builder: (_, s) => PostJobScreen(job: s.extra as Job?),
        ),
        GoRoute(
          path: '/jobs/:id/applicants',
          builder: (_, s) =>
              ApplicantsScreen(jobId: int.parse(s.pathParameters['id']!)),
        ),
        GoRoute(
          path: '/jobs/:id',
          builder: (_, s) =>
              JobDetailScreen(jobId: int.parse(s.pathParameters['id']!)),
        ),
        GoRoute(
          path: '/my-applications',
          builder: (_, _) => const MyApplicationsScreen(),
        ),
      ],
    );

class RoleHome extends StatelessWidget {
  const RoleHome({super.key});

  @override
  Widget build(BuildContext context) {
    final role = context.watch<AuthState>().user?.role;
    switch (role) {
      case 'WORKER':
        return const JobListScreen();
      case 'EMPLOYER':
        return const EmployerHomeScreen();
      case 'ADMIN':
        return const _AdminPlaceholder();
      default:
        return const Scaffold(body: Center(child: CircularProgressIndicator()));
    }
  }
}

class _AdminPlaceholder extends StatelessWidget {
  const _AdminPlaceholder();

  @override
  Widget build(BuildContext context) => Scaffold(
        appBar: AppBar(
          title: const Text('Admin home (Arushi)'),
          actions: [
            IconButton(
              icon: const Icon(Icons.logout),
              onPressed: () => context.read<AuthState>().logout(),
            ),
          ],
        ),
        body: const Center(child: Text('Admin home (Arushi)')),
      );
}