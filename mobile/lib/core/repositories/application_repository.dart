import '../models/application.dart';

abstract class ApplicationRepository {
  Future<void> apply(int jobId);
  Future<void> withdraw(int applicationId);
  Future<List<Application>> myApplications();
}