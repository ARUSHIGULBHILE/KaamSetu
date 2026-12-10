import 'package:material_ui/material_ui.dart';

class LocaleState extends ChangeNotifier {
  Locale locale = const Locale('mr');

  void toggle() {
    locale = locale.languageCode == 'mr'
        ? const Locale('en')
        : const Locale('mr');
    notifyListeners();
  }
}