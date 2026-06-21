import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/dio_providers.dart';
import '../domain/document.dart';

class DocumentRepository {
  DocumentRepository(this._dio);
  final Dio _dio;

  Future<List<Document>> list(String workspaceId) async {
    final res = await _dio.get<Map<String, dynamic>>(
      '/api/workspaces/$workspaceId/documents',
    );
    return _parseList(res.data);
  }

  Future<List<Document>> search(String workspaceId, String query) async {
    final res = await _dio.get<Map<String, dynamic>>(
      '/api/workspaces/$workspaceId/search',
      queryParameters: {'q': query},
    );
    return _parseList(res.data);
  }

  Future<Document> get(String id) async {
    final res = await _dio.get<Map<String, dynamic>>('/api/documents/$id');
    return Document.fromJson(res.data!);
  }

  Future<Document> create(String workspaceId, String title) async {
    final res = await _dio.post<Map<String, dynamic>>(
      '/api/workspaces/$workspaceId/documents',
      data: {'title': title, 'content': ''},
    );
    return Document.fromJson(res.data!);
  }

  Future<Document> updateTitle(String id, String title) async {
    final res = await _dio.put<Map<String, dynamic>>(
      '/api/documents/$id',
      data: {'title': title},
    );
    return Document.fromJson(res.data!);
  }

  Future<Document> archive(String id) => _action(id, 'archive');
  Future<Document> restore(String id) => _action(id, 'restore');
  Future<Document> duplicate(String id) => _action(id, 'duplicate');

  Future<bool> toggleFavorite(String id) async {
    final res = await _dio.post<Map<String, dynamic>>(
      '/api/documents/$id/favorite',
    );
    return (res.data?['favorite'] as bool?) ?? false;
  }

  Future<Document> _action(String id, String action) async {
    final res = await _dio.post<Map<String, dynamic>>(
      '/api/documents/$id/$action',
    );
    return Document.fromJson(res.data!);
  }

  List<Document> _parseList(Map<String, dynamic>? data) {
    final items = (data?['documents'] as List<dynamic>? ?? []);
    return items
        .map((e) => Document.fromJson(e as Map<String, dynamic>))
        .toList();
  }
}

final documentRepositoryProvider = Provider<DocumentRepository>(
  (ref) => DocumentRepository(ref.watch(dioProvider)),
);

final documentProvider = FutureProvider.family<Document, String>(
  (ref, id) => ref.watch(documentRepositoryProvider).get(id),
);
