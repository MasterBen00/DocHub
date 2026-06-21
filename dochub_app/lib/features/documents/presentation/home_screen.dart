import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../core/utils/formatting.dart';
import '../../../shared/widgets/async_value_view.dart';
import '../application/home_controller.dart';
import '../domain/document.dart';

class HomeScreen extends ConsumerStatefulWidget {
  const HomeScreen({super.key});

  @override
  ConsumerState<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends ConsumerState<HomeScreen> {
  String _query = '';

  Future<void> _createDocument() async {
    final title = await _promptTitle();
    if (title == null || title.trim().isEmpty) return;
    try {
      final doc = await ref
          .read(homeControllerProvider.notifier)
          .createDocument(title.trim());
      if (mounted) context.push('/documents/${doc.id}');
    } catch (e) {
      _toast('Could not create document');
    }
  }

  Future<String?> _promptTitle() {
    final controller = TextEditingController(text: 'Untitled document');
    return showDialog<String>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('New document'),
        content: TextField(
          controller: controller,
          autofocus: true,
          decoration: const InputDecoration(hintText: 'Document title'),
          onSubmitted: (v) => Navigator.pop(ctx, v),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('Cancel'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(ctx, controller.text),
            child: const Text('Create'),
          ),
        ],
      ),
    );
  }

  void _toast(String message) {
    if (!mounted) return;
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(SnackBar(content: Text(message)));
  }

  @override
  Widget build(BuildContext context) {
    final home = ref.watch(homeControllerProvider);
    return Scaffold(
      appBar: AppBar(
        title: home.maybeWhen(
          data: (data) => _WorkspaceSwitcher(
            name: data.activeWorkspace?.name ?? 'DocHub',
            workspaces: data.workspaces.map((w) => (w.id, w.name)).toList(),
            activeId: data.activeWorkspaceId,
            onSelect: (id) =>
                ref.read(homeControllerProvider.notifier).selectWorkspace(id),
          ),
          orElse: () => const Text('DocHub'),
        ),
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: _createDocument,
        icon: const Icon(Icons.add),
        label: const Text('New'),
      ),
      body: AsyncValueView(
        value: home,
        onRetry: () => ref.invalidate(homeControllerProvider),
        data: (data) {
          final q = _query.toLowerCase();
          final docs = data.activeDocuments
              .where(
                (d) =>
                    q.isEmpty ||
                    d.title.toLowerCase().contains(q) ||
                    (d.content ?? '').toLowerCase().contains(q),
              )
              .toList();
          return RefreshIndicator(
            onRefresh: () =>
                ref.read(homeControllerProvider.notifier).refresh(),
            child: ListView(
              padding: const EdgeInsets.fromLTRB(16, 8, 16, 96),
              children: [
                TextField(
                  decoration: const InputDecoration(
                    hintText: 'Filter documents…',
                    prefixIcon: Icon(Icons.search),
                  ),
                  onChanged: (v) => setState(() => _query = v),
                ),
                const SizedBox(height: 16),
                if (docs.isEmpty)
                  _EmptyState(onCreate: _createDocument)
                else
                  ...docs.map(
                    (d) => _DocumentTile(
                      doc: d,
                      onOpen: () => context.push('/documents/${d.id}'),
                      onFavorite: () => ref
                          .read(homeControllerProvider.notifier)
                          .toggleFavorite(d),
                      onArchive: () =>
                          ref.read(homeControllerProvider.notifier).archive(d),
                      onRestore: () =>
                          ref.read(homeControllerProvider.notifier).restore(d),
                      onDuplicate: () => ref
                          .read(homeControllerProvider.notifier)
                          .duplicate(d),
                    ),
                  ),
              ],
            ),
          );
        },
      ),
    );
  }
}

class _WorkspaceSwitcher extends StatelessWidget {
  const _WorkspaceSwitcher({
    required this.name,
    required this.workspaces,
    required this.activeId,
    required this.onSelect,
  });

  final String name;
  final List<(String, String)> workspaces;
  final String? activeId;
  final ValueChanged<String> onSelect;

  @override
  Widget build(BuildContext context) {
    return PopupMenuButton<String>(
      onSelected: onSelect,
      itemBuilder: (ctx) => [
        for (final (id, wsName) in workspaces)
          PopupMenuItem(
            value: id,
            child: Row(
              children: [
                Expanded(child: Text(wsName)),
                if (id == activeId) const Icon(Icons.check, size: 18),
              ],
            ),
          ),
      ],
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Flexible(child: Text(name, overflow: TextOverflow.ellipsis)),
          const Icon(Icons.expand_more),
        ],
      ),
    );
  }
}

class _DocumentTile extends StatelessWidget {
  const _DocumentTile({
    required this.doc,
    required this.onOpen,
    required this.onFavorite,
    required this.onArchive,
    required this.onRestore,
    required this.onDuplicate,
  });

  final Document doc;
  final VoidCallback onOpen;
  final VoidCallback onFavorite;
  final VoidCallback onArchive;
  final VoidCallback onRestore;
  final VoidCallback onDuplicate;

  @override
  Widget build(BuildContext context) {
    return Card(
      margin: const EdgeInsets.only(bottom: 10),
      child: ListTile(
        onTap: onOpen,
        leading: const CircleAvatar(
          child: Icon(Icons.description_outlined, size: 20),
        ),
        title: Text(doc.title, maxLines: 1, overflow: TextOverflow.ellipsis),
        subtitle: Text('Edited ${relativeTime(doc.updatedAt)}'),
        trailing: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            IconButton(
              icon: Icon(
                doc.favorite ? Icons.star : Icons.star_border,
                color: doc.favorite ? Colors.amber : null,
              ),
              onPressed: onFavorite,
              tooltip: doc.favorite ? 'Unfavorite' : 'Favorite',
            ),
            PopupMenuButton<String>(
              onSelected: (v) {
                switch (v) {
                  case 'duplicate':
                    onDuplicate();
                  case 'archive':
                    onArchive();
                  case 'restore':
                    onRestore();
                }
              },
              itemBuilder: (ctx) => [
                const PopupMenuItem(
                  value: 'duplicate',
                  child: Text('Duplicate'),
                ),
                if (doc.isArchived)
                  const PopupMenuItem(value: 'restore', child: Text('Restore'))
                else
                  const PopupMenuItem(value: 'archive', child: Text('Archive')),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

class _EmptyState extends StatelessWidget {
  const _EmptyState({required this.onCreate});
  final VoidCallback onCreate;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 64),
      child: Column(
        children: [
          const Icon(Icons.description_outlined, size: 44),
          const SizedBox(height: 12),
          const Text('No documents yet'),
          const SizedBox(height: 4),
          Text(
            'Create your first document to get started.',
            style: TextStyle(
              color: Theme.of(
                context,
              ).colorScheme.onSurface.withValues(alpha: 0.6),
            ),
          ),
          const SizedBox(height: 16),
          FilledButton(
            onPressed: onCreate,
            child: const Text('Create document'),
          ),
        ],
      ),
    );
  }
}
