import 'job.dart';

class Application {
  final int id, jobId;
  final String status;
  final Job? job;
  final String? employerPhone;
  final DateTime appliedAt;

  const Application({
    required this.id,
    required this.jobId,
    required this.status,
    required this.appliedAt,
    this.job,
    this.employerPhone,
  });

  factory Application.fromJson(Map<String, dynamic> j) => Application(
        id: j['id'],
        jobId: j['jobId'] ?? j['job']?['id'] ?? 0,
        status: j['status'] ?? 'PENDING',
        appliedAt: DateTime.parse(j['appliedAt']),
        job: j['job'] == null ? null : Job.fromJson(j['job']),
        employerPhone: j['employerPhone'] ?? j['job']?['employerPhone'],
      );

  bool get canCall => status == 'ACCEPTED' && employerPhone != null;
}