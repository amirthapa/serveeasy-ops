import 'package:flutter_bloc/flutter_bloc.dart';
import '../../../bridge/events_channel.dart';
import '../../../data/models/service.dart';
import '../../../data/service_repository.dart';
import 'service_form_event.dart';
import 'service_form_state.dart';

class ServiceFormBloc extends Bloc<ServiceFormEvent, ServiceFormState> {
  final ServiceRepository _repository;
  final EventsChannel _eventsChannel;

  ServiceFormBloc({
    required ServiceRepository repository,
    EventsChannel? eventsChannel,
  })  : _repository = repository,
        _eventsChannel = eventsChannel ?? EventsChannel(),
        super(const ServiceFormEditing()) {
    on<ServiceFormLoaded>(_onLoaded);
    on<ServiceFormNameChanged>(_onNameChanged);
    on<ServiceFormDescriptionChanged>(_onDescriptionChanged);
    on<ServiceFormPriceChanged>(_onPriceChanged);
    on<ServiceFormDurationChanged>(_onDurationChanged);
    on<ServiceFormActiveToggled>(_onActiveToggled);
    on<ServiceFormSubmitted>(_onSubmitted);
  }

  void _onLoaded(ServiceFormLoaded event, Emitter<ServiceFormState> emit) {
    if (event.existing != null) {
      final s = event.existing!;
      emit(ServiceFormEditing(
        id: s.id,
        name: s.name,
        description: s.description,
        price: s.price.toString(),
        durationMinutes: s.durationMinutes.toString(),
        isActive: s.isActive,
      ));
    } else {
      emit(const ServiceFormEditing());
    }
  }

  void _onNameChanged(
      ServiceFormNameChanged event, Emitter<ServiceFormState> emit) {
    if (state is ServiceFormEditing) {
      emit((state as ServiceFormEditing)
          .copyWith(name: event.name, nameError: null));
    }
  }

  void _onDescriptionChanged(
      ServiceFormDescriptionChanged event, Emitter<ServiceFormState> emit) {
    if (state is ServiceFormEditing) {
      emit((state as ServiceFormEditing)
          .copyWith(description: event.description));
    }
  }

  void _onPriceChanged(
      ServiceFormPriceChanged event, Emitter<ServiceFormState> emit) {
    if (state is ServiceFormEditing) {
      emit((state as ServiceFormEditing)
          .copyWith(price: event.price, priceError: null));
    }
  }

  void _onDurationChanged(
      ServiceFormDurationChanged event, Emitter<ServiceFormState> emit) {
    if (state is ServiceFormEditing) {
      emit((state as ServiceFormEditing)
          .copyWith(durationMinutes: event.durationMinutes, durationError: null));
    }
  }

  void _onActiveToggled(
      ServiceFormActiveToggled event, Emitter<ServiceFormState> emit) {
    if (state is ServiceFormEditing) {
      final current = state as ServiceFormEditing;
      emit(current.copyWith(isActive: !current.isActive));
    }
  }

  Future<void> _onSubmitted(
      ServiceFormSubmitted event, Emitter<ServiceFormState> emit) async {
    if (state is! ServiceFormEditing) return;
    final form = state as ServiceFormEditing;

    // Validation
    String? nameError;
    String? priceError;
    String? durationError;

    if (form.name.trim().isEmpty) nameError = 'Service name is required';
    final price = double.tryParse(form.price);
    if (price == null || price < 0) priceError = 'Enter a valid price';
    final duration = int.tryParse(form.durationMinutes);
    if (duration == null || duration <= 0) {
      durationError = 'Enter a valid duration';
    }

    if (nameError != null || priceError != null || durationError != null) {
      emit(ServiceFormValidationError(form.copyWith(
        nameError: nameError,
        priceError: priceError,
        durationError: durationError,
      )));
      return;
    }

    emit(const ServiceFormSaving());
    try {
      final service = Service(
        id: form.id,
        name: form.name.trim(),
        description: form.description.trim(),
        price: price!,
        durationMinutes: duration!,
        isActive: form.isActive,
      );

      final saved = form.isCreateMode
          ? await _repository.createService(service)
          : await _repository.updateService(service);

      // Notify native side so the Android dashboard refreshes
      await _eventsChannel.notifyServiceSaved(saved.id);
      emit(ServiceFormSaved(saved.id));
    } catch (e) {
      emit(ServiceFormSaveError(e.toString()));
    }
  }
}
