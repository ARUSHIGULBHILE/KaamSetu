import 'package:dio/dio.dart';

class ApiError implements Exception {
  final String code;
  final String message;
  final int? status;
  const ApiError(this.code, this.message, [this.status]);

  factory ApiError.fromDio(DioException e) {
    final data = e.response?.data;
    if (data is Map && data['error'] is Map) {
      final err = data['error'] as Map;
      return ApiError('${err['code']}', '${err['message']}', e.response?.statusCode);
    }
    switch (e.type) {
      case DioExceptionType.connectionTimeout:
      case DioExceptionType.receiveTimeout:
      case DioExceptionType.sendTimeout:
        return const ApiError('TIMEOUT', 'Server is slow or waking up');
      case DioExceptionType.connectionError:
        return const ApiError('NETWORK', 'No connection');
      default:
        return ApiError('UNKNOWN', 'Something went wrong', e.response?.statusCode);
    }
  }
}