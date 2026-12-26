import '../repositories/feedback_repository.dart';

class FakeReviewRepository implements ReviewRepository {
  @override
  Future<void> createReview({
    required int jobId,
    required int reviewedUserId,
    required int rating,
    String? comment,
  }) async {
    await Future.delayed(const Duration(milliseconds: 500));
  }
}

class FakeReportRepository implements ReportRepository {
  @override
  Future<void> createReport({
    required String targetType,
    required int targetId,
    required String reason,
  }) async {
    await Future.delayed(const Duration(milliseconds: 500));
  }
}