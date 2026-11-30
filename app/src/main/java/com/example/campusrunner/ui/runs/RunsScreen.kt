package com.example.campusrunner.ui.runs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campusrunner.data.CampusShops
import com.example.campusrunner.data.remote.RealtimeEvent
import com.example.campusrunner.data.remote.RequestDto
import com.example.campusrunner.data.remote.RunDto
import com.example.campusrunner.data.remote.RunHistoryResponse
import com.example.campusrunner.data.remote.SocketManager
import com.example.campusrunner.data.repository.RequestRepository
import com.example.campusrunner.data.repository.RunRepository
import com.example.campusrunner.location.LocationProvider
import com.example.campusrunner.location.RunnerLocationService
import com.example.campusrunner.ui.components.ErrorBanner
import com.example.campusrunner.ui.components.StatusChip
import com.example.campusrunner.ui.home.StartRunSheet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RunsDashboardViewModel(
    private val runRepository: RunRepository,
    private val requestRepository: RequestRepository,
    private val socketManager: SocketManager
) : ViewModel() {
    private val _activeRun = MutableStateFlow<RunDto?>(null)
    val activeRun: StateFlow<RunDto?> = _activeRun.asStateFlow()

    private val _history = MutableStateFlow(RunHistoryResponse())
    val history: StateFlow<RunHistoryResponse> = _history.asStateFlow()

    private val _tasks = MutableStateFlow<List<RequestDto>>(emptyList())
    val tasks: StateFlow<List<RequestDto>> = _tasks.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isToggling = MutableStateFlow(false)
    val isToggling: StateFlow<Boolean> = _isToggling.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        refresh()
        viewModelScope.launch {
            socketManager.events.collect { event ->
                when (event) {
                    is RealtimeEvent.NewRequest,
                    is RealtimeEvent.RequestAccepted,
                    is RealtimeEvent.RequestTaken,
                    is RealtimeEvent.RequestCancelled,
                    is RealtimeEvent.OrderStatusUpdated,
                    is RealtimeEvent.RunnerAvailabilityChanged,
                    is RealtimeEvent.Reconnected -> refresh(silent = true)
                    else -> Unit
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
            _activeRun.value = runRepository.getMyActiveRun()
            _history.value = runRepository.getRunHistory().getOrDefault(RunHistoryResponse())
            _tasks.value = requestRepository.getIncomingRequests()
            _isLoading.value = false
        }
    }

    fun startRunAtShop(storeName: String, lat: Double, lng: Double, onRunStarted: (RunDto) -> Unit) {
        if (_isToggling.value) return
        viewModelScope.launch {
            _isToggling.value = true
            _errorMessage.value = null
            val res = runRepository.createRun(storeName, lat, lng)
            _isToggling.value = false
            if (res.isSuccess) {
                val run = res.getOrNull()!!
                _activeRun.value = run
                socketManager.setRunnerSubscribed(true)
                onRunStarted(run)
                refresh(silent = true)
            } else {
                _errorMessage.value = res.exceptionOrNull()?.message ?: "Could not go online"
            }
        }
    }

    fun goOffline(onRunStopped: () -> Unit) {
        if (_isToggling.value) return
        viewModelScope.launch {
            _isToggling.value = true
            _errorMessage.value = null
            val res = runRepository.goOffline()
            _isToggling.value = false
            if (res.isSuccess) {
                _activeRun.value = null
                socketManager.setRunnerSubscribed(false)
                onRunStopped()
                refresh(silent = true)
            } else {
                _errorMessage.value = res.exceptionOrNull()?.message ?: "Could not go offline"
                refresh(silent = true)
            }
        }
    }

    fun acceptTask(id: String) {
        viewModelScope.launch {
            val res = requestRepository.acceptRequest(id)
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.message ?: "Could not accept request"
            }
            refresh(silent = true)
        }
    }

    fun rejectTask(id: String) {
        viewModelScope.launch {
            val res = requestRepository.rejectRequest(id)
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.message ?: "Could not reject request"
            }
            refresh(silent = true)
        }
    }

    class Factory(
        private val runRepository: RunRepository,
        private val requestRepository: RequestRepository,
        private val socketManager: SocketManager
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return RunsDashboardViewModel(runRepository, requestRepository, socketManager) as T
        }
    }
}

@Composable
fun RunsScreen(
    runRepository: RunRepository,
    requestRepository: RequestRepository,
    locationProvider: LocationProvider,
    socketManager: SocketManager,
    onOpenTasks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vm: RunsDashboardViewModel = viewModel(
        factory = RunsDashboardViewModel.Factory(runRepository, requestRepository, socketManager)
    )
    val context = LocalContext.current
    val activeRun by vm.activeRun.collectAsState()
    val history by vm.history.collectAsState()
    val tasks by vm.tasks.collectAsState()
    val isLoading by vm.isLoading.collectAsState()
    val isToggling by vm.isToggling.collectAsState()
    val errorMessage by vm.errorMessage.collectAsState()
    var showShopPicker by remember { mutableStateOf(false) }

    val availableTasks = tasks.filter { it.status == "OPEN" }
    val activeDeliveries = tasks.filter { it.status in listOf("ACCEPTED", "SHOPPING", "PURCHASED", "BOUGHT", "ON_THE_WAY") }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Runner Dashboard", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    IconButton(onClick = { vm.refresh() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            if (!errorMessage.isNullOrBlank() && !showShopPicker) {
                item {
                    ErrorBanner(message = errorMessage!!, onDismiss = vm::clearError)
                }
            }

            // Availability Switch Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (activeRun != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (activeRun != null) "Runner Mode: ON" else "Runner Mode: OFF",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = activeRun?.let { "Online at ${it.storeName}" } ?: "Toggle ON to receive nearby requests",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = activeRun != null,
                            enabled = !isToggling,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    showShopPicker = true
                                } else {
                                    vm.goOffline { RunnerLocationService.stop(context) }
                                }
                            }
                        )
                    }
                }
            }

            // Stats Row
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Completed", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${history.completedDeliveries}", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Total Earnings", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("₹${history.totalEarnings}", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }

            // Active Deliveries
            if (activeDeliveries.isNotEmpty()) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Active Deliveries (${activeDeliveries.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        TextButton(onClick = onOpenTasks) { Text("Manage") }
                    }
                }
                items(activeDeliveries) { req ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(req.item, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("${req.storeName ?: "Shop"} -> ${req.deliveryLocation ?: "Campus"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusChip(status = req.status)
                        }
                    }
                }
            }

            // Available Requests
            item {
                Text("Available Requests (${availableTasks.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            if (isLoading && tasks.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (availableTasks.isEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DirectionsRun, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("No open requests nearby right now", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(availableTasks) { req ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(req.storeName ?: "Campus Shop", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("+₹${req.tip}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(req.item, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!req.deliveryLocation.isNullOrBlank()) {
                                Text("Deliver to: ${req.deliveryLocation}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { vm.rejectTask(req.id) }, modifier = Modifier.weight(1f)) {
                                    Text("Reject")
                                }
                                Button(
                                    onClick = { vm.acceptTask(req.id) },
                                    modifier = Modifier.weight(1.3f),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text("Accept", color = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // Past Runs History
            item {
                Text("Run History (${history.runs.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            items(history.runs.take(10)) { run ->
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(run.storeName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(run.expiresAt.take(16).replace("T", " "), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            if (run.isAvailable) "Active" else "Ended",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (run.isAvailable) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showShopPicker) {
        StartRunSheet(
            shops = CampusShops.list,
            errorMessage = errorMessage,
            isStarting = isToggling,
            onDismiss = {
                showShopPicker = false
                vm.clearError()
            },
            onStart = { name, lat, lng ->
                vm.startRunAtShop(name, lat, lng) { run ->
                    showShopPicker = false
                    if (locationProvider.hasLocationPermission()) {
                        RunnerLocationService.start(context, run.id)
                    }
                }
            }
        )
    }
}
