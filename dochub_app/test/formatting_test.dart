import 'package:dochub_app/core/utils/formatting.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('initials', () {
    test('uses first + last word', () {
      expect(initials('Ada Lovelace'), 'AL');
    });
    test('handles single word', () {
      expect(initials('Ada'), 'AD');
    });
    test('derives from email local part', () {
      expect(initials('ada.lovelace@example.com'), 'AL');
    });
    test('falls back for empty', () {
      expect(initials(null), '?');
      expect(initials(''), '?');
    });
  });

  group('relativeTime', () {
    test('recent times read as just now', () {
      expect(relativeTime(DateTime.now()), 'just now');
    });
    test('minutes ago', () {
      expect(
        relativeTime(DateTime.now().subtract(const Duration(minutes: 5))),
        '5m ago',
      );
    });
    test('hours ago', () {
      expect(
        relativeTime(DateTime.now().subtract(const Duration(hours: 3))),
        '3h ago',
      );
    });
  });

  test('colorFromId is deterministic', () {
    expect(colorFromId('abc'), colorFromId('abc'));
  });
}
