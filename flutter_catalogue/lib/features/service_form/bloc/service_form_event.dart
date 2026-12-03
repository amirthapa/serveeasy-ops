import 'package:equatable/equatable.dart';
import '../../../data/models/service.dart';

abstract class ServiceFormEvent extends Equatable {
  const ServiceFormEvent();

  @override
  List<Object?> get props => [];
}

/// Initialise the form. [existing] = null means create mode.
class ServiceFormLoaded extends ServiceFormEvent {
  final Service? existing;

  const ServiceFormLoaded({this.existing});

  @override
  List<Object?> get props => [existing];
}

class ServiceFormNameChanged extends ServiceFormEvent {
  final String name;

  const ServiceFormNameChanged(this.name);

  @override
  List<Object?> get props => [name];
}

class ServiceFormDescriptionChanged extends ServiceFormEvent {
  final String description;

  const ServiceFormDescriptionChanged(this.description);

  @override
  List<Object?> get props => [description];
}

class ServiceFormPriceChanged extends ServiceFormEvent {
  final String price;

  const ServiceFormPriceChanged(this.price);

  @override
  List<Object?> get props => [price];
}

class ServiceFormDurationChanged extends ServiceFormEvent {
  final String durationMinutes;

  const ServiceFormDurationChanged(this.durationMinutes);

  @override
  List<Object?> get props => [durationMinutes];
}

class ServiceFormActiveToggled extends ServiceFormEvent {
  const ServiceFormActiveToggled();
}

class ServiceFormSubmitted extends ServiceFormEvent {
  const ServiceFormSubmitted();
}
