import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../workspaces/data/workspace_repository.dart';
import '../../workspaces/domain/workspace.dart';
import '../data/document_repository.dart';
import '../domain/document.dart';

class HomeData {
  const HomeData({
    required this.workspaces,
    required this.activeWorkspaceId,
    required this.documents,
  });

  final List<Workspace> workspaces;
  final String? activeWorkspaceId;
  final List<Document> documents;

  Workspace? get activeWorkspace {
    for (final w in workspaces) {
      if (w.id == activeWorkspaceId) return w;
    }
    return workspaces.isNotEmpty ? workspaces.first : null;
  }

  List<Document> get activeDocuments =>
      documents.where((d) => d.status == 'ACTIVE').toList();

  List<Document> get favorites =>
      activeDocuments.where((d) => d.favorite).toList();

  HomeData copyWith({String? activeWorkspaceId, List<Document>? documents}) =>
      HomeData(
        workspaces: workspaces,
        activeWorkspaceId: activeWorkspaceId ?? this.activeWorkspaceId,
        documents: documents ?? this.documents,
      );
}

final homeControllerProvider = AsyncNotifierProvider<HomeController, HomeData>(
  HomeController.new,
);

class HomeController extends AsyncNotifier<HomeData> {
  WorkspaceRepository get _workspaces => ref.read(workspaceRepositoryProvider);
  DocumentRepository get _documents => ref.read(documentRepositoryProvider);

  @override
  Future<HomeData> build() async {
    final workspaces = await _workspaces.list();
    final activeId = workspaces.isNotEmpty ? workspaces.first.id : null;
    final docs = activeId == null
        ? <Document>[]
        : await _documents.list(activeId);
    return HomeData(
      workspaces: workspaces,
      activeWorkspaceId: activeId,
      documents: docs,
    );
  }

  Future<void> selectWorkspace(String id) async {
    final current = state.value;
    if (current == null || current.activeWorkspaceId == id) return;
    state = AsyncData(
      current.copyWith(activeWorkspaceId: id, documents: const []),
    );
    final docs = await _documents.list(id);
    final latest = state.value ?? current;
    state = AsyncData(latest.copyWith(activeWorkspaceId: id, documents: docs));
  }

  Future<void> refresh() async {
    final current = state.value;
    final id = current?.activeWorkspaceId;
    if (id == null) {
      ref.invalidateSelf();
      return;
    }
    final docs = await _documents.list(id);
    state = AsyncData((state.value ?? current!).copyWith(documents: docs));
  }

  Future<Document> createDocument(String title) async {
    final id = state.value?.activeWorkspaceId;
    if (id == null) throw StateError('No active workspace');
    final doc = await _documents.create(id, title);
    final current = state.value!;
    state = AsyncData(current.copyWith(documents: [doc, ...current.documents]));
    return doc;
  }

  Future<void> toggleFavorite(Document doc) async {
    _patch(doc.id, (d) => d.copyWith(favorite: !d.favorite));
    try {
      final favorite = await _documents.toggleFavorite(doc.id);
      _patch(doc.id, (d) => d.copyWith(favorite: favorite));
    } catch (_) {
      _patch(doc.id, (d) => d.copyWith(favorite: doc.favorite));
      rethrow;
    }
  }

  Future<void> archive(Document doc) async {
    final updated = await _documents.archive(doc.id);
    _patch(doc.id, (_) => updated);
  }

  Future<void> restore(Document doc) async {
    final updated = await _documents.restore(doc.id);
    _patch(doc.id, (_) => updated);
  }

  Future<void> duplicate(Document doc) async {
    await _documents.duplicate(doc.id);
    await refresh();
  }

  void _patch(String id, Document Function(Document) update) {
    final current = state.value;
    if (current == null) return;
    final docs = current.documents
        .map((d) => d.id == id ? update(d) : d)
        .toList();
    state = AsyncData(current.copyWith(documents: docs));
  }
}
