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

  @override
  Future<AuthResult> login(String phone, String password) async {
    await Future.delayed(const Duration(milliseconds: 600));
    _user = phone == '9800000001' ? _employer : _worker;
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
    _user = User(
      id: _user.id,
      name: body['name'] ?? _user.name,
      role: _user.role,
      district: body['district'] ?? _user.district,
      taluka: body['taluka'] ?? _user.taluka,
      village: body['village'] ?? _user.village,
      skills: List<String>.from(body['skills'] ?? _user.skills),
      expectedWage: body['expectedWage'],
      isAvailable: body['isAvailable'] ?? _user.isAvailable,
      ratingAvg: _user.ratingAvg,
      ratingCount: _user.ratingCount,
      phone: _user.phone,
    );
    return _user;
  }
}