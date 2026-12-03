import 'package:flutter_bloc/flutter_bloc.dart';
import '../../../data/service_repository.dart';
import 'service_list_event.dart';
import 'service_list_state.dart';

class ServiceListBloc extends Bloc<ServiceListEvent, ServiceListState> {
  final ServiceRepository _repository;

  ServiceListBloc({required ServiceRepository repository})
      : _repository = repository,
        super(const ServiceListInitial()) {
    on<LoadServices>(_onLoad);
    on<RefreshServices>(_onRefresh);
    on<SearchServicesChanged>(_onSearch);
  }

  Future<void> _onLoad(
      LoadServices event, Emitter<ServiceListState> emit) async {
    emit(const ServiceListLoading());
    await _fetchServices(emit);
  }

  Future<void> _onRefresh(
      RefreshServices event, Emitter<ServiceListState> emit) async {
    await _fetchServices(emit);
  }

  void _onSearch(
      SearchServicesChanged event, Emitter<ServiceListState> emit) {
    if (state is! ServiceListLoaded) return;
    final current = state as ServiceListLoaded;
    final query = event.query.toLowerCase();
    final filtered = query.isEmpty
        ? current.services
        : current.services
            .where((s) =>
                s.name.toLowerCase().contains(query) ||
                s.description.toLowerCase().contains(query))
            .toList();
    emit(current.copyWith(filteredServices: filtered, searchQuery: event.query));
  }

  Future<void> _fetchServices(Emitter<ServiceListState> emit) async {
    try {
      final services = await _repository.getServices();
      emit(ServiceListLoaded(services: services, filteredServices: services));
    } catch (e) {
      emit(ServiceListError(e.toString()));
    }
  }
}
