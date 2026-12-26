import 'package:flutter/foundation.dart';
import 'models/user.dart';
import 'repositories/auth_repository.dart';
import 'token_storage.dart';

class AuthState extends ChangeNotifier {
  final AuthRepository repo;
  final TokenStorage tokens;
  User? user;
  bool loading = true;

  AuthState(this.repo, this.tokens);

  bool get isLoggedIn => user != null;

  Future<void> restore() async {
    try {
      final token = await tokens.read();
      if (token != null) {
        user = await repo.me();
      }
    } catch (_) {
      try {
        await tokens.clear();
      } catch (_) {}
    }
    loading = false;
    notifyListeners();
  }

  Future<void> login(String phone, String password) async {
    final r = await repo.login(phone, password);
    await tokens.save(r.token);
    user = r.user;
    notifyListeners();
  }

  Future<void> register(Map<String, dynamic> body) async {
    final r = await repo.register(body);
    await tokens.save(r.token);
    user = r.user;
    notifyListeners();
  }

  Future<void> updateProfile(Map<String, dynamic> body) async {
    user = await repo.updateProfile(body);
    notifyListeners();
  }

  Future<void> changePassword(String oldPassword, String newPassword) async {
    await repo.changePassword(oldPassword, newPassword);
    user = await repo.me();
    notifyListeners();
  }

  Future<void> deleteAccount() async {
    await repo.deleteAccount();
    await logout();
  }

  Future<void> logout() async {
    try {
      await tokens.clear();
    } catch (_) {}
    user = null;
    notifyListeners();
  }
}