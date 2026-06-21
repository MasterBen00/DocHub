import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../core/utils/formatting.dart';
import '../../../shared/widgets/async_value_view.dart';
import '../../../shared/widgets/user_avatar.dart';
import '../../comments/application/comments_controller.dart';
import '../../comments/domain/comment.dart';
import '../data/document_repository.dart';

class DocumentScreen extends ConsumerStatefulWidget {
  const DocumentScreen({super.key, required this.documentId});
  final String documentId;

  @override
  ConsumerState<DocumentScreen> createState() => _DocumentScreenState();
}

class _DocumentScreenState extends ConsumerState<DocumentScreen> {
  final _comment = TextEditingController();
  bool _posting = false;

  @override
  void dispose() {
    _comment.dispose();
    super.dispose();
  }

  Future<void> _editTitle(String current) async {
    final controller = TextEditingController(text: current);
    final title = await showDialog<String>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Rename document'),
        content: TextField(controller: controller, autofocus: true),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('Cancel'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(ctx, controller.text),
            child: const Text('Save'),
          ),
        ],
      ),
    );
    if (title == null || title.trim().isEmpty) return;
    await ref
        .read(documentRepositoryProvider)
        .updateTitle(widget.documentId, title.trim());
    ref.invalidate(documentProvider(widget.documentId));
  }

  Future<void> _post() async {
    final body = _comment.text.trim();
    if (body.isEmpty) return;
    setState(() => _posting = true);
    try {
      await ref.read(commentsActionsProvider(widget.documentId)).add(body);
      _comment.clear();
    } catch (_) {
      if (mounted) {
        ScaffoldMessenger.of(
          context,
        ).showSnackBar(const SnackBar(content: Text('Could not post comment')));
      }
    } finally {
      if (mounted) setState(() => _posting = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final docAsync = ref.watch(documentProvider(widget.documentId));
    final commentsAsync = ref.watch(commentsProvider(widget.documentId));

    return Scaffold(
      appBar: AppBar(
        title: docAsync.maybeWhen(
          data: (d) => Text(d.title, overflow: TextOverflow.ellipsis),
          orElse: () => const Text('Document'),
        ),
        actions: [
          docAsync.maybeWhen(
            data: (d) => IconButton(
              icon: const Icon(Icons.edit_outlined),
              tooltip: 'Rename',
              onPressed: () => _editTitle(d.title),
            ),
            orElse: () => const SizedBox.shrink(),
          ),
          IconButton(
            icon: const Icon(Icons.open_in_full),
            tooltip: 'Open editor',
            onPressed: () => context.push('/editor/${widget.documentId}'),
          ),
        ],
      ),
      body: AsyncValueView(
        value: docAsync,
        onRetry: () => ref.invalidate(documentProvider(widget.documentId)),
        data: (doc) => Column(
          children: [
            Expanded(
              child: ListView(
                padding: const EdgeInsets.all(16),
                children: [
                  Card(
                    child: Padding(
                      padding: const EdgeInsets.all(16),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            doc.title,
                            style: Theme.of(context).textTheme.titleLarge,
                          ),
                          const SizedBox(height: 8),
                          Text(
                            (doc.content == null || doc.content!.trim().isEmpty)
                                ? 'This document is empty. Open the editor for rich text and real-time collaboration.'
                                : doc.content!,
                            style: TextStyle(
                              height: 1.5,
                              color: Theme.of(
                                context,
                              ).colorScheme.onSurface.withValues(alpha: 0.85),
                            ),
                          ),
                          const SizedBox(height: 16),
                          OutlinedButton.icon(
                            onPressed: () =>
                                context.push('/editor/${widget.documentId}'),
                            icon: const Icon(Icons.edit_note),
                            label: const Text('Open collaborative editor'),
                          ),
                        ],
                      ),
                    ),
                  ),
                  const SizedBox(height: 20),
                  Row(
                    children: [
                      const Icon(Icons.mode_comment_outlined, size: 18),
                      const SizedBox(width: 8),
                      Text(
                        'Comments',
                        style: Theme.of(context).textTheme.titleMedium,
                      ),
                    ],
                  ),
                  const SizedBox(height: 8),
                  _CommentsList(
                    documentId: widget.documentId,
                    value: commentsAsync,
                    onResolve: (c) => ref
                        .read(commentsActionsProvider(widget.documentId))
                        .resolve(c),
                    onReply: (root, body) => ref
                        .read(commentsActionsProvider(widget.documentId))
                        .add(body, parentCommentId: root.id),
                  ),
                ],
              ),
            ),
            SafeArea(
              top: false,
              child: Padding(
                padding: const EdgeInsets.fromLTRB(12, 8, 12, 12),
                child: Row(
                  children: [
                    Expanded(
                      child: TextField(
                        controller: _comment,
                        minLines: 1,
                        maxLines: 4,
                        decoration: const InputDecoration(
                          hintText: 'Add a comment…',
                        ),
                      ),
                    ),
                    const SizedBox(width: 8),
                    IconButton.filled(
                      onPressed: _posting ? null : _post,
                      icon: _posting
                          ? const SizedBox(
                              width: 18,
                              height: 18,
                              child: CircularProgressIndicator(strokeWidth: 2),
                            )
                          : const Icon(Icons.send),
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _CommentsList extends StatelessWidget {
  const _CommentsList({
    required this.documentId,
    required this.value,
    required this.onResolve,
    required this.onReply,
  });
  final String documentId;
  final AsyncValue<List<Comment>> value;
  final ValueChanged<Comment> onResolve;
  final Future<void> Function(Comment root, String body) onReply;

  @override
  Widget build(BuildContext context) {
    return value.when(
      loading: () => const Padding(
        padding: EdgeInsets.all(24),
        child: Center(child: CircularProgressIndicator()),
      ),
      error: (e, _) => Text('Could not load comments: $e'),
      data: (comments) {
        final roots = comments.where((c) => c.parentCommentId == null).toList();
        if (roots.isEmpty) {
          return Padding(
            padding: const EdgeInsets.symmetric(vertical: 24),
            child: Center(
              child: Text(
                'No comments yet',
                style: TextStyle(
                  color: Theme.of(
                    context,
                  ).colorScheme.onSurface.withValues(alpha: 0.6),
                ),
              ),
            ),
          );
        }
        return Column(
          children: [
            for (final root in roots)
              _CommentCard(
                comment: root,
                replies: comments
                    .where((c) => c.parentCommentId == root.id)
                    .toList(),
                onResolve: () => onResolve(root),
                onReply: (body) => onReply(root, body),
              ),
          ],
        );
      },
    );
  }
}

class _CommentCard extends StatefulWidget {
  const _CommentCard({
    required this.comment,
    required this.replies,
    required this.onResolve,
    required this.onReply,
  });
  final Comment comment;
  final List<Comment> replies;
  final VoidCallback onResolve;
  final Future<void> Function(String body) onReply;

  @override
  State<_CommentCard> createState() => _CommentCardState();
}

class _CommentCardState extends State<_CommentCard> {
  final _reply = TextEditingController();
  bool _open = false;
  bool _sending = false;

  @override
  void dispose() {
    _reply.dispose();
    super.dispose();
  }

  Future<void> _send() async {
    final body = _reply.text.trim();
    if (body.isEmpty) return;
    setState(() => _sending = true);
    try {
      await widget.onReply(body);
      _reply.clear();
      if (mounted) setState(() => _open = false);
    } finally {
      if (mounted) setState(() => _sending = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final comment = widget.comment;
    final replies = widget.replies;
    return Card(
      margin: const EdgeInsets.only(bottom: 10),
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Opacity(
              opacity: comment.isResolved ? 0.6 : 1,
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  UserAvatar(
                    name: comment.authorName,
                    id: comment.authorId,
                    radius: 14,
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            Text(
                              comment.authorName,
                              style: const TextStyle(
                                fontWeight: FontWeight.w600,
                              ),
                            ),
                            const SizedBox(width: 8),
                            Text(
                              relativeTime(comment.createdAt),
                              style: TextStyle(
                                fontSize: 12,
                                color: Theme.of(
                                  context,
                                ).colorScheme.onSurface.withValues(alpha: 0.6),
                              ),
                            ),
                          ],
                        ),
                        const SizedBox(height: 2),
                        Text(comment.body),
                      ],
                    ),
                  ),
                  if (!comment.isResolved)
                    IconButton(
                      icon: const Icon(Icons.check, size: 18),
                      tooltip: 'Resolve',
                      onPressed: widget.onResolve,
                    ),
                ],
              ),
            ),
            for (final reply in replies)
              Padding(
                padding: const EdgeInsets.only(left: 38, top: 8),
                child: Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    UserAvatar(
                      name: reply.authorName,
                      id: reply.authorId,
                      radius: 11,
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            reply.authorName,
                            style: const TextStyle(
                              fontWeight: FontWeight.w600,
                              fontSize: 13,
                            ),
                          ),
                          Text(
                            reply.body,
                            style: const TextStyle(fontSize: 13),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            if (!comment.isResolved)
              Padding(
                padding: const EdgeInsets.only(left: 38, top: 4),
                child: _open
                    ? Row(
                        children: [
                          Expanded(
                            child: TextField(
                              controller: _reply,
                              autofocus: true,
                              decoration: const InputDecoration(
                                isDense: true,
                                hintText: 'Reply…',
                              ),
                              onSubmitted: (_) => _send(),
                            ),
                          ),
                          const SizedBox(width: 6),
                          IconButton(
                            icon: _sending
                                ? const SizedBox(
                                    width: 16,
                                    height: 16,
                                    child: CircularProgressIndicator(
                                      strokeWidth: 2,
                                    ),
                                  )
                                : const Icon(Icons.send, size: 18),
                            onPressed: _sending ? null : _send,
                          ),
                        ],
                      )
                    : Align(
                        alignment: Alignment.centerLeft,
                        child: TextButton.icon(
                          onPressed: () => setState(() => _open = true),
                          icon: const Icon(Icons.reply, size: 16),
                          label: const Text('Reply'),
                        ),
                      ),
              ),
          ],
        ),
      ),
    );
  }
}
