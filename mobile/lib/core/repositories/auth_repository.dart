import '../models/user.dart';

class AuthResult {
  final String token;
  final User user;
  const AuthResult(this.token, this.user);
}

abstract class AuthRepository {
  Future<AuthResult> login(String phone, String password);
  Future<AuthResult> register(Map<String, dynamic> body);
  Future<User> me();
  Future<User> updateProfile(Map<String, dynamic> body);
  Future<void> changePassword(String oldPassword, String newPassword);
  Future<void> deleteAccount();
}