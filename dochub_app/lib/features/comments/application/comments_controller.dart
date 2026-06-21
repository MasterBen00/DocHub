import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../data/comment_repository.dart';
import '../domain/comment.dart';

/// Loads the comment thread for a document. Mutations call the repository and
/// then invalidate this provider to refetch (see [CommentsActions]).
final commentsProvider = FutureProvider.family<List<Comment>, String>(
  (ref, documentId) => ref.watch(commentRepositoryProvider).list(documentId),
);

/// Thin action helper so screens don't touch the repository directly.
class CommentsActions {
  const CommentsActions(this.ref, this.documentId);
  final Ref ref;
  final String documentId;

  Future<void> add(String body, {String? parentCommentId}) async {
    await ref
        .read(commentRepositoryProvider)
        .add(documentId, body, parentCommentId: parentCommentId);
    ref.invalidate(commentsProvider(documentId));
  }

  Future<void> resolve(Comment comment) async {
    await ref.read(commentRepositoryProvider).resolve(documentId, comment.id);
    ref.invalidate(commentsProvider(documentId));
  }
}

final commentsActionsProvider = Provider.family<CommentsActions, String>(
  (ref, documentId) => CommentsActions(ref, documentId),
);
