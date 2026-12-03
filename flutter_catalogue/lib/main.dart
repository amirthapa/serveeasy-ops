import 'package:flutter/material.dart';
import 'app.dart';

/// Entry point used when running the module standalone (flutter run).
/// When embedded in the Android host the cached FlutterEngine starts Dart
/// from the default entrypoint, which is this same main().
@pragma('vm:entry-point')
void main() => runApp(const CatalogueApp());
