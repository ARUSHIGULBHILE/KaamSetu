import '../api_client.dart';
import '../models/job.dart';
import '../repositories/job_repository.dart';

class HttpJobRepository implements JobRepository {
  final ApiClient api;
  HttpJobRepository(this.api);

  List<Job> _jobs(dynamic data) {
    final list = data is List ? data : (data['content'] as List);
    return list.map((e) => Job.fromJson(e as Map<String, dynamic>)).toList();
  }

  String _date(DateTime d) => d.toIso8601String().substring(0, 10);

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
    final data = await api.get('/api/jobs', query: {
      if (category != null) 'category': category,
      if (district != null) 'district': district,
      if (taluka != null) 'taluka': taluka,
      if (q != null && q.isNotEmpty) 'q': q,
      if (minWage != null) 'minWage': minWage,
      if (fromDate != null) 'dateFrom': _date(fromDate),
      'page': page,
      'size': 20,
    });
    return _jobs(data);
  }

  @override
  Future<Job> getJob(int id) async =>
      Job.fromJson(await api.get('/api/jobs/$id'));

  @override
  Future<List<Job>> myJobs() async =>
      _jobs(await api.get('/api/jobs/mine', query: {'page': 0, 'size': 20}));

  @override
  Future<Job> createJob(Map<String, dynamic> body) async =>
      Job.fromJson(await api.post('/api/jobs', body));

  @override
  Future<Job> updateJob(int id, Map<String, dynamic> body) async =>
      Job.fromJson(await api.put('/api/jobs/$id', body));

  @override
  Future<void> cancelJob(int id) async => api.post('/api/jobs/$id/cancel');

  @override
  Future<void> completeJob(int id) async => api.post('/api/jobs/$id/complete');
}