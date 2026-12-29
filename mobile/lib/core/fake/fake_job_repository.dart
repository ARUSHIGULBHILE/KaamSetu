import '../api_error.dart';
import '../models/job.dart';
import '../repositories/job_repository.dart';

class FakeJobRepository implements JobRepository {
  static int _nextId = 100;

  static final _fixtures = <Map<String, dynamic>>[
    {
      'id': 1,
      'employerId': 10,
      'employerName': 'Ramesh Patil',
      'title': 'Grape harvesting',
      'description': 'Harvest 2 acres of grapes.',
      'category': 'HARVESTING',
      'wage': 400,
      'wageType': 'PER_DAY',
      'district': 'Sangli',
      'taluka': 'Tasgaon',
      'village': 'Savalaj',
      'jobDate': '2026-12-30',
      'workersRequired': 5,
      'acceptedCount': 2,
      'status': 'OPEN',
    },
    {
      'id': 2,
      'employerId': 11,
      'employerName': 'Sunita Jadhav',
      'title': 'Irrigation pipe fitting',
      'description': 'Fit drip pipes.',
      'category': 'IRRIGATION',
      'wage': 3000,
      'wageType': 'FIXED',
      'district': 'Sangli',
      'taluka': 'Miraj',
      'village': 'Bedag',
      'jobDate': '2027-01-02',
      'workersRequired': 2,
      'acceptedCount': 0,
      'status': 'OPEN',
    },
    {
      'id': 3,
      'employerId': 12,
      'employerName': 'Anil Shinde',
      'title': 'Tractor driver needed',
      'description': 'Ploughing for 3 days.',
      'category': 'PLOWING',
      'wage': 700,
      'wageType': 'PER_DAY',
      'district': 'Satara',
      'taluka': 'Karad',
      'village': 'Malkapur',
      'jobDate': '2027-01-05',
      'workersRequired': 1,
      'acceptedCount': 0,
      'status': 'OPEN',
    },
  ];

  Future<void> _delay() => Future.delayed(const Duration(milliseconds: 700));

  void _setStatus(int id, String status) {
    final i = _fixtures.indexWhere((j) => j['id'] == id);
    if (i >= 0) _fixtures[i]['status'] = status;
  }

  @override
  Future<List<Job>> listJobs({
    String? category,
    String? district,
    String? taluka,
    String? q,
    int? minWage,
    DateTime? fromDate,
    int page = 0,
  }) async {
    await _delay();
    bool has(String value, String? part) =>
        part == null || value.toLowerCase().contains(part.toLowerCase());
    return _fixtures
        .map(Job.fromJson)
        .where((j) => j.status == 'OPEN')
        .where((j) => category == null || j.category == category)
        .where((j) => has(j.district, district))
        .where((j) => has(j.taluka, taluka))
        .where((j) => has(j.title, q))
        .where((j) => minWage == null || j.wage >= minWage)
        .where((j) => fromDate == null || !j.jobDate.isBefore(fromDate))
        .toList();
  }

  @override
  Future<Job> getJob(int id) async {
    await _delay();
    return Job.fromJson(_fixtures.firstWhere((j) => j['id'] == id));
  }

  @override
  Future<List<Job>> myJobs() async {
    await _delay();
    return _fixtures
        .where((j) => j['employerId'] == 10)
        .map(Job.fromJson)
        .toList();
  }

  @override
  Future<Job> createJob(Map<String, dynamic> body) async {
    await _delay();
    final job = <String, dynamic>{
      ...body,
      'id': _nextId++,
      'employerId': 10,
      'employerName': 'Ramesh Patil',
      'acceptedCount': 0,
      'status': 'OPEN',
    };
    _fixtures.insert(0, job);
    return Job.fromJson(job);
  }

  @override
  Future<Job> updateJob(int id, Map<String, dynamic> body) async {
    await _delay();
    final i = _fixtures.indexWhere((j) => j['id'] == id);
    if (i < 0) throw const ApiError('NOT_FOUND', 'Job not found', 404);
    if (_fixtures[i]['status'] != 'OPEN') {
      throw const ApiError('INVALID_STATE', 'Only open jobs can be edited', 409);
    }
    _fixtures[i] = {..._fixtures[i], ...body};
    return Job.fromJson(_fixtures[i]);
  }

  @override
  Future<void> cancelJob(int id) async {
    await _delay();
    _setStatus(id, 'CANCELLED');
  }

  @override
  Future<void> completeJob(int id) async {
    await _delay();
    _setStatus(id, 'COMPLETED');
  }
}