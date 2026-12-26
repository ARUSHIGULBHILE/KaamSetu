abstract class ReviewRepository {
  Future<void> createReview({
    required int jobId,
    required int reviewedUserId,
    required int rating,
    String? comment,
  });
}

abstract class ReportRepository {
  Future<void> createReport({
    required String targetType,
    required int targetId,
    required String reason,
  });
}