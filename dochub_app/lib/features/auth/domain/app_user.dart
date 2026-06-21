import 'dart:convert';

class AppUser {
  const AppUser({
    required this.id,
    required this.email,
    required this.displayName,
    this.avatarUrl,
  });

  final String id;
  final String email;
  final String displayName;
  final String? avatarUrl;

  AppUser copyWith({String? displayName, String? avatarUrl}) => AppUser(
    id: id,
    email: email,
    displayName: displayName ?? this.displayName,
    avatarUrl: avatarUrl ?? this.avatarUrl,
  );

  factory AppUser.fromJson(Map<String, dynamic> json) => AppUser(
    id: json['id'] as String,
    email: json['email'] as String,
    displayName: (json['displayName'] as String?) ?? '',
    avatarUrl: json['avatarUrl'] as String?,
  );

  Map<String, dynamic> toJson() => {
    'id': id,
    'email': email,
    'displayName': displayName,
    'avatarUrl': avatarUrl,
  };

  String encode() => jsonEncode(toJson());

  static AppUser decode(String source) =>
      AppUser.fromJson(jsonDecode(source) as Map<String, dynamic>);
}
