class Document {
  const Document({
    required this.id,
    required this.workspaceId,
    required this.title,
    required this.status,
    required this.favorite,
    required this.updatedAt,
    this.folderId,
    this.content,
  });

  final String id;
  final String workspaceId;
  final String? folderId;
  final String title;
  final String status; // ACTIVE | ARCHIVED | DELETED
  final String? content;
  final bool favorite;
  final DateTime updatedAt;

  bool get isArchived => status == 'ARCHIVED';

  Document copyWith({
    String? title,
    String? status,
    bool? favorite,
    String? content,
  }) => Document(
    id: id,
    workspaceId: workspaceId,
    folderId: folderId,
    title: title ?? this.title,
    status: status ?? this.status,
    content: content ?? this.content,
    favorite: favorite ?? this.favorite,
    updatedAt: updatedAt,
  );

  factory Document.fromJson(Map<String, dynamic> json) => Document(
    id: json['id'] as String,
    workspaceId: json['workspaceId'] as String,
    folderId: json['folderId'] as String?,
    title: (json['title'] as String?) ?? 'Untitled',
    status: (json['status'] as String?) ?? 'ACTIVE',
    content: json['content'] as String?,
    favorite: (json['favorite'] as bool?) ?? false,
    updatedAt:
        DateTime.tryParse(json['updatedAt'] as String? ?? '') ?? DateTime.now(),
  );
}
