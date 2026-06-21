import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/utils/formatting.dart';
import '../../../shared/widgets/async_value_view.dart';
import '../application/notifications_controller.dart';

class NotificationsScreen extends ConsumerWidget {
  const NotificationsScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final async = ref.watch(notificationsControllerProvider);
    final unread = ref.watch(unreadCountProvider);
    return Scaffold(
      appBar: AppBar(
        title: const Text('Notifications'),
        actions: [
          if (unread > 0)
            TextButton(
              onPressed: () => ref
                  .read(notificationsControllerProvider.notifier)
                  .markAllRead(),
              child: const Text('Mark all read'),
            ),
        ],
      ),
      body: AsyncValueView(
        value: async,
        onRetry: () =>
            ref.read(notificationsControllerProvider.notifier).refresh(),
        data: (items) {
          if (items.isEmpty) {
            return const Center(child: Text('No notifications'));
          }
          return RefreshIndicator(
            onRefresh: () =>
                ref.read(notificationsControllerProvider.notifier).refresh(),
            child: ListView.separated(
              padding: const EdgeInsets.all(12),
              itemCount: items.length,
              separatorBuilder: (_, _) => const SizedBox(height: 8),
              itemBuilder: (context, i) {
                final n = items[i];
                return Card(
                  child: ListTile(
                    leading: CircleAvatar(
                      backgroundColor: n.read
                          ? Theme.of(
                              context,
                            ).colorScheme.surfaceContainerHighest
                          : Theme.of(
                              context,
                            ).colorScheme.primary.withValues(alpha: 0.2),
                      child: Icon(
                        n.type == 'COMMENT_ADDED'
                            ? Icons.mode_comment_outlined
                            : Icons.description_outlined,
                        size: 20,
                      ),
                    ),
                    title: Text(n.title),
                    subtitle: Text(relativeTime(n.createdAt)),
                    trailing: n.read
                        ? null
                        : TextButton(
                            onPressed: () => ref
                                .read(notificationsControllerProvider.notifier)
                                .markRead(n),
                            child: const Text('Read'),
                          ),
                  ),
                );
              },
            ),
          );
        },
      ),
    );
  }
}
