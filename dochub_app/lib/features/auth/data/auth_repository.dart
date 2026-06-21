import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/dio_providers.dart';
import '../domain/app_user.dart';

/// Result of a magic-link request. In dev (no email configured) the backend
/// returns the link so the app can verify in-process.
class MagicLinkRequestResult {
  const MagicLinkRequestResult({required this.message, this.devToken});
  final String message;
  final String? devToken;
}

/// Tokens + user returned by verify/refresh.
class AuthTokens {
  const AuthTokens({
    required this.accessToken,
    required this.refreshToken,
    required this.user,
  });
  final String accessToken;
  final String refreshToken;
  final AppUser user;
}

/// Talks to /api/auth using a raw Dio (no auth interceptor) in native mode.
class AuthRepository {
  AuthRepository(this._dio);
  final Dio _dio;

  Future<MagicLinkRequestResult> requestMagicLink(String email) async {
    final res = await _dio.post<Map<String, dynamic>>(
      '/api/auth/magic-link/request',
      data: {'email': email},
    );
    final body = res.data ?? const {};
    String? token;
    final devLink = body['devMagicLink'] as String?;
    if (devLink != null) {
      token = Uri.tryParse(devLink)?.queryParameters['token'];
    }
    return MagicLinkRequestResult(
      message:
          (body['message'] as String?) ?? 'Check your email for a login link.',
      devToken: token,
    );
  }

  Future<AuthTokens> verify(String token) async {
    final res = await _dio.post<Map<String, dynamic>>(
      '/api/auth/magic-link/verify',
      data: {'token': token},
    );
    return _tokensFrom(res.data!);
  }

  Future<AuthTokens> refresh(String refreshToken) async {
    final res = await _dio.post<Map<String, dynamic>>(
      '/api/auth/refresh',
      data: {'refreshToken': refreshToken},
    );
    return _tokensFrom(res.data!);
  }

  Future<void> logout(String refreshToken) async {
    await _dio.post<void>(
      '/api/auth/logout',
      data: {'refreshToken': refreshToken},
    );
  }

  AuthTokens _tokensFrom(Map<String, dynamic> body) => AuthTokens(
    accessToken: body['accessToken'] as String,
    refreshToken: body['refreshToken'] as String,
    user: AppUser.fromJson(body['user'] as Map<String, dynamic>),
  );
}

final authRepositoryProvider = Provider<AuthRepository>(
  (ref) => AuthRepository(ref.watch(rawDioProvider)),
);
