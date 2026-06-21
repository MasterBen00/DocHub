import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/storage/token_storage.dart';
import '../data/auth_repository.dart';
import '../domain/app_user.dart';

enum AuthStatus { unknown, authenticated, unauthenticated }

class AuthState {
  const AuthState(this.status, [this.user]);
  final AuthStatus status;
  final AppUser? user;

  bool get isAuthenticated => status == AuthStatus.authenticated;

  @override
  bool operator ==(Object other) =>
      other is AuthState &&
      other.status == status &&
      other.user?.id == user?.id;

  @override
  int get hashCode => Object.hash(status, user?.id);
}

final tokenStorageProvider = Provider<TokenStorage>((ref) => TokenStorage());

final authControllerProvider = NotifierProvider<AuthController, AuthState>(
  AuthController.new,
);

class AuthController extends Notifier<AuthState> {
  String? _accessToken;
  String? _refreshToken;

  String? get accessToken => _accessToken;

  /// Exposed for the embedded web editor, which authenticates by injecting this
  /// as the refresh cookie into the WebView (single-origin deploys).
  String? get refreshToken => _refreshToken;

  @override
  AuthState build() {
    _restore();
    return const AuthState(AuthStatus.unknown);
  }

  /// Startup: restore a session from the stored refresh token.
  Future<void> _restore() async {
    final storage = ref.read(tokenStorageProvider);
    _refreshToken = await storage.readRefreshToken();
    if (_refreshToken == null) {
      state = const AuthState(AuthStatus.unauthenticated);
      return;
    }
    final ok = await refreshSilently();
    if (!ok) state = const AuthState(AuthStatus.unauthenticated);
  }

  Future<MagicLinkRequestResult> requestMagicLink(String email) =>
      ref.read(authRepositoryProvider).requestMagicLink(email);

  Future<void> verifyToken(String token) async {
    final tokens = await ref.read(authRepositoryProvider).verify(token);
    await _apply(tokens);
  }

  /// Used by the Dio interceptor on 401. Returns true if a new access token was obtained.
  Future<bool> refreshSilently() async {
    final rt = _refreshToken;
    if (rt == null) return false;
    try {
      final tokens = await ref.read(authRepositoryProvider).refresh(rt);
      await _apply(tokens);
      return true;
    } catch (_) {
      return false;
    }
  }

  Future<void> logout() async {
    final rt = _refreshToken;
    try {
      if (rt != null) await ref.read(authRepositoryProvider).logout(rt);
    } catch (_) {
      // best-effort
    }
    _accessToken = null;
    _refreshToken = null;
    await ref.read(tokenStorageProvider).clear();
    state = const AuthState(AuthStatus.unauthenticated);
  }

  void updateUser(AppUser user) {
    ref.read(tokenStorageProvider).writeUser(user.encode());
    state = AuthState(AuthStatus.authenticated, user);
  }

  Future<void> _apply(AuthTokens tokens) async {
    _accessToken = tokens.accessToken;
    _refreshToken = tokens.refreshToken;
    final storage = ref.read(tokenStorageProvider);
    await storage.writeRefreshToken(tokens.refreshToken);
    await storage.writeUser(tokens.user.encode());
    state = AuthState(AuthStatus.authenticated, tokens.user);
  }
}
