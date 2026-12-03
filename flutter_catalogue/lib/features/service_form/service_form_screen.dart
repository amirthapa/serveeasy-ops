import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import '../../data/models/service.dart';
import '../../data/service_repository.dart';
import 'bloc/service_form_bloc.dart';
import 'bloc/service_form_event.dart';
import 'bloc/service_form_state.dart';

class ServiceFormScreen extends StatelessWidget {
  final Service? existing;

  const ServiceFormScreen({super.key, this.existing});

  @override
  Widget build(BuildContext context) {
    return BlocProvider(
      create: (context) => ServiceFormBloc(
        repository: context.read<ServiceRepository>(),
      )..add(ServiceFormLoaded(existing: existing)),
      child: const _ServiceFormView(),
    );
  }
}

class _ServiceFormView extends StatefulWidget {
  const _ServiceFormView();

  @override
  State<_ServiceFormView> createState() => _ServiceFormViewState();
}

class _ServiceFormViewState extends State<_ServiceFormView> {
  final _nameController = TextEditingController();
  final _descController = TextEditingController();
  final _priceController = TextEditingController();
  final _durationController = TextEditingController();

  @override
  void dispose() {
    _nameController.dispose();
    _descController.dispose();
    _priceController.dispose();
    _durationController.dispose();
    super.dispose();
  }

  /// Sync text controllers with bloc state without moving the cursor.
  void _syncControllers(ServiceFormEditing form) {
    if (_nameController.text != form.name) _nameController.text = form.name;
    if (_descController.text != form.description) {
      _descController.text = form.description;
    }
    if (_priceController.text != form.price) {
      _priceController.text = form.price;
    }
    if (_durationController.text != form.durationMinutes) {
      _durationController.text = form.durationMinutes;
    }
  }

  @override
  Widget build(BuildContext context) {
    return BlocConsumer<ServiceFormBloc, ServiceFormState>(
      listener: (context, state) {
        if (state is ServiceFormSaved) {
          ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(content: Text('Service saved successfully!')),
          );
          Navigator.of(context).pop(true);
        } else if (state is ServiceFormSaveError) {
          ScaffoldMessenger.of(context).showSnackBar(
            SnackBar(
              content: Text('Error: ${state.message}'),
              backgroundColor: Colors.red,
            ),
          );
          // Return to editing state after error
          context
              .read<ServiceFormBloc>()
              .add(const ServiceFormLoaded(existing: null));
        }
      },
      builder: (context, state) {
        ServiceFormEditing? form;
        if (state is ServiceFormEditing) form = state;
        if (state is ServiceFormValidationError) form = state.form;

        if (form != null) _syncControllers(form);

        final isLoading = state is ServiceFormSaving;
        final isEditMode = form?.id.isNotEmpty == true;

        return Scaffold(
          appBar: AppBar(
            title: Text(isEditMode ? 'Edit Service' : 'New Service'),
          ),
          body: form == null
              ? const Center(child: CircularProgressIndicator())
              : SingleChildScrollView(
                  padding: const EdgeInsets.all(16),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      _FormField(
                        controller: _nameController,
                        label: 'Service Name *',
                        error: form.nameError,
                        onChanged: (v) => context
                            .read<ServiceFormBloc>()
                            .add(ServiceFormNameChanged(v)),
                      ),
                      const SizedBox(height: 16),
                      _FormField(
                        controller: _descController,
                        label: 'Description',
                        maxLines: 3,
                        onChanged: (v) => context
                            .read<ServiceFormBloc>()
                            .add(ServiceFormDescriptionChanged(v)),
                      ),
                      const SizedBox(height: 16),
                      Row(
                        children: [
                          Expanded(
                            child: _FormField(
                              controller: _priceController,
                              label: 'Price *',
                              keyboardType: const TextInputType.numberWithOptions(
                                  decimal: true),
                              error: form.priceError,
                              onChanged: (v) => context
                                  .read<ServiceFormBloc>()
                                  .add(ServiceFormPriceChanged(v)),
                            ),
                          ),
                          const SizedBox(width: 16),
                          Expanded(
                            child: _FormField(
                              controller: _durationController,
                              label: 'Duration (min) *',
                              keyboardType: TextInputType.number,
                              error: form.durationError,
                              onChanged: (v) => context
                                  .read<ServiceFormBloc>()
                                  .add(ServiceFormDurationChanged(v)),
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 8),
                      SwitchListTile(
                        title: const Text('Active'),
                        subtitle: Text(
                          form.isActive
                              ? 'Visible to customers'
                              : 'Hidden from customers',
                        ),
                        value: form.isActive,
                        onChanged: (_) => context
                            .read<ServiceFormBloc>()
                            .add(const ServiceFormActiveToggled()),
                      ),
                      const SizedBox(height: 32),
                      FilledButton(
                        onPressed: isLoading
                            ? null
                            : () => context
                                .read<ServiceFormBloc>()
                                .add(const ServiceFormSubmitted()),
                        child: isLoading
                            ? const SizedBox(
                                width: 24,
                                height: 24,
                                child: CircularProgressIndicator(
                                    strokeWidth: 2, color: Colors.white),
                              )
                            : Text(isEditMode
                                ? 'Update Service'
                                : 'Create Service'),
                      ),
                    ],
                  ),
                ),
        );
      },
    );
  }
}

class _FormField extends StatelessWidget {
  final TextEditingController controller;
  final String label;
  final String? error;
  final int maxLines;
  final TextInputType keyboardType;
  final ValueChanged<String> onChanged;

  const _FormField({
    required this.controller,
    required this.label,
    required this.onChanged,
    this.error,
    this.maxLines = 1,
    this.keyboardType = TextInputType.text,
  });

  @override
  Widget build(BuildContext context) {
    return TextField(
      controller: controller,
      maxLines: maxLines,
      keyboardType: keyboardType,
      onChanged: onChanged,
      decoration: InputDecoration(
        labelText: label,
        errorText: error,
        border: const OutlineInputBorder(),
      ),
    );
  }
}
