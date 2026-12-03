import 'package:equatable/equatable.dart';

abstract class ServiceListEvent extends Equatable {
  const ServiceListEvent();

  @override
  List<Object?> get props => [];
}

class LoadServices extends ServiceListEvent {
  const LoadServices();
}

class RefreshServices extends ServiceListEvent {
  const RefreshServices();
}

class SearchServicesChanged extends ServiceListEvent {
  final String query;

  const SearchServicesChanged(this.query);

  @override
  List<Object?> get props => [query];
}
