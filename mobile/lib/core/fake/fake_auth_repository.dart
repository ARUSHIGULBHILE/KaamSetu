import '../api_error.dart';
import '../models/user.dart';
import '../repositories/auth_repository.dart';

class FakeAuthRepository implements AuthRepository {
  static const _worker = User(
    id: 1,
    name: 'Demo Worker',
    role: 'WORKER',
    district: 'Sangli',
    taluka: 'Miraj',
    village: 'Bedag',
    phone: '9000000001',
    skills: ['HARVESTING', 'FARMING'],
    expectedWage: 400,
    ratingAvg: 4.5,
    ratingCount: 12,
  );

  static const _forced = User(
    id: 1,
    name: 'Demo Worker',
    role: 'WORKER',
    district: 'Sangli',
    taluka: 'Miraj',
    village: 'Bedag',
    phone: '9800000002',
    mustChangePassword: true,
  );

  static const _employer = User(
    id: 10,
    name: 'Ramesh Patil',
    role: 'EMPLOYER',
    district: 'Sangli',
    taluka: 'Tasgaon',
    village: 'Savalaj',
    phone: '9800000001',
  );

  static User _user = _worker;

  User _copy(User u, {bool? mustChange, Map<String, dynamic>? body}) => User(
        id: u.id,
        name: body?['name'] ?? u.name,
        role: u.role,
        district: body?['district'] ?? u.district,
        taluka: body?['taluka'] ?? u.taluka,
        village: body?['village'] ?? u.village,
        skills: body == null
            ? u.skills
            : List<String>.from(body['skills'] ?? u.skills),
        expectedWage: body == null ? u.expectedWage : body['expectedWage'],
        isAvailable: body?['isAvailable'] ?? u.isAvailable,
        ratingAvg: u.ratingAvg,
        ratingCount: u.ratingCount,
        phone: u.phone,
        preferredLanguage: u.preferredLanguage,
        mustChangePassword: mustChange ?? u.mustChangePassword,
      );

  @override
  Future<AuthResult> login(String phone, String password) async {
    await Future.delayed(const Duration(milliseconds: 600));
    _user = phone == '9800000001'
        ? _employer
        : phone == '9800000002'
            ? _forced
            : _worker;
    return AuthResult('fake-token', _user);
  }

  @override
  Future<AuthResult> register(Map<String, dynamic> body) async {
    await Future.delayed(const Duration(milliseconds: 800));
    if (body['phone'] == '9999999999') {
      throw const ApiError('PHONE_TAKEN', 'Phone already registered');
    }
    _user = User(
      id: 2,
      name: body['name'] ?? '',
      role: body['role'] ?? 'WORKER',
      district: body['district'] ?? '',
      taluka: body['taluka'] ?? '',
      village: body['village'] ?? '',
      phone: body['phone'],
    );
    return AuthResult('fake-token', _user);
  }

  @override
  Future<User> me() async => _user;

  @override
  Future<User> updateProfile(Map<String, dynamic> body) async {
    await Future.delayed(const Duration(milliseconds: 600));
    _user = _copy(_user, body: body);
    return _user;
  }

  @override
  Future<void> changePassword(String oldPassword, String newPassword) async {
    await Future.delayed(const Duration(milliseconds: 600));
    if (oldPassword == 'wrongpass') {
      throw const ApiError('UNAUTHORIZED', 'Wrong current password', 401);
    }
    _user = _copy(_user, mustChange: false);
  }

  @override
  Future<void> deleteAccount() async {
    await Future.delayed(const Duration(milliseconds: 600));
  }
}