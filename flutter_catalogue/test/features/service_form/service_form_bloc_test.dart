import 'package:bloc_test/bloc_test.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';

import 'package:flutter_catalogue/bridge/events_channel.dart';
import 'package:flutter_catalogue/data/models/service.dart';
import 'package:flutter_catalogue/data/service_repository.dart';
import 'package:flutter_catalogue/features/service_form/bloc/service_form_bloc.dart';
import 'package:flutter_catalogue/features/service_form/bloc/service_form_event.dart';
import 'package:flutter_catalogue/features/service_form/bloc/service_form_state.dart';

class MockServiceRepository extends Mock implements ServiceRepository {}

class MockEventsChannel extends Mock implements EventsChannel {}

// Allow any Service argument for createService / updateService matchers
class FakeService extends Fake implements Service {}

void main() {
  setUpAll(() {
    registerFallbackValue(FakeService());
  });

  group('ServiceFormBloc', () {
    late MockServiceRepository mockRepository;
    late MockEventsChannel mockEventsChannel;

    setUp(() {
      mockRepository = MockServiceRepository();
      mockEventsChannel = MockEventsChannel();
    });

    ServiceFormBloc buildBloc() => ServiceFormBloc(
          repository: mockRepository,
          eventsChannel: mockEventsChannel,
        );

    blocTest<ServiceFormBloc, ServiceFormState>(
      'Empty name emits ServiceFormValidationError with nameError set',
      build: buildBloc,
      seed: () => const ServiceFormEditing(price: '10.0', durationMinutes: '30'),
      act: (bloc) => bloc.add(const ServiceFormSubmitted()),
      expect: () => [
        isA<ServiceFormValidationError>().having(
          (e) => e.form.nameError,
          'nameError',
          isNotNull,
        ),
      ],
    );

    blocTest<ServiceFormBloc, ServiceFormState>(
      'Invalid price emits ServiceFormValidationError with priceError set',
      build: buildBloc,
      seed: () => const ServiceFormEditing(
          name: 'Test', price: 'abc', durationMinutes: '30'),
      act: (bloc) => bloc.add(const ServiceFormSubmitted()),
      expect: () => [
        isA<ServiceFormValidationError>().having(
          (e) => e.form.priceError,
          'priceError',
          isNotNull,
        ),
      ],
    );

    blocTest<ServiceFormBloc, ServiceFormState>(
      'Valid create form emits [ServiceFormSaving, ServiceFormSaved]',
      build: () {
        const savedService = Service(
          id: 'new-id',
          name: 'New Service',
          description: '',
          price: 50.0,
          durationMinutes: 60,
          isActive: true,
        );
        when(() => mockRepository.createService(any()))
            .thenAnswer((_) async => savedService);
        when(() => mockEventsChannel.notifyServiceSaved('new-id'))
            .thenAnswer((_) async {});
        return buildBloc();
      },
      seed: () => const ServiceFormEditing(
        name: 'New Service',
        price: '50.0',
        durationMinutes: '60',
      ),
      act: (bloc) => bloc.add(const ServiceFormSubmitted()),
      expect: () => [
        const ServiceFormSaving(),
        const ServiceFormSaved('new-id'),
      ],
      verify: (_) {
        verify(() => mockEventsChannel.notifyServiceSaved('new-id')).called(1);
      },
    );

    blocTest<ServiceFormBloc, ServiceFormState>(
      'Active toggle inverts isActive',
      build: buildBloc,
      seed: () => const ServiceFormEditing(isActive: true),
      act: (bloc) => bloc.add(const ServiceFormActiveToggled()),
      expect: () => [
        const ServiceFormEditing(isActive: false),
      ],
    );
  });
}
