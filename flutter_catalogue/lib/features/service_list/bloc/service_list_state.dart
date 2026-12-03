import 'package:equatable/equatable.dart';
import '../../../data/models/service.dart';

abstract class ServiceListState extends Equatable {
  const ServiceListState();

  @override
  List<Object?> get props => [];
}

class ServiceListInitial extends ServiceListState {
  const ServiceListInitial();
}

class ServiceListLoading extends ServiceListState {
  const ServiceListLoading();
}

class ServiceListLoaded extends ServiceListState {
  final List<Service> services;
  final List<Service> filteredServices;
  final String searchQuery;

  const ServiceListLoaded({
    required this.services,
    required this.filteredServices,
    this.searchQuery = '',
  });

  ServiceListLoaded copyWith({
    List<Service>? services,
    List<Service>? filteredServices,
    String? searchQuery,
  }) =>
      ServiceListLoaded(
        services: services ?? this.services,
        filteredServices: filteredServices ?? this.filteredServices,
        searchQuery: searchQuery ?? this.searchQuery,
      );

  @override
  List<Object?> get props => [services, filteredServices, searchQuery];
}

class ServiceListError extends ServiceListState {
  final String message;

  const ServiceListError(this.message);

  @override
  List<Object?> get props => [message];
}
