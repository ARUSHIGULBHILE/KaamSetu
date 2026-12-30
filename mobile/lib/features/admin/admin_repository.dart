import '../../core/api_client.dart';
import '../../core/api_error.dart';

class AdminStats {
  final int workers;
  final int employers;
  final int jobs;
  final int applications;
  final int acceptedApplications;
  final int completedJobs;
  final int? openReports;

  const AdminStats({
    required this.workers,
    required this.employers,
    required this.jobs,
    required this.applications,
    required this.acceptedApplications,
    required this.completedJobs,
    this.openReports,
  });

  factory AdminStats.fromJson(Map<String, dynamic> j) => AdminStats(
        workers: _asInt(j['workers']),
        employers: _asInt(j['employers']),
        jobs: _asInt(j['jobs']),
        applications: _asInt(j['applications']),
        acceptedApplications: _asInt(j['acceptedApplications']),
        completedJobs: _asInt(j['completedJobs']),
        openReports: _asNullableInt(j['openReports']),
      );
}

class AdminUser {
  final int id;
  final String name;
  final String phone;
  final String? email;
  final String role;
  final String district;
  final String taluka;
  final String village;
  final List<String> skills;
  final int? expectedWage;
  final bool isAvailable;
  final String preferredLanguage;
  final bool mustChangePassword;
  final bool isBlocked;
  final bool isTest;
  final DateTime? createdAt;

  const AdminUser({
    required this.id,
    required this.name,
    required this.phone,
    this.email,
    required this.role,
    required this.district,
    required this.taluka,
    required this.village,
    this.skills = const [],
    this.expectedWage,
    this.isAvailable = true,
    this.preferredLanguage = 'mr',
    this.mustChangePassword = false,
    this.isBlocked = false,
    this.isTest = false,
    this.createdAt,
  });

  factory AdminUser.fromJson(Map<String, dynamic> j) => AdminUser(
        id: _asInt(j['id']),
        name: '${j['name'] ?? ''}',
        phone: '${j['phone'] ?? ''}',
        email: j['email']?.toString(),
        role: '${j['role'] ?? 'WORKER'}',
        district: '${j['district'] ?? ''}',
        taluka: '${j['taluka'] ?? ''}',
        village: '${j['village'] ?? ''}',
        skills: (j['skills'] is List)
            ? (j['skills'] as List).map((e) => '$e').toList()
            : const [],
        expectedWage: _asNullableInt(j['expectedWage']),
        isAvailable: j['isAvailable'] == true,
        preferredLanguage: '${j['preferredLanguage'] ?? 'mr'}',
        mustChangePassword: j['mustChangePassword'] == true,
        isBlocked: (j['isBlocked'] ?? j['blocked']) == true,
        isTest: j['isTest'] == true,
        createdAt: _parseDate(j['createdAt']),
      );

  bool get isAdmin => role == 'ADMIN';
}

class AdminJob {
  final int id;
  final int employerId;
  final String employerName;
  final String title;
  final String description;
  final String category;
  final int wage;
  final String wageType;
  final String district;
  final String taluka;
  final String village;
  final DateTime? jobDate;
  final int workersRequired;
  final int acceptedCount;
  final String status;
  final DateTime? createdAt;

  const AdminJob({
    required this.id,
    required this.employerId,
    required this.employerName,
    required this.title,
    required this.description,
    required this.category,
    required this.wage,
    required this.wageType,
    required this.district,
    required this.taluka,
    required this.village,
    this.jobDate,
    required this.workersRequired,
    required this.acceptedCount,
    required this.status,
    this.createdAt,
  });

  factory AdminJob.fromJson(Map<String, dynamic> j) => AdminJob(
        id: _asInt(j['id']),
        employerId: _asInt(j['employerId']),
        employerName: '${j['employerName'] ?? ''}',
        title: '${j['title'] ?? ''}',
        description: '${j['description'] ?? ''}',
        category: '${j['category'] ?? 'OTHER'}',
        wage: _asInt(j['wage']),
        wageType: '${j['wageType'] ?? 'PER_DAY'}',
        district: '${j['district'] ?? ''}',
        taluka: '${j['taluka'] ?? ''}',
        village: '${j['village'] ?? ''}',
        jobDate: _parseDate(j['jobDate']),
        workersRequired: _asInt(j['workersRequired'], fallback: 1),
        acceptedCount: _asInt(j['acceptedCount']),
        status: '${j['status'] ?? 'OPEN'}',
        createdAt: _parseDate(j['createdAt']),
      );

  bool get isActive => status == 'OPEN' || status == 'ASSIGNED';
}

class AdminReport {
  final int id;
  final int reporterId;
  final String? reporterName;
  final String targetType;
  final int targetId;
  final String reason;
  final String status;
  final DateTime? createdAt;

  const AdminReport({
    required this.id,
    required this.reporterId,
    this.reporterName,
    required this.targetType,
    required this.targetId,
    required this.reason,
    required this.status,
    this.createdAt,
  });

  factory AdminReport.fromJson(Map<String, dynamic> j) => AdminReport(
        id: _asInt(j['id']),
        reporterId: _asInt(j['reporterId']),
        reporterName: j['reporterName']?.toString(),
        targetType: '${j['targetType'] ?? 'JOB'}',
        targetId: _asInt(j['targetId']),
        reason: '${j['reason'] ?? ''}',
        status: '${j['status'] ?? 'OPEN'}',
        createdAt: _parseDate(j['createdAt']),
      );

  bool get isOpen => status == 'OPEN';
}

class AdminRepository {
  final ApiClient api;
  AdminRepository(this.api);

  List<Map<String, dynamic>> _extractList(dynamic data) {
    final raw = data is List
        ? data
        : (data is Map && data['content'] is List
            ? data['content'] as List
            : const []);
    return raw.whereType<Map>().map((e) => Map<String, dynamic>.from(e)).toList();
  }

  Future<AdminStats> getStats() async {
    final data = await api.get('/api/admin/stats');
    if (data is Map) {
      return AdminStats.fromJson(Map<String, dynamic>.from(data));
    }
    return const AdminStats(
      workers: 0,
      employers: 0,
      jobs: 0,
      applications: 0,
      acceptedApplications: 0,
      completedJobs: 0,
    );
  }

  Future<List<AdminUser>> getUsers({
    String? q,
    String? role,
    int page = 0,
    int size = 50,
  }) async {
    final query = <String, dynamic>{
      'page': page,
      'size': size,
      if (q != null && q.trim().isNotEmpty) 'q': q.trim(),
      if (role != null && role.trim().isNotEmpty) 'role': role.trim(),
    };
    final data = await api.get('/api/admin/users', query: query);
    return _extractList(data).map(AdminUser.fromJson).toList();
  }

  Future<void> blockUser(int id) async {
    await api.put('/api/admin/users/$id/block');
  }

  Future<void> unblockUser(int id) async {
    await api.put('/api/admin/users/$id/unblock');
  }

  Future<String> resetPassword(int id) async {
    final data = await api.post('/api/admin/users/$id/reset-password');
    if (data is Map && data['temporaryPassword'] != null) {
      final pw = data['temporaryPassword'].toString();
      if (pw.isNotEmpty) return pw;
    }
    throw const ApiError('UNKNOWN', 'Temporary password missing in response');
  }

  Future<List<AdminJob>> getJobs({int page = 0, int size = 50}) async {
    final data = await api.get('/api/admin/jobs', query: {
      'page': page,
      'size': size,
    });
    return _extractList(data).map(AdminJob.fromJson).toList();
  }

  Future<void> removeJob(int id) async {
    await api.post('/api/admin/jobs/$id/remove');
  }

  Future<List<AdminReport>> getReports({int page = 0, int size = 50}) async {
    final data = await api.get('/api/admin/reports', query: {
      'page': page,
      'size': size,
    });
    return _extractList(data).map(AdminReport.fromJson).toList();
  }

  Future<void> resolveReport(int id) async {
    await api.put('/api/admin/reports/$id/resolve');
  }
}

int _asInt(dynamic v, {int fallback = 0}) {
  if (v is int) return v;
  if (v is num) return v.toInt();
  if (v is String) return int.tryParse(v) ?? fallback;
  return fallback;
}

int? _asNullableInt(dynamic v) {
  if (v == null) return null;
  if (v is int) return v;
  if (v is num) return v.toInt();
  if (v is String) return int.tryParse(v);
  return null;
}

DateTime? _parseDate(dynamic v) {
  if (v == null) return null;
  return DateTime.tryParse('$v');
}
