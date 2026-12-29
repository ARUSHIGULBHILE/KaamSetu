import '../api_client.dart';
import '../models/review.dart';
import '../models/user.dart';
import '../repositories/user_repository.dart';

class HttpUserRepository implements UserRepository {
  final ApiClient api;
  HttpUserRepository(this.api);

  @override
  Future<User> getUser(int id) async =>
      User.fromJson(await api.get('/api/users/$id'));

  @override
  Future<List<Review>> getReviews(int userId) async {
    final data = await api
        .get('/api/users/$userId/reviews', query: {'page': 0, 'size': 20});
    final list = data is List ? data : (data['content'] as List);
    return list
        .map((e) => Review.fromJson(e as Map<String, dynamic>))
        .toList();
  }
}