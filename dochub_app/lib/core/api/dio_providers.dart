import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../features/auth/application/auth_controller.dart';
import '../config/app_config.dart';

BaseOptions _baseOptions() => BaseOptions(
  baseUrl: AppConfig.apiBaseUrl,
  headers: {...AppConfig.nativeHeaders},
  connectTimeout: const Duration(seconds: 15),
  receiveTimeout: const Duration(seconds: 30),
  contentType: Headers.jsonContentType,
);

/// Dio without auth interceptor — used by AuthRepository and for retrying.
final rawDioProvider = Provider<Dio>((ref) => Dio(_baseOptions()));

/// Authenticated Dio: attaches the access token and refreshes once on 401.
final dioProvider = Provider<Dio>((ref) {
  final dio = Dio(_baseOptions());
  dio.interceptors.add(
    InterceptorsWrapper(
      onRequest: (options, handler) {
        final token = ref.read(authControllerProvider.notifier).accessToken;
        if (token != null) options.headers['Authorization'] = 'Bearer $token';
        handler.next(options);
      },
      onError: (error, handler) async {
        final req = error.requestOptions;
        final isAuthCall = req.path.contains('/api/auth/');
        final alreadyRetried = req.extra['retried'] == true;
        if (error.response?.statusCode == 401 &&
            !isAuthCall &&
            !alreadyRetried) {
          final refreshed = await ref
              .read(authControllerProvider.notifier)
              .refreshSilently();
          if (refreshed) {
            final token = ref.read(authControllerProvider.notifier).accessToken;
            req.extra['retried'] = true;
            req.headers['Authorization'] = 'Bearer $token';
            try {
              final response = await ref
                  .read(rawDioProvider)
                  .fetch<dynamic>(req);
              return handler.resolve(response);
            } on DioException catch (e) {
              return handler.reject(e);
            }
          }
        }
        handler.next(error);
      },
    ),
  );
  return dio;
});
