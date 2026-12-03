import 'package:flutter/services.dart';

/// EventChannel bridge — the native side streams connectivity status, the
/// live pending-booking count, and the host app's dark-mode preference.
class ConnectivityChannel {
  static const _channel = EventChannel('serveeasy/connectivity');

  Stream<ConnectivityStatus> get statusStream {
    return _channel.receiveBroadcastStream().map((event) {
      final map = Map<String, dynamic>.from(event as Map);
      return ConnectivityStatus(
        connected: map['connected'] as bool? ?? true,
        pendingCount: map['pendingCount'] as int? ?? 0,
        isDark: map['isDark'] as bool? ?? false,
      );
    });
  }
}

class ConnectivityStatus {
  final bool connected;
  final int pendingCount;
  final bool isDark;

  const ConnectivityStatus({
    required this.connected,
    required this.pendingCount,
    this.isDark = false,
  });
}
