import '../models/job.dart';

abstract class JobRepository {
  Future<List<Job>> listJobs({
    String? category,
    String? district,
    String? taluka,
    String? q,
    int? minWage,
    DateTime? fromDate,
    int page = 0,
  });
  Future<Job> getJob(int id);
  Future<List<Job>> myJobs();
  Future<Job> createJob(Map<String, dynamic> body);
  Future<Job> updateJob(int id, Map<String, dynamic> body);
  Future<void> cancelJob(int id);
  Future<void> completeJob(int id);
}