import '../models/application.dart';

abstract class ApplicationRepository {
  Future<void> apply(int jobId);
  Future<void> withdraw(int applicationId);
  Future<List<Application>> myApplications();
  Future<List<Application>> jobApplications(int jobId);
  Future<void> setStatus(int applicationId, String status);
}