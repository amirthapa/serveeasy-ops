import 'package:equatable/equatable.dart';

abstract class ServiceFormState extends Equatable {
  const ServiceFormState();

  @override
  List<Object?> get props => [];
}

class ServiceFormEditing extends ServiceFormState {
  final String id; // empty string = create mode
  final String name;
  final String description;
  final String price;
  final String durationMinutes;
  final bool isActive;
  final String? nameError;
  final String? priceError;
  final String? durationError;

  const ServiceFormEditing({
    this.id = '',
    this.name = '',
    this.description = '',
    this.price = '',
    this.durationMinutes = '',
    this.isActive = true,
    this.nameError,
    this.priceError,
    this.durationError,
  });

  bool get isCreateMode => id.isEmpty;

  ServiceFormEditing copyWith({
    String? id,
    String? name,
    String? description,
    String? price,
    String? durationMinutes,
    bool? isActive,
    String? nameError,
    String? priceError,
    String? durationError,
  }) =>
      ServiceFormEditing(
        id: id ?? this.id,
        name: name ?? this.name,
        description: description ?? this.description,
        price: price ?? this.price,
        durationMinutes: durationMinutes ?? this.durationMinutes,
        isActive: isActive ?? this.isActive,
        nameError: nameError,
        priceError: priceError,
        durationError: durationError,
      );

  @override
  List<Object?> get props => [
        id,
        name,
        description,
        price,
        durationMinutes,
        isActive,
        nameError,
        priceError,
        durationError,
      ];
}

class ServiceFormValidationError extends ServiceFormState {
  final ServiceFormEditing form;

  const ServiceFormValidationError(this.form);

  @override
  List<Object?> get props => [form];
}

class ServiceFormSaving extends ServiceFormState {
  const ServiceFormSaving();
}

class ServiceFormSaved extends ServiceFormState {
  final String savedServiceId;

  const ServiceFormSaved(this.savedServiceId);

  @override
  List<Object?> get props => [savedServiceId];
}

class ServiceFormSaveError extends ServiceFormState {
  final String message;

  const ServiceFormSaveError(this.message);

  @override
  List<Object?> get props => [message];
}
