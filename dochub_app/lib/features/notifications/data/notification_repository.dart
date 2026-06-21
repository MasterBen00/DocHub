import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/dio_providers.dart';
import '../domain/app_notification.dart';

class NotificationRepository {
  NotificationRepository(this._dio);
  final Dio _dio;

  Future<List<AppNotification>> list() async {
    final res = await _dio.get<Map<String, dynamic>>('/api/notifications');
    final items = (res.data?['notifications'] as List<dynamic>? ?? []);
    return items
        .map((e) => AppNotification.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<void> markRead(String id) =>
      _dio.post<void>('/api/notifications/$id/read');

  /// Registers a native push (FCM) device token. Safe to call repeatedly.
  Future<void> registerDevice(String token, String platform) => _dio.post<void>(
    '/api/notifications/devices',
    data: {'token': token, 'platform': platform},
  );
}

final notificationRepositoryProvider = Provider<NotificationRepository>(
  (ref) => NotificationRepository(ref.watch(dioProvider)),
);
