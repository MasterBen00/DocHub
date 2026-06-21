import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/dio_providers.dart';
import '../domain/workspace.dart';

class WorkspaceRepository {
  WorkspaceRepository(this._dio);
  final Dio _dio;

  Future<List<Workspace>> list() async {
    final res = await _dio.get<Map<String, dynamic>>('/api/workspaces');
    final items = (res.data?['workspaces'] as List<dynamic>? ?? []);
    return items
        .map((e) => Workspace.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<Workspace> create(String name) async {
    final res = await _dio.post<Map<String, dynamic>>(
      '/api/workspaces',
      data: {'name': name},
    );
    return Workspace.fromJson(res.data!);
  }
}

final workspaceRepositoryProvider = Provider<WorkspaceRepository>(
  (ref) => WorkspaceRepository(ref.watch(dioProvider)),
);
