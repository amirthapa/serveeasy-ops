import 'dart:convert';
import 'package:http/http.dart' as http;
import '../bridge/auth_channel.dart';

/// Thin HTTP wrapper that fetches the auth token and base URL from the native
/// side on every request so Flutter never caches credentials itself.
class ApiClient {
  final AuthChannel _authChannel;

  ApiClient({required AuthChannel authChannel}) : _authChannel = authChannel;

  Future<http.Response> get(String path) async {
    final baseUrl = await _authChannel.getBaseUrl();
    final token = await _authChannel.getToken();
    return http.get(Uri.parse('$baseUrl$path'), headers: _headers(token));
  }

  Future<http.Response> post(String path, Map<String, dynamic> body) async {
    final baseUrl = await _authChannel.getBaseUrl();
    final token = await _authChannel.getToken();
    return http.post(
      Uri.parse('$baseUrl$path'),
      headers: _headers(token),
      body: jsonEncode(body),
    );
  }

  Future<http.Response> put(String path, Map<String, dynamic> body) async {
    final baseUrl = await _authChannel.getBaseUrl();
    final token = await _authChannel.getToken();
    return http.put(
      Uri.parse('$baseUrl$path'),
      headers: _headers(token),
      body: jsonEncode(body),
    );
  }

  Future<http.Response> patch(String path,
      [Map<String, dynamic>? body]) async {
    final baseUrl = await _authChannel.getBaseUrl();
    final token = await _authChannel.getToken();
    return http.patch(
      Uri.parse('$baseUrl$path'),
      headers: _headers(token),
      body: body != null ? jsonEncode(body) : null,
    );
  }

  Map<String, String> _headers(String? token) => {
        'Content-Type': 'application/json',
        if (token != null) 'Authorization': 'Bearer $token',
      };
}
