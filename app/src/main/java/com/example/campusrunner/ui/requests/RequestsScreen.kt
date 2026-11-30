package com.example.campusrunner.ui.requests

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campusrunner.data.CampusLocationConfig
import com.example.campusrunner.data.remote.RealtimeEvent
import com.example.campusrunner.data.remote.RequestDto
import com.example.campusrunner.data.remote.SocketManager
import com.example.campusrunner.data.repository.RequestRepository
import com.example.campusrunner.ui.components.ErrorBanner
import com.example.campusrunner.ui.components.StatusChip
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestsScreen(
    requestRepository: RequestRepository,
    socketManager: SocketManager? = null,
    modifier: Modifier = Modifier
) {
    val viewModel: RequestsViewModel = viewModel(factory = RequestsViewModel.Factory(requestRepository, socketManager))
    val incoming by viewModel.incomingRequests.collectAsState()
    val mine by viewModel.myRequests.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var activeTab by remember { mutableStateOf(RequestTab.MY_ORDERS) }
    var selectedFilter by remember { mutableStateOf("All") }
    var selectedOrderForDetail by remember { mutableStateOf<RequestDto?>(null) }

    val myOrderFilters = listOf("All", "Open", "Accepted", "Shopping", "Purchased", "On the Way", "Delivered", "Cancelled")
    val runnerFilters = listOf("Available", "Accepted", "Active", "Completed", "Cancelled")
    val filters = if (activeTab == RequestTab.MY_ORDERS) myOrderFilters else runnerFilters

    LaunchedEffect(activeTab) {
        selectedFilter = filters.first()
    }

    val context = LocalContext.current
    val dialPhone = { phoneNumber: String ->
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber")))
    }

    val currentList = if (activeTab == RequestTab.MY_ORDERS) mine else incoming
    val filteredRequests = currentList.filter { req ->
        val st = req.status.uppercase()
        if (activeTab == RequestTab.MY_ORDERS) {
            when (selectedFilter.uppercase()) {
                "ALL" -> true
                "OPEN" -> st == "OPEN"
                "ACCEPTED" -> st == "ACCEPTED"
                "SHOPPING" -> st == "SHOPPING"
                "PURCHASED" -> st == "PURCHASED" || st == "BOUGHT"
                "ON THE WAY" -> st == "ON_THE_WAY"
                "DELIVERED" -> st == "DELIVERED"
                "CANCELLED" -> st == "CANCELLED" || st == "EXPIRED"
                else -> true
            }
        } else {
            when (selectedFilter.uppercase()) {
                "AVAILABLE" -> st == "OPEN"
                "ACCEPTED" -> st == "ACCEPTED"
                "ACTIVE" -> st in listOf("SHOPPING", "PURCHASED", "BOUGHT", "ON_THE_WAY")
                "COMPLETED" -> st == "DELIVERED"
                "CANCELLED" -> st == "CANCELLED" || st == "EXPIRED"
                else -> true
            }
        }
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Orders & Requests",
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(onClick = { viewModel.refresh() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = MaterialTheme.colorScheme.primary)
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                ErrorBanner(
                    message = errorMessage!!,
                    onDismiss = viewModel::clearError,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // Tab Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (activeTab == RequestTab.MY_ORDERS) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .clickable { activeTab = RequestTab.MY_ORDERS },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "My Orders (${mine.size})",
                        fontWeight = if (activeTab == RequestTab.MY_ORDERS) FontWeight.Bold else FontWeight.Medium,
                        color = if (activeTab == RequestTab.MY_ORDERS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (activeTab == RequestTab.INCOMING_RUNS) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .clickable { activeTab = RequestTab.INCOMING_RUNS },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Runner Tasks (${incoming.size})",
                        fontWeight = if (activeTab == RequestTab.INCOMING_RUNS) FontWeight.Bold else FontWeight.Medium,
                        color = if (activeTab == RequestTab.INCOMING_RUNS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Filter Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { filter ->
                    val isSelected = selectedFilter == filter
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { selectedFilter = filter }
                    ) {
                        Text(
                            text = filter,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            PullToRefreshBox(
                isRefreshing = isLoading,
                onRefresh = { viewModel.refresh() },
                modifier = Modifier.fillMaxSize()
            ) {
                if (filteredRequests.isEmpty() && !isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (activeTab == RequestTab.MY_ORDERS) Icons.Default.ShoppingBag else Icons.Default.DirectionsRun,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (activeTab == RequestTab.MY_ORDERS) "No orders in this filter" else "No runner tasks in this filter",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredRequests, key = { it.id }) { req ->
                            RequestCard(
                                req = req,
                                isRunnerView = activeTab == RequestTab.INCOMING_RUNS,
                                onOpenDetails = { selectedOrderForDetail = req },
                                onAccept = { viewModel.acceptRequest(req.id) },
                                onReject = { viewModel.rejectRequest(req.id) },
                                onUpdateStatus = { status, cost -> viewModel.updateStatus(req.id, status, cost) },
                                onConfirmPayment = { viewModel.confirmPayment(req.id) },
                                onCall = dialPhone
                            )
                        }
                    }
                }
            }
        }
    }

    // Order Tracking & Payment Bottom Sheet
    if (selectedOrderForDetail != null) {
        val current = (mine + incoming).firstOrNull { it.id == selectedOrderForDetail!!.id } ?: selectedOrderForDetail!!
        OrderTrackingSheet(
            req = current,
            isRunnerView = activeTab == RequestTab.INCOMING_RUNS,
            onDismiss = { selectedOrderForDetail = null },
            onSubmitPayment = { method, ref -> viewModel.submitPayment(current.id, method, ref) },
            onConfirmPayment = { viewModel.confirmPayment(current.id) },
            onCancel = { viewModel.updateStatus(current.id, "CANCELLED", null) },
            onCall = dialPhone
        )
    }
}

@Composable
fun RequestCard(
    req: RequestDto,
    isRunnerView: Boolean,
    onOpenDetails: () -> Unit,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onUpdateStatus: (String, Int?) -> Unit,
    onConfirmPayment: () -> Unit,
    onCall: (String) -> Unit
) {
    var showCostDialog by remember { mutableStateOf(false) }
    var actualCostInput by remember { mutableStateOf((req.estimatedCost.takeIf { it > 0 } ?: 0).toString()) }

        Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetails() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = req.storeName ?: "Campus Shop",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (req.items.isNotEmpty()) {
                            req.items.joinToString(", ") { "${it.quantity}x ${it.name}" }
                        } else req.item,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "+₹${req.tip} Reward",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Metadata row (cost, delivery, distance)
            val productCost = req.actualCost ?: req.estimatedCost
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        if (productCost > 0) append("Est. ₹$productCost · ")
                        if (!req.deliveryLocation.isNullOrBlank()) append("To: ${req.deliveryLocation}")
                        if (req.distanceMeters != null) append(" · ${CampusLocationConfig.formatDistance(req.distanceMeters)}")
                    }.trimEnd(' ', '·'),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(status = req.status)
            }

            val peerName = if (isRunnerView) (req.requesterName ?: "Student") else (req.runnerName ?: "Awaiting Runner")
            val peerPhone = if (isRunnerView) req.requesterPhone else req.runnerPhone
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isRunnerView) "Customer: $peerName" else "Runner: $peerName",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!peerPhone.isNullOrBlank()) {
                    TextButton(
                        onClick = { onCall(peerPhone) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Call", fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            if (isRunnerView) {
                when (req.status.uppercase()) {
                    "OPEN" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onReject,
                                modifier = Modifier.weight(1f).height(40.dp),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text("Reject", fontSize = 13.sp)
                            }
                            Button(
                                onClick = onAccept,
                                modifier = Modifier.weight(1.4f).height(40.dp),
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Accept (+₹${req.tip})", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    "ACCEPTED" -> {
                        Button(
                            onClick = { onUpdateStatus("SHOPPING", null) },
                            modifier = Modifier.fillMaxWidth().height(40.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Start Shopping", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    "SHOPPING" -> {
                        Button(
                            onClick = { showCostDialog = true },
                            modifier = Modifier.fillMaxWidth().height(40.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Text("Mark Items Purchased", color = MaterialTheme.colorScheme.onSecondary, fontWeight = FontWeight.Bold)
                        }
                    }
                    "PURCHASED", "BOUGHT" -> {
                        Button(
                            onClick = { onUpdateStatus("ON_THE_WAY", null) },
                            modifier = Modifier.fillMaxWidth().height(40.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Out for Delivery", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    "ON_THE_WAY" -> {
                        Button(
                            onClick = { onUpdateStatus("DELIVERED", null) },
                            modifier = Modifier.fillMaxWidth().height(40.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                        ) {
                            Text("Confirm Delivered", color = MaterialTheme.colorScheme.onTertiary, fontWeight = FontWeight.Bold)
                        }
                    }
                    "DELIVERED" -> {
                        if (req.paymentStatus == "SUBMITTED") {
                            Button(
                                onClick = onConfirmPayment,
                                modifier = Modifier.fillMaxWidth().height(40.dp),
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                            ) {
                                Text("Confirm Payment Received", color = MaterialTheme.colorScheme.onTertiary, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text(
                                text = "Delivered · Payment: ${req.paymentStatus}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tap to track order & payment",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                    if (req.status.uppercase() in listOf("OPEN", "ACCEPTED")) {
                        TextButton(onClick = { onUpdateStatus("CANCELLED", null) }) {
                            Text("Cancel", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    if (showCostDialog) {
        AlertDialog(
            onDismissRequest = { showCostDialog = false },
            title = { Text("Confirm Purchase Cost") },
            text = {
                OutlinedTextField(
                    value = actualCostInput,
                    onValueChange = { if (it.all { c -> c.isDigit() }) actualCostInput = it },
                    label = { Text("Actual Product Cost (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    showCostDialog = false
                    onUpdateStatus("PURCHASED", actualCostInput.toIntOrNull())
                }) {
                    Text("Save & Mark Purchased")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCostDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderTrackingSheet(
    req: RequestDto,
    isRunnerView: Boolean,
    onDismiss: () -> Unit,
    onSubmitPayment: (String, String?) -> Unit,
    onConfirmPayment: () -> Unit,
    onCancel: () -> Unit,
    onCall: (String) -> Unit
) {
    var paymentMethod by remember { mutableStateOf(req.paymentMethod) }
    var paymentRef by remember { mutableStateOf(req.paymentRef ?: "") }

    val steps = listOf(
        Triple("OPEN", "Order Placed", req.createdAt),
        Triple("ACCEPTED", "Runner Assigned", req.acceptedAt),
        Triple("SHOPPING", "Shopping at Store", req.shoppingAt),
        Triple("PURCHASED", "Items Purchased", req.purchasedAt),
        Triple("ON_THE_WAY", "Out for Delivery", req.onTheWayAt),
        Triple("DELIVERED", "Delivered", req.deliveredAt)
    )
    val normalizedStatus = if (req.status == "BOUGHT") "PURCHASED" else req.status.uppercase()
    val activeIdx = steps.indexOfFirst { it.first == normalizedStatus }

    val productCost = req.actualCost ?: req.estimatedCost
    val totalPayable = productCost + req.tip

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Order Tracking", style = MaterialTheme.typography.titleLarge)
                StatusChip(status = req.status)
            }

            Spacer(modifier = Modifier.height(6.dp))
            if (req.status.uppercase() in listOf("CANCELLED", "EXPIRED")) {
                Text(
                    text = if (req.status.uppercase() == "EXPIRED") "This order expired before it was completed." else "This order was cancelled.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Text("${req.storeName ?: "Campus Shop"} · ${req.item}", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!req.deliveryLocation.isNullOrBlank()) {
                Text("Delivery: ${req.deliveryLocation}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            if (!req.deliveryInstructions.isNullOrBlank()) {
                Text("Notes: ${req.deliveryInstructions}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Timeline
            steps.forEachIndexed { idx, (_, label, ts) ->
                val done = activeIdx >= idx || !ts.isNullOrBlank()
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = label,
                        fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 13.sp,
                        color = if (done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (!ts.isNullOrBlank()) {
                        Text(ts.take(16).replace("T", " "), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            // Payment Breakdown
            Text("Payment Breakdown", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Product Cost", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("₹$productCost", fontSize = 13.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Runner Reward", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("₹${req.tip}", fontSize = 13.sp)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total Payable", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("₹$totalPayable", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Method: ${req.paymentMethod} · Status: ${req.paymentStatus}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Manual UPI / Cash workflow
            if (!isRunnerView && req.status in listOf("PURCHASED", "BOUGHT", "ON_THE_WAY", "DELIVERED") && req.paymentStatus == "PENDING") {
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = paymentMethod == "UPI", onClick = { paymentMethod = "UPI" }, label = { Text("UPI") })
                    FilterChip(selected = paymentMethod == "CASH", onClick = { paymentMethod = "CASH" }, label = { Text("Cash") })
                }
                if (paymentMethod == "UPI") {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = paymentRef,
                        onValueChange = { paymentRef = it },
                        label = { Text("UPI Reference / Transaction ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { onSubmitPayment(paymentMethod, paymentRef.ifBlank { null }) },
                    enabled = paymentMethod != "UPI" || paymentRef.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        if (paymentMethod == "UPI") "Submit UPI Payment (₹$totalPayable)" else "Mark Cash Paid (₹$totalPayable)",
                        color = Color.White
                    )
                }
            } else if (isRunnerView && req.paymentStatus == "SUBMITTED") {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onConfirmPayment,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                ) {
                    Text("Confirm Payment Received", color = MaterialTheme.colorScheme.onTertiary)
                }
            }

            val peerPhone = if (isRunnerView) req.requesterPhone else req.runnerPhone
            if (!peerPhone.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(onClick = { onCall(peerPhone) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Call ${if (isRunnerView) "Customer" else "Runner"} ($peerPhone)")
                }
            }

            if (!isRunnerView && req.status in listOf("OPEN", "ACCEPTED")) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = {
                    onCancel()
                    onDismiss()
                }, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancel Order", color = MaterialTheme.colorScheme.error)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
