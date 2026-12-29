import 'api_client.dart';
import 'config.dart';
import 'token_storage.dart';
import 'fake/fake_auth_repository.dart';
import 'fake/fake_job_repository.dart';
import 'fake/fake_application_repository.dart';
import 'fake/fake_feedback_repository.dart';
import 'fake/fake_user_repository.dart';
import 'http/http_auth_repository.dart';
import 'http/http_job_repository.dart';
import 'http/http_application_repository.dart';
import 'http/http_feedback_repository.dart';
import 'http/http_user_repository.dart';
import 'repositories/auth_repository.dart';
import 'repositories/job_repository.dart';
import 'repositories/application_repository.dart';
import 'repositories/feedback_repository.dart';
import 'repositories/user_repository.dart';

class Deps {
  final TokenStorage tokens = TokenStorage();
  late final ApiClient api = ApiClient(tokens);

  late final AuthRepository auth =
      Config.useFake ? FakeAuthRepository() : HttpAuthRepository(api);
  late final JobRepository jobs =
      Config.useFake ? FakeJobRepository() : HttpJobRepository(api);
  late final ApplicationRepository applications = Config.useFake
      ? FakeApplicationRepository()
      : HttpApplicationRepository(api);
  late final ReviewRepository reviews =
      Config.useFake ? FakeReviewRepository() : HttpReviewRepository(api);
  late final ReportRepository reports =
      Config.useFake ? FakeReportRepository() : HttpReportRepository(api);
  late final UserRepository users =
      Config.useFake ? FakeUserRepository() : HttpUserRepository(api);
}