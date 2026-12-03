import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import '../../data/models/service.dart';
import '../../data/service_repository.dart';
import '../service_form/service_form_screen.dart';

class ServiceDetailScreen extends StatelessWidget {
  final Service service;

  const ServiceDetailScreen({super.key, required this.service});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: Text(service.name),
        actions: [
          IconButton(
            icon: const Icon(Icons.edit),
            tooltip: 'Edit',
            onPressed: () => Navigator.of(context).push(MaterialPageRoute(
              builder: (_) => RepositoryProvider.value(
                value: context.read<ServiceRepository>(),
                child: ServiceFormScreen(existing: service),
              ),
            )),
          ),
        ],
      ),
      body: ListView(
        padding: const EdgeInsets.all(24),
        children: [
          _InfoRow(label: 'Name', value: service.name),
          const Divider(height: 32),
          _InfoRow(
            label: 'Description',
            value: service.description.isEmpty ? '—' : service.description,
          ),
          const Divider(height: 32),
          Row(
            children: [
              Expanded(
                child: _InfoRow(
                    label: 'Price',
                    value: '\$${service.price.toStringAsFixed(2)}'),
              ),
              Expanded(
                child: _InfoRow(
                    label: 'Duration',
                    value: '${service.durationMinutes} min'),
              ),
            ],
          ),
          const Divider(height: 32),
          _InfoRow(
            label: 'Status',
            value: service.isActive ? 'Active' : 'Inactive',
            valueColor:
                service.isActive ? Colors.green.shade700 : Colors.red.shade700,
          ),
        ],
      ),
    );
  }
}

class _InfoRow extends StatelessWidget {
  final String label;
  final String value;
  final Color? valueColor;

  const _InfoRow({required this.label, required this.value, this.valueColor});

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          label.toUpperCase(),
          style: Theme.of(context).textTheme.labelSmall?.copyWith(
                color: Theme.of(context).colorScheme.onSurfaceVariant,
                letterSpacing: 1,
              ),
        ),
        const SizedBox(height: 6),
        Text(
          value,
          style: Theme.of(context)
              .textTheme
              .bodyLarge
              ?.copyWith(color: valueColor),
        ),
      ],
    );
  }
}
