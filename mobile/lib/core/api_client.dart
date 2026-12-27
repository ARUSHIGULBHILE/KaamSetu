import 'package:dio/dio.dart';
import 'config.dart';
import 'api_error.dart';
import 'token_storage.dart';

class ApiClient {
  final TokenStorage tokens;
  void Function()? onUnauthorized;
  late final Dio _dio;

  ApiClient(this.tokens) {
    _dio = Dio(BaseOptions(
      baseUrl: Config.apiBaseUrl,
      connectTimeout: const Duration(seconds: 30),
      receiveTimeout: const Duration(seconds: 30),
      headers: {'Content-Type': 'application/json'},
    ));
    _dio.interceptors.add(InterceptorsWrapper(
      onRequest: (options, handler) async {
        final token = await tokens.read();
        if (token != null) options.headers['Authorization'] = 'Bearer $token';
        handler.next(options);
      },
    ));
  }

  Future<dynamic> get(String path, {Map<String, dynamic>? query}) =>
      _send(path, () => _dio.get(path, queryParameters: query));
  Future<dynamic> post(String path, [Object? body]) =>
      _send(path, () => _dio.post(path, data: body));
  Future<dynamic> put(String path, [Object? body]) =>
      _send(path, () => _dio.put(path, data: body));
  Future<dynamic> delete(String path) => _send(path, () => _dio.delete(path));

  Future<dynamic> _send(
      String path, Future<Response> Function() call) async {
    try {
      return (await call()).data;
    } on DioException catch (e) {
      final err = ApiError.fromDio(e);
      final isAuthCall = path.startsWith('/api/auth/');
      if ((err.status == 401 && !isAuthCall) || err.code == 'USER_BLOCKED') {
        onUnauthorized?.call();
      }
      throw err;
    }
  }
}