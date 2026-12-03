import 'dart:convert';
import '../bridge/auth_channel.dart';
import 'api_client.dart';
import 'models/service.dart';

class ServiceRepository {
  final ApiClient _client;

  ServiceRepository({required AuthChannel authChannel})
      : _client = ApiClient(authChannel: authChannel);

  Future<List<Service>> getServices() async {
    final response = await _client.get('services');
    if (response.statusCode == 200) {
      final data = jsonDecode(response.body) as List<dynamic>;
      return data
          .map((e) => Service.fromJson(e as Map<String, dynamic>))
          .toList();
    }
    throw Exception('Failed to load services (${response.statusCode})');
  }

  Future<Service> createService(Service service) async {
    final response = await _client.post('services', service.toJson());
    if (response.statusCode == 201) {
      return Service.fromJson(
          jsonDecode(response.body) as Map<String, dynamic>);
    }
    throw Exception('Failed to create service (${response.statusCode})');
  }

  Future<Service> updateService(Service service) async {
    final response =
        await _client.put('services/${service.id}', service.toJson());
    if (response.statusCode == 200) {
      return Service.fromJson(
          jsonDecode(response.body) as Map<String, dynamic>);
    }
    throw Exception('Failed to update service (${response.statusCode})');
  }

  Future<Service> toggleActive(String serviceId) async {
    final response = await _client.patch('services/$serviceId/active');
    if (response.statusCode == 200) {
      return Service.fromJson(
          jsonDecode(response.body) as Map<String, dynamic>);
    }
    throw Exception('Failed to toggle service (${response.statusCode})');
  }
}
