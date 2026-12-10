import 'api_client.dart';
import 'token_storage.dart';
import 'fake/fake_auth_repository.dart';
import 'fake/fake_job_repository.dart';
import 'fake/fake_application_repository.dart';
import 'repositories/auth_repository.dart';
import 'repositories/job_repository.dart';
import 'repositories/application_repository.dart';

class Deps {
  final TokenStorage tokens = TokenStorage();
  late final ApiClient api = ApiClient(tokens);
  late final AuthRepository auth = FakeAuthRepository();
  late final JobRepository jobs = FakeJobRepository();
  late final ApplicationRepository applications = FakeApplicationRepository();
}