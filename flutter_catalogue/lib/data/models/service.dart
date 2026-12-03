import 'package:equatable/equatable.dart';

class Service extends Equatable {
  final String id;
  final String name;
  final String description;
  final double price;
  final int durationMinutes;
  final bool isActive;

  const Service({
    required this.id,
    required this.name,
    required this.description,
    required this.price,
    required this.durationMinutes,
    required this.isActive,
  });

  factory Service.fromJson(Map<String, dynamic> json) => Service(
        id: json['id'] as String,
        name: json['name'] as String,
        description: json['description'] as String? ?? '',
        price: (json['price'] as num).toDouble(),
        durationMinutes: (json['duration_minutes'] as num).toInt(),
        isActive: json['is_active'] as bool? ?? true,
      );

  Map<String, dynamic> toJson() => {
        'name': name,
        'description': description,
        'price': price,
        'duration_minutes': durationMinutes,
        'is_active': isActive,
      };

  Service copyWith({
    String? id,
    String? name,
    String? description,
    double? price,
    int? durationMinutes,
    bool? isActive,
  }) =>
      Service(
        id: id ?? this.id,
        name: name ?? this.name,
        description: description ?? this.description,
        price: price ?? this.price,
        durationMinutes: durationMinutes ?? this.durationMinutes,
        isActive: isActive ?? this.isActive,
      );

  @override
  List<Object?> get props =>
      [id, name, description, price, durationMinutes, isActive];
}
