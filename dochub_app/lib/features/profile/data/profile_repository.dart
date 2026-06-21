import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/dio_providers.dart';
import '../../auth/domain/app_user.dart';

class ProfileRepository {
  ProfileRepository(this._dio);
  final Dio _dio;

  Future<AppUser> me() async {
    final res = await _dio.get<Map<String, dynamic>>('/api/users/me');
    return AppUser.fromJson(res.data!);
  }

  Future<AppUser> updateDisplayName(String displayName) async {
    final res = await _dio.put<Map<String, dynamic>>(
      '/api/users/me',
      data: {'displayName': displayName},
    );
    return AppUser.fromJson(res.data!);
  }

  Future<AppUser> uploadAvatar(String filePath) async {
    final form = FormData.fromMap({
      'file': await MultipartFile.fromFile(filePath),
    });
    final res = await _dio.post<Map<String, dynamic>>(
      '/api/users/me/avatar',
      data: form,
    );
    return AppUser.fromJson(res.data!);
  }
}

final profileRepositoryProvider = Provider<ProfileRepository>(
  (ref) => ProfileRepository(ref.watch(dioProvider)),
);
