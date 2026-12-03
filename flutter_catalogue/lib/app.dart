import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import 'bridge/auth_channel.dart';
import 'data/service_repository.dart';
import 'features/service_list/service_list_screen.dart';

/// Root widget for the Flutter Service Catalogue module.
/// Provides [ServiceRepository] to the entire subtree so screens can access it
/// without passing it down manually.
class CatalogueApp extends StatelessWidget {
  const CatalogueApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Service Catalogue',
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(
          seedColor: const Color(0xFF1565C0),
        ),
        useMaterial3: true,
      ),
      home: RepositoryProvider(
        create: (_) => ServiceRepository(authChannel: AuthChannel()),
        child: const ServiceListScreen(),
      ),
    );
  }
}
