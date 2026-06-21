class AppNotification {
  const AppNotification({
    required this.id,
    required this.type,
    required this.read,
    required this.createdAt,
    this.payload,
  });

  final String id;
  final String type;
  final String? payload;
  final bool read;
  final DateTime createdAt;

  String get title => switch (type) {
    'COMMENT_ADDED' => 'New comment on a document you collaborate on',
    'DOCUMENT_UPDATED' => 'A document was updated',
    'DOCUMENT_CREATED' => 'A new document was created',
    _ => type.replaceAll('_', ' ').toLowerCase(),
  };

  factory AppNotification.fromJson(Map<String, dynamic> json) =>
      AppNotification(
        id: json['id'] as String,
        type: (json['type'] as String?) ?? 'ACTIVITY',
        payload: json['payload'] as String?,
        read: (json['read'] as bool?) ?? false,
        createdAt:
            DateTime.tryParse(json['createdAt'] as String? ?? '') ??
            DateTime.now(),
      );
}
