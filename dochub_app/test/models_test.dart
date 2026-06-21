import 'package:dochub_app/features/auth/domain/app_user.dart';
import 'package:dochub_app/features/comments/domain/comment.dart';
import 'package:dochub_app/features/documents/domain/document.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test('AppUser round-trips JSON', () {
    final user = AppUser.fromJson({
      'id': 'u1',
      'email': 'a@b.com',
      'displayName': 'Ada',
      'avatarUrl': null,
    });
    expect(user.id, 'u1');
    expect(user.displayName, 'Ada');
    expect(AppUser.decode(user.encode()).email, 'a@b.com');
  });

  test('Document parses status + favorite', () {
    final doc = Document.fromJson({
      'id': 'd1',
      'workspaceId': 'w1',
      'title': 'Spec',
      'status': 'ARCHIVED',
      'favorite': true,
      'updatedAt': '2026-06-21T10:00:00Z',
    });
    expect(doc.isArchived, isTrue);
    expect(doc.favorite, isTrue);
    expect(doc.copyWith(favorite: false).favorite, isFalse);
  });

  test('Comment parses thread fields', () {
    final c = Comment.fromJson({
      'id': 'c1',
      'parentCommentId': 'root',
      'authorId': 'u1',
      'authorName': 'Ada',
      'body': 'Hi',
      'status': 'RESOLVED',
      'createdAt': '2026-06-21T10:00:00Z',
    });
    expect(c.parentCommentId, 'root');
    expect(c.isResolved, isTrue);
  });
}
