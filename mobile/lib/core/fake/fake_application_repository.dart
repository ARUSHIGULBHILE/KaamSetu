import '../api_error.dart';
import '../models/application.dart';
import '../models/user.dart';
import '../repositories/application_repository.dart';
import 'fake_job_repository.dart';

class _Rec {
  final int id;
  final int jobId;
  final User worker;
  String status;
  final DateTime appliedAt;
  _Rec(this.id, this.jobId, this.worker, this.status, this.appliedAt);
}

class FakeApplicationRepository implements ApplicationRepository {
  static int _nextId = 100;
  static const _meId = 1;
  static final _jobsRepo = FakeJobRepository();

  static const _demo = User(
    id: 1,
    name: 'Demo Worker',
    role: 'WORKER',
    district: 'Sangli',
    taluka: 'Miraj',
    village: 'Bedag',
    skills: ['HARVESTING', 'FARMING'],
    expectedWage: 400,
    ratingAvg: 4.5,
    ratingCount: 12,
    phone: '9000000001',
  );
  static const _sunita = User(
    id: 21,
    name: 'Sunita Pawar',
    role: 'WORKER',
    district: 'Sangli',
    taluka: 'Tasgaon',
    village: 'Savalaj',
    skills: ['HARVESTING', 'WEEDING'],
    expectedWage: 450,
    ratingAvg: 4.8,
    ratingCount: 9,
    phone: '9000000021',
  );
  static const _lata = User(
    id: 22,
    name: 'Lata Gaikwad',
    role: 'WORKER',
    district: 'Sangli',
    taluka: 'Miraj',
    village: 'Bedag',
    skills: ['SOWING', 'IRRIGATION'],
    expectedWage: 400,
    ratingAvg: 3.9,
    ratingCount: 4,
    phone: '9000000022',
  );

  static final _recs = <_Rec>[
    _Rec(1, 1, _demo, 'PENDING', DateTime(2026, 12, 8)),
    _Rec(2, 1, _sunita, 'PENDING', DateTime(2026, 12, 8)),
    _Rec(3, 1, _lata, 'PENDING', DateTime(2026, 12, 9)),
    _Rec(4, 2, _demo, 'PENDING', DateTime(2026, 12, 9)),
  ];

  Future<void> _delay() => Future.delayed(const Duration(milliseconds: 500));

  User _view(User u, bool showPhone) => showPhone
      ? u
      : User(
          id: u.id,
          name: u.name,
          role: u.role,
          district: u.district,
          taluka: u.taluka,
          village: u.village,
          skills: u.skills,
          expectedWage: u.expectedWage,
          isAvailable: u.isAvailable,
          ratingAvg: u.ratingAvg,
          ratingCount: u.ratingCount,
        );

  Future<Application> _toApp(_Rec r) async {
    final job = await _jobsRepo.getJob(r.jobId);
    final accepted = r.status == 'ACCEPTED';
    return Application(
      id: r.id,
      jobId: r.jobId,
      status: r.status,
      appliedAt: r.appliedAt,
      job: job,
      worker: _view(r.worker, accepted),
      employerPhone: accepted ? '98000000${job.employerId}' : null,
    );
  }

  @override
  Future<void> apply(int jobId) async {
    await _delay();
    if (_recs.any((r) => r.jobId == jobId && r.worker.id == _meId)) {
      throw const ApiError('ALREADY_APPLIED', 'Already applied');
    }
    _recs.add(_Rec(_nextId++, jobId, _demo, 'PENDING', DateTime.now()));
  }

  @override
  Future<void> withdraw(int applicationId) async {
    await _delay();
    _recs.firstWhere((r) => r.id == applicationId).status = 'WITHDRAWN';
  }

  @override
  Future<List<Application>> myApplications() async {
    await _delay();
    final mine = _recs.where((r) => r.worker.id == _meId).toList();
    return Future.wait(mine.map(_toApp));
  }

  @override
  Future<List<Application>> jobApplications(int jobId) async {
    await _delay();
    final list = _recs.where((r) => r.jobId == jobId).toList();
    return Future.wait(list.map(_toApp));
  }

  @override
  Future<void> setStatus(int applicationId, String status) async {
    await _delay();
    final r = _recs.firstWhere((x) => x.id == applicationId);
    if (r.status == 'ACCEPTED' && status == 'REJECTED') {
      throw const ApiError('INVALID_STATE', 'Already accepted');
    }
    if (status == 'ACCEPTED') {
      final job = await _jobsRepo.getJob(r.jobId);
      final accepted = _recs
          .where((x) => x.jobId == r.jobId && x.status == 'ACCEPTED')
          .length;
      if (accepted >= job.workersRequired) {
        throw const ApiError('JOB_FULL', 'No places left');
      }
    }
    r.status = status;
  }
}