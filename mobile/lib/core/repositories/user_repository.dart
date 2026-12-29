import '../models/review.dart';
import '../models/user.dart';

abstract class UserRepository {
  Future<User> getUser(int id);
  Future<List<Review>> getReviews(int userId);
}