import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../application/auth_controller.dart';
import '../data/auth_repository.dart';

class LoginScreen extends ConsumerStatefulWidget {
  const LoginScreen({super.key});

  @override
  ConsumerState<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends ConsumerState<LoginScreen> {
  final _email = TextEditingController();
  final _formKey = GlobalKey<FormState>();
  bool _loading = false;
  String? _error;
  MagicLinkRequestResult? _sent;

  @override
  void dispose() {
    _email.dispose();
    super.dispose();
  }

  Future<void> _send() async {
    if (!_formKey.currentState!.validate()) return;
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final result = await ref
          .read(authControllerProvider.notifier)
          .requestMagicLink(_email.text.trim());
      setState(() => _sent = result);
    } catch (e) {
      setState(
        () => _error =
            'Could not send the magic link. Check the server URL and try again.',
      );
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _continueWithDevToken() async {
    final token = _sent?.devToken;
    if (token == null) return;
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      await ref.read(authControllerProvider.notifier).verifyToken(token);
      // Router redirect handles navigation on auth state change.
    } catch (e) {
      setState(() => _error = 'This link is invalid or expired.');
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return Scaffold(
      body: Center(
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(24),
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 420),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Row(
                  children: [
                    Container(
                      width: 36,
                      height: 36,
                      alignment: Alignment.center,
                      decoration: BoxDecoration(
                        color: theme.colorScheme.primary,
                        borderRadius: BorderRadius.circular(9),
                      ),
                      child: const Text(
                        'D',
                        style: TextStyle(fontWeight: FontWeight.w800),
                      ),
                    ),
                    const SizedBox(width: 10),
                    const Text(
                      'DocHub',
                      style: TextStyle(
                        fontSize: 18,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 32),
                if (_sent == null)
                  ..._buildForm(theme)
                else
                  ..._buildSent(theme),
                if (_error != null) ...[
                  const SizedBox(height: 12),
                  Text(
                    _error!,
                    style: TextStyle(color: theme.colorScheme.error),
                  ),
                ],
              ],
            ),
          ),
        ),
      ),
    );
  }

  List<Widget> _buildForm(ThemeData theme) => [
    Text(
      'Welcome to DocHub',
      style: theme.textTheme.headlineSmall?.copyWith(
        fontWeight: FontWeight.w700,
      ),
    ),
    const SizedBox(height: 8),
    Text(
      "Enter your email and we'll send you a secure magic link — no password required.",
      style: TextStyle(
        color: theme.colorScheme.onSurface.withValues(alpha: 0.7),
      ),
    ),
    const SizedBox(height: 24),
    Form(
      key: _formKey,
      child: TextFormField(
        controller: _email,
        keyboardType: TextInputType.emailAddress,
        autofillHints: const [AutofillHints.email],
        decoration: const InputDecoration(
          hintText: 'you@company.com',
          prefixIcon: Icon(Icons.mail_outline),
        ),
        validator: (v) =>
            (v == null || !v.contains('@')) ? 'Enter a valid email' : null,
        onFieldSubmitted: (_) => _send(),
      ),
    ),
    const SizedBox(height: 12),
    FilledButton(
      onPressed: _loading ? null : _send,
      child: _loading
          ? const SizedBox(
              width: 20,
              height: 20,
              child: CircularProgressIndicator(strokeWidth: 2),
            )
          : const Text('Send magic link'),
    ),
  ];

  List<Widget> _buildSent(ThemeData theme) => [
    Icon(
      Icons.mark_email_read_outlined,
      size: 40,
      color: theme.colorScheme.primary,
    ),
    const SizedBox(height: 12),
    Text(
      'Check your inbox',
      style: theme.textTheme.titleLarge?.copyWith(fontWeight: FontWeight.w700),
    ),
    const SizedBox(height: 8),
    Text(
      _sent!.message,
      style: TextStyle(
        color: theme.colorScheme.onSurface.withValues(alpha: 0.7),
      ),
    ),
    if (_sent!.devToken != null) ...[
      const SizedBox(height: 20),
      Container(
        padding: const EdgeInsets.all(14),
        decoration: BoxDecoration(
          color: theme.colorScheme.primary.withValues(alpha: 0.08),
          borderRadius: BorderRadius.circular(10),
          border: Border.all(
            color: theme.colorScheme.primary.withValues(alpha: 0.3),
          ),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'Dev mode',
              style: TextStyle(
                color: theme.colorScheme.primary,
                fontWeight: FontWeight.w700,
                fontSize: 12,
              ),
            ),
            const SizedBox(height: 4),
            const Text(
              "Email isn't configured, so you can sign in directly.",
              style: TextStyle(fontSize: 13),
            ),
            const SizedBox(height: 10),
            FilledButton(
              onPressed: _loading ? null : _continueWithDevToken,
              child: const Text('Continue to DocHub'),
            ),
          ],
        ),
      ),
    ],
    const SizedBox(height: 16),
    TextButton(
      onPressed: () => setState(() => _sent = null),
      child: const Text('Use a different email'),
    ),
  ];
}
