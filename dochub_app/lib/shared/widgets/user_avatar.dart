import 'package:flutter/material.dart';

import '../../core/config/app_config.dart';
import '../../core/utils/formatting.dart';

/// Circular avatar that shows the user's image if present, else colored initials.
class UserAvatar extends StatelessWidget {
  const UserAvatar({
    super.key,
    required this.name,
    required this.id,
    this.avatarUrl,
    this.radius = 18,
  });

  final String? name;
  final String? id;
  final String? avatarUrl;
  final double radius;

  String? get _resolvedUrl {
    final url = avatarUrl;
    if (url == null || url.isEmpty) return null;
    if (url.startsWith('http')) return url;
    return '${AppConfig.apiBaseUrl}$url';
  }

  @override
  Widget build(BuildContext context) {
    final url = _resolvedUrl;
    final bg = colorFromId(id ?? name ?? 'x');
    return CircleAvatar(
      radius: radius,
      backgroundColor: bg,
      foregroundImage: url != null ? NetworkImage(url) : null,
      child: Text(
        initials(name),
        style: TextStyle(
          color: const Color(0xFF0B0B0D),
          fontWeight: FontWeight.w700,
          fontSize: radius * 0.8,
        ),
      ),
    );
  }
}
