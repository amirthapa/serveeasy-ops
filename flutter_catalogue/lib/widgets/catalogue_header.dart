import 'package:flutter/material.dart';
import '../bridge/connectivity_channel.dart';

/// Persistent header bar driven by the native EventChannel.
/// Shows a coloured banner when offline or when there are pending syncs.
/// Renders nothing when online with no pending actions.
class CatalogueHeader extends StatelessWidget {
  CatalogueHeader({super.key});

  final _connectivityChannel = ConnectivityChannel();

  @override
  Widget build(BuildContext context) {
    return StreamBuilder<ConnectivityStatus>(
      stream: _connectivityChannel.statusStream,
      builder: (context, snapshot) {
        final connected = snapshot.data?.connected ?? true;
        final pendingCount = snapshot.data?.pendingCount ?? 0;

        if (connected && pendingCount == 0) return const SizedBox.shrink();

        final isOffline = !connected;
        final color =
            isOffline ? Colors.red.shade100 : Colors.orange.shade100;
        final textColor =
            isOffline ? Colors.red.shade800 : Colors.orange.shade800;
        final icon = isOffline ? Icons.wifi_off : Icons.sync;
        final message = isOffline
            ? 'Offline — $pendingCount pending sync${pendingCount != 1 ? 's' : ''}'
            : '$pendingCount pending sync${pendingCount != 1 ? 's' : ''}';

        return Container(
          width: double.infinity,
          color: color,
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
          child: Row(
            children: [
              Icon(icon, size: 16, color: textColor),
              const SizedBox(width: 8),
              Text(
                message,
                style: Theme.of(context)
                    .textTheme
                    .bodySmall
                    ?.copyWith(color: textColor),
              ),
            ],
          ),
        );
      },
    );
  }
}
