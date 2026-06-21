import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:url_launcher/url_launcher.dart';
import 'package:webview_flutter/webview_flutter.dart';

import '../../../core/config/app_config.dart';
import '../../auth/application/auth_controller.dart';

/// Embeds the full web editor (rich text + real-time collaboration) in a WebView.
/// Authenticates by injecting the refresh token as the httpOnly-equivalent cookie
/// the web app reads on startup. Works with single-origin deploys (api + web on
/// the same host); for split origins, open in the browser instead.
class EditorWebViewScreen extends ConsumerStatefulWidget {
  const EditorWebViewScreen({super.key, required this.documentId});
  final String documentId;

  @override
  ConsumerState<EditorWebViewScreen> createState() =>
      _EditorWebViewScreenState();
}

class _EditorWebViewScreenState extends ConsumerState<EditorWebViewScreen> {
  late final WebViewController _controller;
  int _progress = 0;

  String get _url => '${AppConfig.webBaseUrl}/documents/${widget.documentId}';

  @override
  void initState() {
    super.initState();
    _controller = WebViewController()
      ..setJavaScriptMode(JavaScriptMode.unrestricted)
      ..setBackgroundColor(const Color(0xFF0F0F12))
      ..setNavigationDelegate(
        NavigationDelegate(
          onProgress: (p) => setState(() => _progress = p),
          onPageFinished: (_) => setState(() => _progress = 100),
        ),
      );
    _bootstrap();
  }

  Future<void> _bootstrap() async {
    final refreshToken = ref.read(authControllerProvider.notifier).refreshToken;
    final host = Uri.parse(AppConfig.webBaseUrl).host;
    if (refreshToken != null) {
      await WebViewCookieManager().setCookie(
        WebViewCookie(
          name: 'dochub_refresh',
          value: refreshToken,
          domain: host,
          path: '/api/auth',
        ),
      );
    }
    await _controller.loadRequest(Uri.parse(_url));
  }

  Future<void> _openInBrowser() async {
    final uri = Uri.parse(_url);
    if (await canLaunchUrl(uri)) {
      await launchUrl(uri, mode: LaunchMode.externalApplication);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Editor'),
        actions: [
          IconButton(
            icon: const Icon(Icons.refresh),
            tooltip: 'Reload',
            onPressed: () => _controller.reload(),
          ),
          IconButton(
            icon: const Icon(Icons.open_in_browser),
            tooltip: 'Open in browser',
            onPressed: _openInBrowser,
          ),
        ],
        bottom: _progress < 100
            ? PreferredSize(
                preferredSize: const Size.fromHeight(2),
                child: LinearProgressIndicator(value: _progress / 100),
              )
            : null,
      ),
      body: WebViewWidget(controller: _controller),
    );
  }
}
