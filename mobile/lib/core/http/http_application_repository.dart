import '../api_client.dart';
import '../models/application.dart';
import '../repositories/application_repository.dart';

class HttpApplicationRepository implements ApplicationRepository {
  final ApiClient api;
  HttpApplicationRepository(this.api);

  @override
  Future<void> apply(int jobId) async =>
      api.post('/api/jobs/$jobId/applications');

  @override
  Future<void> withdraw(int applicationId) async =>
      api.post('/api/applications/$applicationId/withdraw');

  @override
  Future<List<Application>> myApplications() async {
    final data = await api
        .get('/api/applications/mine', query: {'page': 0, 'size': 20});
    final list = data is List ? data : (data['content'] as List);
    return list
        .map((e) => Application.fromJson(e as Map<String, dynamic>))
        .toList();
  }
}