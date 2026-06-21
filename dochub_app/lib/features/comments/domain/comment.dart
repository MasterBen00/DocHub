class Comment {
  const Comment({
    required this.id,
    required this.authorId,
    required this.authorName,
    required this.body,
    required this.status,
    required this.createdAt,
    this.parentCommentId,
    this.anchorJson,
  });

  final String id;
  final String? parentCommentId;
  final String authorId;
  final String authorName;
  final String body;
  final String status; // OPEN | RESOLVED
  final String? anchorJson;
  final DateTime createdAt;

  bool get isResolved => status == 'RESOLVED';

  factory Comment.fromJson(Map<String, dynamic> json) => Comment(
    id: json['id'] as String,
    parentCommentId: json['parentCommentId'] as String?,
    authorId: json['authorId'] as String,
    authorName: (json['authorName'] as String?) ?? 'Someone',
    body: (json['body'] as String?) ?? '',
    status: (json['status'] as String?) ?? 'OPEN',
    anchorJson: json['anchorJson'] as String?,
    createdAt:
        DateTime.tryParse(json['createdAt'] as String? ?? '') ?? DateTime.now(),
  );
}
