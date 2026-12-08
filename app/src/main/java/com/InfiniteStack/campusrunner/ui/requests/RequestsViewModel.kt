package com.InfiniteStack.campusrunner.ui.requests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.InfiniteStack.campusrunner.data.remote.RealtimeEvent
import com.InfiniteStack.campusrunner.data.remote.RequestDto
import com.InfiniteStack.campusrunner.data.remote.SocketManager
import com.InfiniteStack.campusrunner.data.repository.RequestRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class RequestTab {
    MY_ORDERS,
    INCOMING_RUNS
}

class RequestsViewModel(
    private val requestRepository: RequestRepository,
    private val socketManager: SocketManager? = null
) : ViewModel() {
    private val _incomingRequests = MutableStateFlow<List<RequestDto>>(emptyList())
    val incomingRequests: StateFlow<List<RequestDto>> = _incomingRequests.asStateFlow()

    private val _myRequests = MutableStateFlow<List<RequestDto>>(emptyList())
    val myRequests: StateFlow<List<RequestDto>> = _myRequests.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        refresh()
        viewModelScope.launch {
            socketManager?.events?.collect { event ->
                when (event) {
                    is RealtimeEvent.NewRequest,
                    is RealtimeEvent.RequestAccepted,
                    is RealtimeEvent.RequestTaken,
                    is RealtimeEvent.RequestCancelled,
                    is RealtimeEvent.OrderStatusUpdated,
                    is RealtimeEvent.Reconnected -> refresh(silent = true)
                    else -> {}
                }
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun refresh(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _isLoading.value = true
            _incomingRequests.value = requestRepository.getIncomingRequests()
            _myRequests.value = requestRepository.getMyRequests()
            _isLoading.value = false
        }
    }

    fun acceptRequest(id: String) {
        viewModelScope.launch {
            val res = requestRepository.acceptRequest(id)
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.message ?: "Could not accept request"
            }
            refresh(silent = true)
        }
    }

    fun rejectRequest(id: String) {
        viewModelScope.launch {
            val res = requestRepository.rejectRequest(id)
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.message ?: "Could not reject request"
            }
            refresh(silent = true)
        }
    }

    fun updateStatus(id: String, status: String, actualCost: Int? = null) {
        viewModelScope.launch {
            val res = requestRepository.updateStatus(id, status, actualCost)
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.message ?: "Failed to update status"
            }
            refresh(silent = true)
        }
    }

    fun submitPayment(id: String, method: String, ref: String?) {
        viewModelScope.launch {
            val res = requestRepository.submitPayment(id, method, ref)
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.message ?: "Payment submission failed"
            }
            refresh(silent = true)
        }
    }

    fun confirmPayment(id: String) {
        viewModelScope.launch {
            val res = requestRepository.confirmPayment(id)
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.message ?: "Payment confirmation failed"
            }
            refresh(silent = true)
        }
    }

    class Factory(
        private val requestRepository: RequestRepository,
        private val socketManager: SocketManager? = null
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(RequestsViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return RequestsViewModel(requestRepository, socketManager) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
