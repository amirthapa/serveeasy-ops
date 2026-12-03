import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import 'bridge/auth_channel.dart';
import 'bridge/connectivity_channel.dart';
import 'data/service_repository.dart';
import 'features/service_list/service_list_screen.dart';

/// Root widget for the Flutter Service Catalogue module.
///
/// Mirrors the host Android app's dark/light theme in real time via the
/// [ConnectivityChannel] EventChannel, which now carries [ConnectivityStatus.isDark].
/// This keeps the Flutter module visually consistent with the native app when the
/// user toggles the theme on the Dashboard.
class CatalogueApp extends StatefulWidget {
  const CatalogueApp({super.key});

  @override
  State<CatalogueApp> createState() => _CatalogueAppState();
}

class _CatalogueAppState extends State<CatalogueApp> {
  final _connectivityChannel = ConnectivityChannel();
  bool _isDark = false;

  @override
  Widget build(BuildContext context) {
    return StreamBuilder<ConnectivityStatus>(
      stream: _connectivityChannel.statusStream,
      builder: (context, snapshot) {
        // Update dark mode from the latest event without calling setState
        // (StreamBuilder already triggers a rebuild on every emission).
        final isDark = snapshot.data?.isDark ?? _isDark;
        if (isDark != _isDark) _isDark = isDark;

        return MaterialApp(
          title: 'Service Catalogue',
          debugShowCheckedModeBanner: false,
          themeMode: isDark ? ThemeMode.dark : ThemeMode.light,
          theme: ThemeData(
            colorScheme: ColorScheme.fromSeed(
              seedColor: const Color(0xFF1565C0),
            ),
            useMaterial3: true,
          ),
          darkTheme: ThemeData(
            colorScheme: ColorScheme.fromSeed(
              seedColor: const Color(0xFF1565C0),
              brightness: Brightness.dark,
            ),
            useMaterial3: true,
          ),
          home: RepositoryProvider(
            create: (_) => ServiceRepository(authChannel: AuthChannel()),
            child: const ServiceListScreen(),
          ),
        );
      },
    );
  }
}
