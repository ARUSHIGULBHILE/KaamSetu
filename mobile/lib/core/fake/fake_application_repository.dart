import '../models/application.dart';
import '../repositories/application_repository.dart';
import 'fake_job_repository.dart';

class FakeApplicationRepository implements ApplicationRepository {
  Future<void> _delay() => Future.delayed(const Duration(milliseconds: 600));

  @override
  Future<void> apply(int jobId) => _delay();

  @override
  Future<void> withdraw(int applicationId) => _delay();

  @override
  Future<List<Application>> myApplications() async {
    await _delay();
    final repo = FakeJobRepository();
    final j1 = await repo.getJob(1);
    final j2 = await repo.getJob(2);
    return [
      Application(
        id: 1,
        jobId: 1,
        status: 'ACCEPTED',
        appliedAt: DateTime(2026, 12, 5),
        job: j1,
        employerPhone: '9000000010',
      ),
      Application(
        id: 2,
        jobId: 2,
        status: 'PENDING',
        appliedAt: DateTime(2026, 12, 6),
        job: j2,
      ),
    ];
  }
}