import 'package:flutter/services.dart';

/// EventChannel bridge — the native side streams connectivity status and the
/// live pending-booking count into this Flutter header widget.
class ConnectivityChannel {
  static const _channel = EventChannel('serveeasy/connectivity');

  Stream<ConnectivityStatus> get statusStream {
    return _channel.receiveBroadcastStream().map((event) {
      final map = Map<String, dynamic>.from(event as Map);
      return ConnectivityStatus(
        connected: map['connected'] as bool? ?? true,
        pendingCount: map['pendingCount'] as int? ?? 0,
      );
    });
  }
}

class ConnectivityStatus {
  final bool connected;
  final int pendingCount;

  const ConnectivityStatus({
    required this.connected,
    required this.pendingCount,
  });
}
