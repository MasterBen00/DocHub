/// App-wide configuration. Override the backend URL at build/run time, e.g.
/// `flutter run --dart-define=API_BASE_URL=https://api.yourdomain.com`.
///
/// Default targets the local Docker Compose stack:
///  - Android emulator reaches the host machine via `10.0.2.2`.
///  - For an iOS simulator or desktop, pass `http://localhost:8088`.
class AppConfig {
  const AppConfig._();

  static const String apiBaseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: 'http://10.0.2.2:8088',
  );

  /// Single-origin deploy: the web app (used by the embedded editor) is served
  /// from the same origin as the API.
  static const String webBaseUrl = String.fromEnvironment(
    'WEB_BASE_URL',
    defaultValue: apiBaseUrl,
  );

  /// Header that switches the backend into native-client auth mode.
  static const Map<String, String> nativeHeaders = {
    'X-DocHub-Client': 'native',
  };
}
