class Workspace {
  const Workspace({
    required this.id,
    required this.name,
    required this.slug,
    required this.role,
  });

  final String id;
  final String name;
  final String slug;
  final String role; // OWNER | ADMIN | EDITOR | VIEWER

  factory Workspace.fromJson(Map<String, dynamic> json) => Workspace(
    id: json['id'] as String,
    name: json['name'] as String,
    slug: (json['slug'] as String?) ?? '',
    role: (json['role'] as String?) ?? 'VIEWER',
  );
}
