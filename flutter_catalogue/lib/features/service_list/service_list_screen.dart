import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import '../../data/models/service.dart';
import '../../data/service_repository.dart';
import '../../widgets/catalogue_header.dart';
import '../service_detail/service_detail_screen.dart';
import '../service_form/service_form_screen.dart';
import 'bloc/service_list_bloc.dart';
import 'bloc/service_list_event.dart';
import 'bloc/service_list_state.dart';

class ServiceListScreen extends StatelessWidget {
  const ServiceListScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return BlocProvider(
      create: (context) => ServiceListBloc(
        repository: context.read<ServiceRepository>(),
      )..add(const LoadServices()),
      child: const _ServiceListView(),
    );
  }
}

class _ServiceListView extends StatefulWidget {
  const _ServiceListView();

  @override
  State<_ServiceListView> createState() => _ServiceListViewState();
}

class _ServiceListViewState extends State<_ServiceListView> {
  final _searchController = TextEditingController();

  @override
  void dispose() {
    _searchController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Service Catalogue'),
        actions: [
          IconButton(
            icon: const Icon(Icons.add),
            tooltip: 'New service',
            onPressed: () => _openForm(context, null),
          ),
        ],
        bottom: PreferredSize(
          preferredSize: const Size.fromHeight(80),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              CatalogueHeader(),
              Padding(
                padding: const EdgeInsets.fromLTRB(16, 4, 16, 8),
                child: TextField(
                  controller: _searchController,
                  decoration: InputDecoration(
                    hintText: 'Search services…',
                    prefixIcon: const Icon(Icons.search),
                    suffixIcon: _searchController.text.isNotEmpty
                        ? IconButton(
                            icon: const Icon(Icons.clear),
                            onPressed: () {
                              _searchController.clear();
                              context
                                  .read<ServiceListBloc>()
                                  .add(const SearchServicesChanged(''));
                            },
                          )
                        : null,
                    filled: true,
                    fillColor: Theme.of(context).colorScheme.surface,
                    border: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(8)),
                    contentPadding: const EdgeInsets.symmetric(vertical: 0),
                  ),
                  onChanged: (q) => context
                      .read<ServiceListBloc>()
                      .add(SearchServicesChanged(q)),
                ),
              ),
            ],
          ),
        ),
      ),
      body: BlocBuilder<ServiceListBloc, ServiceListState>(
        builder: (context, state) {
          if (state is ServiceListLoading) {
            return const Center(child: CircularProgressIndicator());
          }
          if (state is ServiceListError) {
            return Center(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  const Icon(Icons.error_outline, size: 48, color: Colors.red),
                  const SizedBox(height: 8),
                  Text(state.message,
                      textAlign: TextAlign.center,
                      style: const TextStyle(color: Colors.red)),
                  TextButton(
                    onPressed: () => context
                        .read<ServiceListBloc>()
                        .add(const LoadServices()),
                    child: const Text('Retry'),
                  ),
                ],
              ),
            );
          }
          if (state is ServiceListLoaded) {
            if (state.filteredServices.isEmpty) {
              return Center(
                child: Text(
                  state.searchQuery.isEmpty
                      ? 'No services yet. Tap + to add one.'
                      : 'No results for "${state.searchQuery}".',
                ),
              );
            }
            return RefreshIndicator(
              onRefresh: () async => context
                  .read<ServiceListBloc>()
                  .add(const RefreshServices()),
              child: ListView.separated(
                padding: const EdgeInsets.all(16),
                itemCount: state.filteredServices.length,
                separatorBuilder: (context, index) => const SizedBox(height: 8),
                itemBuilder: (context, index) {
                  final service = state.filteredServices[index];
                  return _ServiceCard(
                    service: service,
                    onTap: () => _openDetail(context, service),
                    onEdit: () => _openForm(context, service),
                  );
                },
              ),
            );
          }
          return const SizedBox.shrink();
        },
      ),
    );
  }

  void _openDetail(BuildContext context, Service service) {
    Navigator.of(context).push(MaterialPageRoute(
      builder: (_) => RepositoryProvider.value(
        value: context.read<ServiceRepository>(),
        child: ServiceDetailScreen(service: service),
      ),
    ));
  }

  Future<void> _openForm(BuildContext context, Service? service) async {
    final saved = await Navigator.of(context).push<bool>(MaterialPageRoute(
      builder: (_) => RepositoryProvider.value(
        value: context.read<ServiceRepository>(),
        child: ServiceFormScreen(existing: service),
      ),
    ));
    if (saved == true && context.mounted) {
      context.read<ServiceListBloc>().add(const RefreshServices());
    }
  }
}

class _ServiceCard extends StatelessWidget {
  final Service service;
  final VoidCallback onTap;
  final VoidCallback onEdit;

  const _ServiceCard({
    required this.service,
    required this.onTap,
    required this.onEdit,
  });

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    return Card(
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(12),
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Expanded(
                          child: Text(service.name,
                              style: Theme.of(context).textTheme.titleMedium),
                        ),
                        _StatusChip(
                            isActive: service.isActive, colorScheme: cs),
                      ],
                    ),
                    if (service.description.isNotEmpty) ...[
                      const SizedBox(height: 4),
                      Text(
                        service.description,
                        style: Theme.of(context).textTheme.bodySmall,
                        maxLines: 2,
                        overflow: TextOverflow.ellipsis,
                      ),
                    ],
                    const SizedBox(height: 8),
                    Row(
                      children: [
                        const Icon(Icons.attach_money, size: 16),
                        Text(service.price.toStringAsFixed(2)),
                        const SizedBox(width: 16),
                        const Icon(Icons.access_time, size: 16),
                        Text('${service.durationMinutes} min'),
                      ],
                    ),
                  ],
                ),
              ),
              IconButton(
                icon: const Icon(Icons.edit_outlined),
                tooltip: 'Edit',
                onPressed: onEdit,
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _StatusChip extends StatelessWidget {
  final bool isActive;
  final ColorScheme colorScheme;

  const _StatusChip({required this.isActive, required this.colorScheme});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 2),
      decoration: BoxDecoration(
        color: isActive
            ? colorScheme.primaryContainer
            : colorScheme.errorContainer,
        borderRadius: BorderRadius.circular(12),
      ),
      child: Text(
        isActive ? 'Active' : 'Inactive',
        style: Theme.of(context).textTheme.labelSmall?.copyWith(
              color: isActive
                  ? colorScheme.onPrimaryContainer
                  : colorScheme.onErrorContainer,
            ),
      ),
    );
  }
}
