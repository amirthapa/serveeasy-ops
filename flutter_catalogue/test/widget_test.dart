// Smoke test for the CatalogueApp widget.
// Note: MethodChannel calls to native (getToken, getBaseUrl) will not respond
// in the test environment — the app is not expected to fully render here.
// Full BLoC tests live in test/features/.

import 'package:flutter_test/flutter_test.dart';
import 'package:flutter_catalogue/app.dart';

void main() {
  testWidgets('CatalogueApp builds without crashing', (WidgetTester tester) async {
    await tester.pumpWidget(const CatalogueApp());
    // The widget tree initialises; channel calls fail silently in tests.
    expect(find.byType(CatalogueApp), findsOneWidget);
  });
}
