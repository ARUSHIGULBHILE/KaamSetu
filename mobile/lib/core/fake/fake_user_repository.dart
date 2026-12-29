import '../api_error.dart';
import '../models/review.dart';
import '../models/user.dart';
import '../repositories/user_repository.dart';

class FakeUserRepository implements UserRepository {
  static const _users = <int, User>{
    1: User(
      id: 1,
      name: 'Demo Worker',
      role: 'WORKER',
      district: 'Sangli',
      taluka: 'Miraj',
      village: 'Bedag',
      skills: ['HARVESTING', 'FARMING'],
      expectedWage: 400,
      ratingAvg: 4.5,
      ratingCount: 12,
    ),
    21: User(
      id: 21,
      name: 'Sunita Pawar',
      role: 'WORKER',
      district: 'Sangli',
      taluka: 'Tasgaon',
      village: 'Savalaj',
      skills: ['HARVESTING', 'WEEDING'],
      expectedWage: 450,
      ratingAvg: 4.8,
      ratingCount: 9,
    ),
    22: User(
      id: 22,
      name: 'Lata Gaikwad',
      role: 'WORKER',
      district: 'Sangli',
      taluka: 'Miraj',
      village: 'Bedag',
      skills: ['SOWING', 'IRRIGATION'],
      expectedWage: 400,
      ratingAvg: 3.9,
      ratingCount: 4,
    ),
    10: User(
      id: 10,
      name: 'Ramesh Patil',
      role: 'EMPLOYER',
      district: 'Sangli',
      taluka: 'Tasgaon',
      village: 'Savalaj',
      ratingAvg: 4.2,
      ratingCount: 6,
    ),
    11: User(
      id: 11,
      name: 'Sunita Jadhav',
      role: 'EMPLOYER',
      district: 'Sangli',
      taluka: 'Miraj',
      village: 'Bedag',
      ratingAvg: 4.6,
      ratingCount: 8,
    ),
    12: User(
      id: 12,
      name: 'Anil Shinde',
      role: 'EMPLOYER',
      district: 'Satara',
      taluka: 'Karad',
      village: 'Malkapur',
      ratingAvg: 3.8,
      ratingCount: 3,
    ),
  };

  @override
  Future<User> getUser(int id) async {
    await Future.delayed(const Duration(milliseconds: 500));
    final u = _users[id];
    if (u == null) throw const ApiError('NOT_FOUND', 'User not found', 404);
    return u;
  }

  @override
  Future<List<Review>> getReviews(int userId) async {
    await Future.delayed(const Duration(milliseconds: 500));
    return [
      Review(
        id: 1,
        jobId: 1,
        reviewerId: 12,
        reviewedUserId: userId,
        rating: 5,
        reviewerName: 'Anil Shinde',
        comment: 'Punctual and hardworking',
        createdAt: DateTime(2026, 12, 2),
      ),
      Review(
        id: 2,
        jobId: 2,
        reviewerId: 11,
        reviewedUserId: userId,
        rating: 4,
        reviewerName: 'Sunita Jadhav',
        comment: 'Good work, finished on time',
        createdAt: DateTime(2026, 11, 20),
      ),
      Review(
        id: 3,
        jobId: 3,
        reviewerId: 10,
        reviewedUserId: userId,
        rating: 4,
        reviewerName: 'Ramesh Patil',
        createdAt: DateTime(2026, 11, 5),
      ),
    ];
  }
}