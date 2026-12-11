import '../api_client.dart';
import '../models/application.dart';
import '../repositories/application_repository.dart';

class HttpApplicationRepository implements ApplicationRepository {
  final ApiClient api;
  HttpApplicationRepository(this.api);

  List<Application> _list(dynamic data) {
    final list = data is List ? data : (data['content'] as List);
    return list
        .map((e) => Application.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  @override
  Future<void> apply(int jobId) async =>
      api.post('/api/jobs/$jobId/applications');

  @override
  Future<void> withdraw(int applicationId) async =>
      api.post('/api/applications/$applicationId/withdraw');

  @override
  Future<List<Application>> myApplications() async => _list(
      await api.get('/api/applications/mine', query: {'page': 0, 'size': 20}));

  @override
  Future<List<Application>> jobApplications(int jobId) async => _list(
      await api.get('/api/jobs/$jobId/applications',
          query: {'page': 0, 'size': 50}));

  @override
  Future<void> setStatus(int applicationId, String status) async =>
      api.put('/api/applications/$applicationId/status', {'status': status});
}