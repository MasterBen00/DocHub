import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../data/notification_repository.dart';
import '../domain/app_notification.dart';

final notificationsControllerProvider =
    AsyncNotifierProvider<NotificationsController, List<AppNotification>>(
      NotificationsController.new,
    );

/// Unread badge count derived from the loaded notifications.
final unreadCountProvider = Provider<int>((ref) {
  final items = ref.watch(notificationsControllerProvider).value ?? const [];
  return items.where((n) => !n.read).length;
});

class NotificationsController extends AsyncNotifier<List<AppNotification>> {
  @override
  Future<List<AppNotification>> build() =>
      ref.read(notificationRepositoryProvider).list();

  Future<void> refresh() async {
    state = const AsyncLoading();
    state = await AsyncValue.guard(
      () => ref.read(notificationRepositoryProvider).list(),
    );
  }

  Future<void> markRead(AppNotification n) async {
    if (n.read) return;
    await ref.read(notificationRepositoryProvider).markRead(n.id);
    state = AsyncData([
      for (final item in state.value ?? <AppNotification>[])
        item.id == n.id
            ? AppNotification(
                id: item.id,
                type: item.type,
                payload: item.payload,
                read: true,
                createdAt: item.createdAt,
              )
            : item,
    ]);
  }

  Future<void> markAllRead() async {
    final items = state.value ?? <AppNotification>[];
    await Future.wait(
      items
          .where((n) => !n.read)
          .map((n) => ref.read(notificationRepositoryProvider).markRead(n.id)),
    );
    state = AsyncData([
      for (final item in items)
        AppNotification(
          id: item.id,
          type: item.type,
          payload: item.payload,
          read: true,
          createdAt: item.createdAt,
        ),
    ]);
  }
}
