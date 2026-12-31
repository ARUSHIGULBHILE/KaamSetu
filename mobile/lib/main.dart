import 'package:material_ui/material_ui.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';
import 'package:kaamsetu/l10n/app_localizations.dart';
import 'core/auth_state.dart';
import 'core/di.dart';
import 'core/locale_state.dart';
import 'core/router.dart';
import 'core/theme.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final deps = Deps();
  final auth = AuthState(deps.auth, deps.tokens);
  deps.api.onUnauthorized = () => auth.logout();
  auth.restore();
  final localeState = LocaleState();
  await localeState.load();
  final router = buildRouter(auth);

  runApp(MultiProvider(
    providers: [
      Provider<Deps>.value(value: deps),
      ChangeNotifierProvider<AuthState>.value(value: auth),
      ChangeNotifierProvider<LocaleState>.value(value: localeState),
    ],
    child: KaamSetuApp(router: router),
  ));
}

class KaamSetuApp extends StatelessWidget {
  final GoRouter router;
  const KaamSetuApp({super.key, required this.router});

  @override
  Widget build(BuildContext context) {
    final locale = context.watch<LocaleState>().locale;
    return MaterialApp.router(
      title: 'KaamSetu',
      debugShowCheckedModeBanner: false,
      theme: buildTheme(),
      routerConfig: router,
      locale: locale,
      localizationsDelegates: [
        AppLocalizations.delegate,
        ...GlobalMaterialLocalizations.delegates,
      ],
      supportedLocales: AppLocalizations.supportedLocales,
      builder: (context, child) => ColoredBox(
        color: const Color(0xFFEDE7D6),
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 560),
            child: child ?? const SizedBox.shrink(),
          ),
        ),
      ),
    );
  }
}