import 'package:flutter/services.dart';

/// MethodChannel bridge — Flutter asks native for the auth token and base URL.
/// Flutter never stores the token itself; it fetches on every request.
class AuthChannel {
  static const _channel = MethodChannel('serveeasy/auth');

  Future<String?> getToken() async {
    return _channel.invokeMethod<String>('getToken');
  }

  Future<String> getBaseUrl() async {
    return await _channel.invokeMethod<String>('getBaseUrl') ??
        'http://localhost:8080/';
  }
}
