import 'package:flutter/services.dart';

/// MethodChannel bridge — Flutter notifies the native side when a service is
/// saved so the Android dashboard can refresh its counts.
class EventsChannel {
  static const _channel = MethodChannel('serveeasy/events');

  Future<void> notifyServiceSaved(String serviceId) async {
    await _channel.invokeMethod<void>('serviceSaved', {'serviceId': serviceId});
  }
}
