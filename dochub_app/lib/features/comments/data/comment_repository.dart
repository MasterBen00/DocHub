import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/dio_providers.dart';
import '../domain/comment.dart';

class CommentRepository {
  CommentRepository(this._dio);
  final Dio _dio;

  Future<List<Comment>> list(String documentId) async {
    final res = await _dio.get<Map<String, dynamic>>(
      '/api/documents/$documentId/comments',
    );
    final items = (res.data?['comments'] as List<dynamic>? ?? []);
    return items
        .map((e) => Comment.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<Comment> add(
    String documentId,
    String body, {
    String? parentCommentId,
  }) async {
    final res = await _dio.post<Map<String, dynamic>>(
      '/api/documents/$documentId/comments',
      data: {'body': body, 'parentCommentId': parentCommentId},
    );
    return Comment.fromJson(res.data!);
  }

  Future<Comment> resolve(String documentId, String commentId) async {
    final res = await _dio.post<Map<String, dynamic>>(
      '/api/documents/$documentId/comments/$commentId/resolve',
    );
    return Comment.fromJson(res.data!);
  }
}

final commentRepositoryProvider = Provider<CommentRepository>(
  (ref) => CommentRepository(ref.watch(dioProvider)),
);
