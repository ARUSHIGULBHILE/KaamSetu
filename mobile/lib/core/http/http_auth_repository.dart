import '../api_client.dart';
import '../models/user.dart';
import '../repositories/auth_repository.dart';

class HttpAuthRepository implements AuthRepository {
  final ApiClient api;
  HttpAuthRepository(this.api);

  AuthResult _result(dynamic data) => AuthResult(
        data['token'] as String,
        User.fromJson(data['user'] as Map<String, dynamic>),
      );

  @override
  Future<AuthResult> login(String phone, String password) async => _result(
        await api.post(
          '/api/auth/login',
          {'phone': phone, 'password': password},
        ),
      );

  @override
  Future<AuthResult> register(Map<String, dynamic> body) async =>
      _result(await api.post('/api/auth/register', body));

  @override
  Future<User> me() async => User.fromJson(await api.get('/api/users/me'));

  @override
  Future<User> updateProfile(Map<String, dynamic> body) async =>
      User.fromJson(await api.put('/api/users/me', body));

  @override
  Future<void> changePassword(String oldPassword, String newPassword) async =>
      api.post('/api/auth/change-password', {
        'oldPassword': oldPassword,
        'newPassword': newPassword,
      });

  @override
  Future<void> deleteAccount() async => api.delete('/api/users/me');
}