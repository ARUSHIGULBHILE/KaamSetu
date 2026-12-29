class Review {
  final int id, jobId, reviewerId, reviewedUserId, rating;
  final String reviewerName;
  final String? comment;
  final DateTime createdAt;

  const Review({
    required this.id,
    required this.jobId,
    required this.reviewerId,
    required this.reviewedUserId,
    required this.rating,
    required this.reviewerName,
    required this.createdAt,
    this.comment,
  });

  factory Review.fromJson(Map<String, dynamic> j) => Review(
        id: j['id'],
        jobId: j['jobId'] ?? 0,
        reviewerId: j['reviewerId'] ?? 0,
        reviewedUserId: j['reviewedUserId'] ?? 0,
        rating: j['rating'] ?? 0,
        reviewerName: j['reviewerName'] ?? '',
        comment: j['comment'],
        createdAt: DateTime.parse(j['createdAt']),
      );
}