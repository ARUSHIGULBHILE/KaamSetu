import 'package:flutter/widgets.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';

class LocaleState extends ChangeNotifier {
  static const _key = 'lang';
  final _storage = const FlutterSecureStorage();

  Locale locale = const Locale('mr');
  bool chosen = false;

  Future<void> load() async {
    try {
      final v = await _storage.read(key: _key);
      if (v != null && (v == 'mr' || v == 'en')) {
        locale = Locale(v);
        chosen = true;
      }
    } catch (_) {}
  }

  Future<void> setLanguage(String code) async {
    locale = Locale(code);
    chosen = true;
    notifyListeners();
    try {
      await _storage.write(key: _key, value: code);
    } catch (_) {}
  }

  void toggle() => setLanguage(locale.languageCode == 'mr' ? 'en' : 'mr');
}