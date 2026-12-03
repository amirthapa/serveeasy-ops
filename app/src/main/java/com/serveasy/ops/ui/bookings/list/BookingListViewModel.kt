package com.serveasy.ops.ui.bookings.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serveasy.ops.data.repository.BookingRepository
import com.serveasy.ops.domain.model.BookingStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BookingListViewModel
    @Inject
    constructor(
        private val bookingRepository: BookingRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(BookingListUiState())
        val uiState: StateFlow<BookingListUiState> = _uiState.asStateFlow()

        private val selectedStatus = MutableStateFlow<BookingStatus?>(null)
        private val searchQuery = MutableStateFlow("")
        private val fromDate = MutableStateFlow<String?>(null)
        private val toDate = MutableStateFlow<String?>(null)

        init {
            observeBookings()
            refresh()
        }

        private fun observeBookings() {
            viewModelScope.launch {
                combine(
                    bookingRepository.observeBookings(),
                    selectedStatus,
                    searchQuery,
                    fromDate,
                    toDate,
                ) { bookings, status, query, from, to ->
                    bookings.filter { booking ->
                        val matchesStatus = status == null || booking.status == status
                        val matchesQuery =
                            query.isBlank() ||
                                booking.customerName.contains(query, ignoreCase = true) ||
                                booking.serviceName.contains(query, ignoreCase = true)
                        // serviceSlot format: "yyyy-MM-dd HH:mm-HH:mm"
                        val bookingDate = booking.serviceSlot.substringBefore(" ")
                        val matchesFrom = from == null || bookingDate >= from
                        val matchesTo = to == null || bookingDate <= to
                        matchesStatus && matchesQuery && matchesFrom && matchesTo
                    }
                }.collect { filtered ->
                    _uiState.update { it.copy(bookings = filtered) }
                }
            }
        }

        fun onStatusFilterChange(status: BookingStatus?) {
            selectedStatus.value = status
            _uiState.update { it.copy(selectedStatus = status, currentPage = 1) }
        }

        fun onSearchChange(query: String) {
            searchQuery.value = query
            _uiState.update { it.copy(searchQuery = query) }
        }

        fun onFromDateChange(date: String?) {
            fromDate.value = date
            _uiState.update { it.copy(fromDate = date, currentPage = 1) }
        }

        fun onToDateChange(date: String?) {
            toDate.value = date
            _uiState.update { it.copy(toDate = date, currentPage = 1) }
        }

        fun refresh() {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true) }
                bookingRepository.syncFromNetwork()
                _uiState.update { it.copy(isLoading = false, currentPage = 1) }
            }
        }

        fun loadMore() {
            if (_uiState.value.isLoading || !_uiState.value.hasMore) return
            viewModelScope.launch {
                val nextPage = _uiState.value.currentPage + 1
                _uiState.update { it.copy(isLoading = true) }
                bookingRepository.syncFromNetwork()
                _uiState.update { it.copy(isLoading = false, currentPage = nextPage) }
            }
        }
    }
