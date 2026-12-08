package com.InfiniteStack.campusrunner.ui.runs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.InfiniteStack.campusrunner.data.CampusShops
import com.InfiniteStack.campusrunner.data.remote.RealtimeEvent
import com.InfiniteStack.campusrunner.data.remote.RequestDto
import com.InfiniteStack.campusrunner.data.remote.RunDto
import com.InfiniteStack.campusrunner.data.remote.RunHistoryResponse
import com.InfiniteStack.campusrunner.data.remote.SocketManager
import com.InfiniteStack.campusrunner.data.repository.RequestRepository
import com.InfiniteStack.campusrunner.data.repository.RunRepository
import com.InfiniteStack.campusrunner.location.LocationProvider
import com.InfiniteStack.campusrunner.location.RunnerLocationService
import com.InfiniteStack.campusrunner.ui.components.*
import com.InfiniteStack.campusrunner.ui.home.StartRunSheet
import com.InfiniteStack.campusrunner.ui.theme.*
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .neoDotBackground()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Dark Navy Live Header (Matching Image 5)
            item {
                NeoCard(containerColor = NeoDarkNavy) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "RUNNER MODE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeoGreen,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (activeRun != null) "You’re live." else "Offline.",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = NeoYellow,
                                letterSpacing = (-0.5).sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = activeRun?.let { "SHARING LOCATION · OFF ANYTIME" } ?: "TOGGLE ON TO RECEIVE BOUNTIES",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.8f),
                                letterSpacing = 0.5.sp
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
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NeoDarkNavy,
                                checkedTrackColor = NeoGreen,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFF4A4460),
                                checkedBorderColor = NeoDarkNavy,
                                uncheckedBorderColor = Color.White
                            )
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrBlank() && !showShopPicker) {
                item {
                    ErrorBanner(message = errorMessage!!, onDismiss = vm::clearError)
                }
            }

            // Section Header: Bounties near you (Matching Image 5)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bounties near you",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeoDarkNavy,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = "${availableTasks.size} OPEN",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeoDarkNavy.copy(alpha = 0.7f),
                        letterSpacing = 0.5.sp
                    )
                }
            }

            // Bounty Cards List
            if (availableTasks.isEmpty() && !isLoading) {
                item {
                    NeoCard(containerColor = NeoWhite) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No open bounties nearby right now.",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeoDarkNavy.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            } else {
                items(availableTasks) { req ->
                    val tipColor = if (req.tip >= 40) NeoPurple else Color(0xFFFF7052)
                    val itemCount = if (req.items.isNotEmpty()) req.items.size else 1
                    BountyCardItem(
                        title = req.storeName ?: "Campus Shop",
                        subtitle = "$itemCount ITEMS · ${req.deliveryLocation?.uppercase() ?: "CAMPUS"}",
                        tip = req.tip,
                        tipColor = tipColor,
                        onPass = { vm.rejectTask(req.id) },
                        onTake = { vm.acceptTask(req.id) }
                    )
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

@Composable
private fun BountyCardItem(
    title: String,
    subtitle: String,
    tip: Int,
    tipColor: Color,
    onPass: () -> Unit,
    onTake: () -> Unit
) {
    // Matching Image 5 Bounty Card design with left tip column
    NeoCard(containerColor = NeoWhite) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left split tip block (Image 5)
            Box(
                modifier = Modifier
                    .width(90.dp)
                    .fillMaxHeight()
                    .background(tipColor)
                    .drawBehind {
                        drawLine(
                            color = NeoDarkNavy,
                            start = Offset(size.width, 0f),
                            end = Offset(size.width, size.height),
                            strokeWidth = 2.5.dp.toPx()
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(vertical = 22.dp)
                ) {
                    Text(
                        text = "TIP",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeoDarkNavy,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "₹$tip",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeoDarkNavy
                    )
                }
            }

            // Right details & buttons block (Image 5)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NeoDarkNavy
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeoDarkNavy.copy(alpha = 0.7f),
                    letterSpacing = 0.5.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Pass Pill Button (Image 5)
                    Surface(
                        modifier = Modifier
                            .clickable(onClick = onPass),
                        shape = RoundedCornerShape(50),
                        color = NeoWhite,
                        border = BorderStroke(2.dp, NeoDarkNavy)
                    ) {
                        Text(
                            text = "Pass",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeoDarkNavy,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }

                    // Take it Pill Button (Image 5 - Yellow)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onTake),
                        shape = RoundedCornerShape(50),
                        color = NeoYellow,
                        border = BorderStroke(2.dp, NeoDarkNavy)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = "Take it",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = NeoDarkNavy
                            )
                        }
                    }
                }
            }
        }
    }
}
