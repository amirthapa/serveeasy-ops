import 'package:bloc_test/bloc_test.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';

import 'package:flutter_catalogue/data/models/service.dart';
import 'package:flutter_catalogue/data/service_repository.dart';
import 'package:flutter_catalogue/features/service_list/bloc/service_list_bloc.dart';
import 'package:flutter_catalogue/features/service_list/bloc/service_list_event.dart';
import 'package:flutter_catalogue/features/service_list/bloc/service_list_state.dart';

class MockServiceRepository extends Mock implements ServiceRepository {}

void main() {
  group('ServiceListBloc', () {
    late MockServiceRepository mockRepository;

    final testServices = [
      const Service(
        id: '1',
        name: 'Haircut',
        description: 'Short cut',
        price: 25.0,
        durationMinutes: 30,
        isActive: true,
      ),
      const Service(
        id: '2',
        name: 'Coloring',
        description: 'Full color treatment',
        price: 80.0,
        durationMinutes: 90,
        isActive: false,
      ),
    ];

    setUp(() {
      mockRepository = MockServiceRepository();
    });

    blocTest<ServiceListBloc, ServiceListState>(
      'LoadServices emits [ServiceListLoading, ServiceListLoaded] on success',
      build: () {
        when(() => mockRepository.getServices())
            .thenAnswer((_) async => testServices);
        return ServiceListBloc(repository: mockRepository);
      },
      act: (bloc) => bloc.add(const LoadServices()),
      expect: () => [
        const ServiceListLoading(),
        ServiceListLoaded(
          services: testServices,
          filteredServices: testServices,
        ),
      ],
    );

    blocTest<ServiceListBloc, ServiceListState>(
      'LoadServices emits [ServiceListLoading, ServiceListError] on failure',
      build: () {
        when(() => mockRepository.getServices())
            .thenThrow(Exception('Network error'));
        return ServiceListBloc(repository: mockRepository);
      },
      act: (bloc) => bloc.add(const LoadServices()),
      expect: () => [
        const ServiceListLoading(),
        isA<ServiceListError>(),
      ],
    );

    blocTest<ServiceListBloc, ServiceListState>(
      'SearchServicesChanged filters services by name',
      build: () => ServiceListBloc(repository: mockRepository),
      seed: () => ServiceListLoaded(
        services: testServices,
        filteredServices: testServices,
      ),
      act: (bloc) => bloc.add(const SearchServicesChanged('hair')),
      expect: () => [
        ServiceListLoaded(
          services: testServices,
          filteredServices: [testServices[0]],
          searchQuery: 'hair',
        ),
      ],
    );

    blocTest<ServiceListBloc, ServiceListState>(
      'SearchServicesChanged with empty query restores full list',
      build: () => ServiceListBloc(repository: mockRepository),
      seed: () => ServiceListLoaded(
        services: testServices,
        filteredServices: [testServices[0]],
        searchQuery: 'hair',
      ),
      act: (bloc) => bloc.add(const SearchServicesChanged('')),
      expect: () => [
        ServiceListLoaded(
          services: testServices,
          filteredServices: testServices,
          searchQuery: '',
        ),
      ],
    );
  });
}
