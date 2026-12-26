import '../api_client.dart';
import '../repositories/feedback_repository.dart';

class HttpReviewRepository implements ReviewRepository {
  final ApiClient api;
  HttpReviewRepository(this.api);

  @override
  Future<void> createReview({
    required int jobId,
    required int reviewedUserId,
    required int rating,
    String? comment,
  }) async =>
      api.post('/api/reviews', {
        'jobId': jobId,
        'reviewedUserId': reviewedUserId,
        'rating': rating,
        if (comment != null && comment.trim().isNotEmpty)
          'comment': comment.trim(),
      });
}

class HttpReportRepository implements ReportRepository {
  final ApiClient api;
  HttpReportRepository(this.api);

  @override
  Future<void> createReport({
    required String targetType,
    required int targetId,
    required String reason,
  }) async =>
      api.post('/api/reports', {
        'targetType': targetType,
        'targetId': targetId,
        'reason': reason.trim(),
      });
}