import '../models/job.dart';
import '../repositories/job_repository.dart';

class FakeJobRepository implements JobRepository {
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
      'jobDate': '2026-12-15',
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
      'jobDate': '2026-12-18',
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
      'category': 'tractor_machinery',
      'wage': 700,
      'wageType': 'PER_DAY',
      'district': 'Satara',
      'taluka': 'Karad',
      'village': 'Malkapur',
      'jobDate': '2026-12-20',
      'workersRequired': 1,
      'acceptedCount': 0,
      'status': 'OPEN',
    },
  ];

  Future<void> _delay() => Future.delayed(const Duration(milliseconds: 700));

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
  Future<List<Job>> myJobs() async => listJobs();

  @override
  Future<Job> createJob(Map<String, dynamic> body) async => getJob(1);

  @override
  Future<void> cancelJob(int id) async => _delay();

  @override
  Future<void> completeJob(int id) async => _delay();
}