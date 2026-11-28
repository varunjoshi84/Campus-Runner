package com.example.campusrunner.ui.home

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campusrunner.BuildConfig
import com.example.campusrunner.data.CampusLocationConfig
import com.example.campusrunner.data.CampusShop
import com.example.campusrunner.data.CampusShops
import com.example.campusrunner.data.TokenStore
import com.example.campusrunner.data.remote.*
import com.example.campusrunner.data.repository.NotificationRepository
import com.example.campusrunner.data.repository.RequestRepository
import com.example.campusrunner.data.repository.RunRepository
import com.example.campusrunner.data.repository.StoreRepository
import com.example.campusrunner.location.LocationProvider
import com.example.campusrunner.location.LocationResult
import com.example.campusrunner.location.RunnerLocationService
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.viewinterop.AndroidView
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition as MapLibreCameraPosition
import org.maplibre.android.geometry.LatLng as MapLibreLatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val runRepository: RunRepository,
    private val requestRepository: RequestRepository,
    private val storeRepository: StoreRepository,
    private val notificationRepository: NotificationRepository,
    private val locationClient: LocationProvider,
    private val tokenStore: TokenStore,
    private val socketManager: SocketManager? = null
) : ViewModel() {
    private val _runs = MutableStateFlow<List<RunDto>>(emptyList())
    val runs: StateFlow<List<RunDto>> = _runs.asStateFlow()

    private val _shops = MutableStateFlow<List<CampusShop>>(emptyList())
    val shops: StateFlow<List<CampusShop>> = _shops.asStateFlow()

    private val _myRun = MutableStateFlow<RunDto?>(null)
    val myRun: StateFlow<RunDto?> = _myRun.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _locationStatus = MutableStateFlow("Locating...")
    val locationStatus: StateFlow<String> = _locationStatus.asStateFlow()

    private val _needsLocationPermission = MutableStateFlow(false)
    val needsLocationPermission: StateFlow<Boolean> = _needsLocationPermission.asStateFlow()

    private val _gpsDisabled = MutableStateFlow(false)
    val gpsDisabled: StateFlow<Boolean> = _gpsDisabled.asStateFlow()

    private val _hasRealLocation = MutableStateFlow(false)
    val hasRealLocation: StateFlow<Boolean> = _hasRealLocation.asStateFlow()

    private val _unreadNotifications = MutableStateFlow(0)
    val unreadNotifications: StateFlow<Int> = _unreadNotifications.asStateFlow()

    private val _notifications = MutableStateFlow<List<NotificationDto>>(emptyList())
    val notifications: StateFlow<List<NotificationDto>> = _notifications.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _isSubmittingRequest = MutableStateFlow(false)
    val isSubmittingRequest: StateFlow<Boolean> = _isSubmittingRequest.asStateFlow()

    var currentLat by mutableDoubleStateOf(CampusLocationConfig.LPU_LAT)
    var currentLng by mutableDoubleStateOf(CampusLocationConfig.LPU_LNG)

    init {
        refreshData()
        viewModelScope.launch {
            socketManager?.events?.collect { event ->
                when (event) {
                    is RealtimeEvent.RunnerAvailabilityChanged,
                    is RealtimeEvent.NotificationReceived,
                    is RealtimeEvent.Reconnected -> refreshData()
                    else -> {}
                }
            }
        }
    }

    fun clearError() {
        _actionError.value = null
    }

    fun refreshData() {
        viewModelScope.launch {
            _isLoading.value = true
            when (val loc = locationClient.getCurrentLocation()) {
                is LocationResult.Success -> {
                    currentLat = loc.lat
                    currentLng = loc.lng
                    _hasRealLocation.value = true
                    _needsLocationPermission.value = false
                    _gpsDisabled.value = false
                    _locationStatus.value = CampusLocationConfig.LPU_CAMPUS_NAME
                }
                is LocationResult.PermissionDenied -> {
                    _hasRealLocation.value = false
                    _needsLocationPermission.value = true
                    _gpsDisabled.value = false
                    _locationStatus.value = "Location permission needed (showing LPU campus)"
                }
                is LocationResult.GpsDisabled -> {
                    _hasRealLocation.value = false
                    _needsLocationPermission.value = false
                    _gpsDisabled.value = true
                    _locationStatus.value = "GPS disabled (showing LPU campus)"
                }
                is LocationResult.Error -> {
                    _hasRealLocation.value = false
                    _locationStatus.value = "Using LPU campus area"
                }
            }

            _runs.value = runRepository.getNearbyRuns(currentLat, currentLng)
            _shops.value = storeRepository.getStores(currentLat, currentLng)
            _myRun.value = runRepository.getMyActiveRun()
            val notifResp = notificationRepository.getNotifications()
            _unreadNotifications.value = notifResp.unreadCount
            _notifications.value = notifResp.notifications
            _isLoading.value = false
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            notificationRepository.markAllRead()
            _unreadNotifications.value = 0
            _notifications.value = _notifications.value.map { it.copy(isRead = true) }
        }
    }

    fun startRun(storeName: String, lat: Double, lng: Double, onSuccess: (RunDto) -> Unit = {}) {
        viewModelScope.launch {
            _actionError.value = null
            val res = runRepository.createRun(storeName, lat, lng)
            if (res.isSuccess) {
                val created = res.getOrNull()!!
                _myRun.value = created
                socketManager?.setRunnerSubscribed(true)
                refreshData()
                onSuccess(created)
            } else {
                _actionError.value = res.exceptionOrNull()?.message ?: "Could not start Runner Mode"
            }
        }
    }

    fun endRun(runId: String, onEnded: () -> Unit = {}) {
        viewModelScope.launch {
            val res = runRepository.endRun(runId)
            if (res.isSuccess) {
                _myRun.value = null
                socketManager?.setRunnerSubscribed(false)
                refreshData()
                onEnded()
            } else {
                _actionError.value = res.exceptionOrNull()?.message ?: "Failed to stop Runner Mode"
            }
        }
    }

    fun submitBuyForMeRequest(request: CreateRequestRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isSubmittingRequest.value = true
            _actionError.value = null
            val res = requestRepository.createBuyForMeRequest(request)
            _isSubmittingRequest.value = false
            if (res.isSuccess) {
                onSuccess()
            } else {
                _actionError.value = res.exceptionOrNull()?.message ?: "Failed to submit request"
            }
        }
    }

    class Factory(
        private val runRepository: RunRepository,
        private val requestRepository: RequestRepository,
        private val storeRepository: StoreRepository,
        private val notificationRepository: NotificationRepository,
        private val locationClient: LocationProvider,
        private val tokenStore: TokenStore,
        private val socketManager: SocketManager
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return HomeViewModel(
                    runRepository,
                    requestRepository,
                    storeRepository,
                    notificationRepository,
                    locationClient,
                    tokenStore,
                    socketManager
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    runRepository: RunRepository,
    requestRepository: RequestRepository,
    storeRepository: StoreRepository,
    notificationRepository: NotificationRepository,
    locationClient: LocationProvider,
    tokenStore: TokenStore,
    socketManager: SocketManager,
    onOrderCreated: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(
            runRepository,
            requestRepository,
            storeRepository,
            notificationRepository,
            locationClient,
            tokenStore,
            socketManager
        )
    )
    val context = LocalContext.current

    val runs by viewModel.runs.collectAsState()
    val shops by viewModel.shops.collectAsState()
    val myRun by viewModel.myRun.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val locationStatus by viewModel.locationStatus.collectAsState()
    val needsPermission by viewModel.needsLocationPermission.collectAsState()
    val gpsDisabled by viewModel.gpsDisabled.collectAsState()
    val hasRealLocation by viewModel.hasRealLocation.collectAsState()
    val unreadCount by viewModel.unreadNotifications.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val actionError by viewModel.actionError.collectAsState()
    val isSubmitting by viewModel.isSubmittingRequest.collectAsState()

    var showStartRunSheet by remember { mutableStateOf(false) }
    var selectedShopForRequest by remember { mutableStateOf<CampusShop?>(null) }
    var selectedRunForRequest by remember { mutableStateOf<RunDto?>(null) }
    var inspectedShop by remember { mutableStateOf<CampusShop?>(null) }
    var inspectedRun by remember { mutableStateOf<RunDto?>(null) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showMapView by remember { mutableStateOf(false) }
    var savedStoreNames by remember { mutableStateOf(tokenStore.savedStoreNames) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshData()
    }

    LaunchedEffect(Unit) {
        if (!locationClient.hasLocationPermission()) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Keep foreground service synced with active run
    LaunchedEffect(myRun?.id) {
        val active = myRun
        if (active != null && locationClient.hasLocationPermission()) {
            RunnerLocationService.start(context, active.id)
        } else if (active == null) {
            RunnerLocationService.stop(context)
        }
    }

    val categories = listOf("All", "UniMall", "Canteen", "Tuck Shop", "Food Court", "Pharmacy", "Stationery")
    val firstName = remember(tokenStore.userName) {
        (tokenStore.userName ?: "Student").trim().split(" ").firstOrNull().orEmpty().ifBlank { "Student" }
    }

    val filteredShops = shops.filter { shop ->
        val matchesCategory = selectedCategory == "All" || shop.category.equals(selectedCategory, ignoreCase = true)
        val matchesSearch = searchQuery.isBlank() ||
            shop.name.contains(searchQuery, ignoreCase = true) ||
            shop.category.contains(searchQuery, ignoreCase = true)
        matchesCategory && matchesSearch
    }

    val filteredRuns = runs.filter { run ->
        val matchesSearch = searchQuery.isBlank() ||
            run.storeName.contains(searchQuery, ignoreCase = true) ||
            (run.runnerName?.contains(searchQuery, ignoreCase = true) == true)
        matchesSearch
    }

    // Full-screen Buy For Me sheet
    if (selectedShopForRequest != null || selectedRunForRequest != null) {
        com.example.campusrunner.ui.requests.RequestDetailScreen(
            shop = selectedShopForRequest,
            run = selectedRunForRequest,
            isSubmitting = isSubmitting,
            errorMessage = actionError,
            onDismiss = {
                viewModel.clearError()
                selectedShopForRequest = null
                selectedRunForRequest = null
            },
            onSubmit = { payload ->
                viewModel.submitBuyForMeRequest(payload) {
                    selectedShopForRequest = null
                    selectedRunForRequest = null
                    onOrderCreated()
                }
            }
        )
        return
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Header: Greeting + Location + Map/List Toggle + Notifications
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = firstName.first().uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Hi, $firstName",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = if (hasRealLocation) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = locationStatus,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showMapView = !showMapView }) {
                        Icon(
                            imageVector = if (showMapView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.Map,
                            contentDescription = "Toggle Map View",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { showNotificationsSheet = true }) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge { Text("$unreadCount") }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Permission / GPS warning banner
            if (needsPermission || gpsDisabled) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (needsPermission) "Enable location permission for accurate distance" else "Turn on GPS for live campus location",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                if (needsPermission) {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                } else {
                                    context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                }
                            }
                        ) {
                            Text(if (needsPermission) "Allow" else "Enable")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search LPU shops, runners...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Category Pills
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { category ->
                    val isSelected = selectedCategory == category
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { selectedCategory = category }
                    ) {
                        Text(
                            text = category,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Runner Mode Card (ON / OFF)
            if (myRun == null) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Runner Mode: OFF",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "At a campus shop? Go online & earn rewards",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Button(
                            onClick = {
                                if (!locationClient.hasLocationPermission()) {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                } else {
                                    showStartRunSheet = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Go Online", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Runner Mode: ON · ${myRun!!.storeName}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Sharing live campus location",
                                fontSize = 12.sp,
                                color = Color(0xFF10B981),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Button(
                            onClick = {
                                viewModel.endRun(myRun!!.id) {
                                    RunnerLocationService.stop(context)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Go Offline", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Section Header: Active Runner count & Map/List toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filteredShops.size} Shops · ${filteredRuns.size} Active Runners",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (showMapView) "List View" else "Map View",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { showMapView = !showMapView }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isLoading && shops.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (showMapView) {
                // MapLibre + OpenStreetMap — no billing, no API key needed
                OsmMapView(
                    shops = filteredShops,
                    runs = filteredRuns,
                    myRun = myRun,
                    centerLat = viewModel.currentLat,
                    centerLng = viewModel.currentLng,
                    onShopClick = { inspectedShop = it },
                    onRunnerClick = { run -> if (myRun?.id != run.id) inspectedRun = run },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                )
                Spacer(modifier = Modifier.height(10.dp))
            } else {
                ShopAndRunnerList(
                    shops = filteredShops,
                    runs = filteredRuns,
                    myRun = myRun,
                    savedStoreNames = savedStoreNames,
                    onToggleSave = { savedStoreNames = tokenStore.toggleSavedStore(it.name) },
                    onSelectShop = { selectedShopForRequest = it },
                    onSelectRun = { selectedRunForRequest = it },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // Start Runner Mode Sheet
    if (showStartRunSheet) {
        StartRunSheet(
            shops = shops.ifEmpty { CampusShops.list },
            onDismiss = { showStartRunSheet = false },
            onStart = { storeName, lat, lng ->
                viewModel.startRun(storeName, lat, lng) { created ->
                    showStartRunSheet = false
                    if (locationClient.hasLocationPermission()) {
                        RunnerLocationService.start(context, created.id)
                    }
                }
            }
        )
    }

    // Shop Marker Bottom Sheet
    if (inspectedShop != null) {
        val shop = inspectedShop!!
        ModalBottomSheet(onDismissRequest = { inspectedShop = null }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(shop.name, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "${shop.category} · ${shop.address ?: "LPU Campus"} · ${CampusLocationConfig.formatDistance(shop.distanceMeters)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        inspectedShop = null
                        selectedShopForRequest = shop
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Buy For Me from this Shop", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Runner Marker Bottom Sheet
    if (inspectedRun != null) {
        val run = inspectedRun!!
        ModalBottomSheet(onDismissRequest = { inspectedRun = null }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(run.runnerName ?: "Campus Runner", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Currently at ${run.storeName} · ${CampusLocationConfig.formatDistance(run.distanceMeters)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        inspectedRun = null
                        selectedRunForRequest = run
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Request Item from Runner", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Notifications History Bottom Sheet
    if (showNotificationsSheet) {
        ModalBottomSheet(onDismissRequest = { showNotificationsSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notifications", style = MaterialTheme.typography.titleLarge)
                    if (notifications.isNotEmpty()) {
                        TextButton(onClick = { viewModel.markAllNotificationsRead() }) {
                            Text("Mark all read")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (notifications.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No notifications yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(notifications) { n ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (n.isRead) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(n.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(n.body, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ShopAndRunnerList(
    shops: List<CampusShop>,
    runs: List<RunDto>,
    myRun: RunDto?,
    savedStoreNames: Set<String>,
    onToggleSave: (CampusShop) -> Unit,
    onSelectShop: (CampusShop) -> Unit,
    onSelectRun: (RunDto) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (runs.isNotEmpty()) {
            item {
                Text(
                    text = "Active Runners Nearby",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(runs) { run ->
                val isMyRun = myRun?.id == run.id || myRun?.runnerId == run.runnerId
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isMyRun) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(run.runnerName ?: "Runner", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                "At ${run.storeName} · ${CampusLocationConfig.formatDistance(run.distanceMeters)}".trimEnd(' ', '·'),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!isMyRun) {
                            Button(
                                onClick = { onSelectRun(run) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Request", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text("Your Run", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Nearby Campus Shops",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (shops.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                    Text("No shops match your search.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(shops) { shop ->
                val isSaved = savedStoreNames.contains(shop.name)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(shop.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "${shop.category} · ${CampusLocationConfig.formatDistance(shop.distanceMeters)}".trimEnd(' ', '·'),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onToggleSave(shop) }) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "Save shop",
                                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { onSelectShop(shop) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Buy For Me", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StartRunSheet(
    shops: List<CampusShop>,
    onDismiss: () -> Unit,
    onStart: (String, Double, Double) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredStores = shops.filter {
        it.name.contains(searchQuery, ignoreCase = true) || it.category.contains(searchQuery, ignoreCase = true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Your Current Shop") },
        text = {
            Column {
                Text(
                    "Choose the campus shop you're at to go online as a runner:",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search shop or block...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredStores) { shop ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onStart(shop.name, shop.lat, shop.lng) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(shop.name, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                    Text(shop.category, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// ---------------------------------------------------------------------------
// OsmMapView — MapLibre Native Android rendering OpenStreetMap tiles
// No API key, no billing. Markers drawn as coloured circles via Canvas.
// ---------------------------------------------------------------------------
@Composable
private fun OsmMapView(
    shops: List<CampusShop>,
    runs: List<RunDto>,
    myRun: RunDto?,
    centerLat: Double,
    centerLng: Double,
    onShopClick: (CampusShop) -> Unit,
    onRunnerClick: (RunDto) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Initialise MapLibre once per process (idempotent)
    MapLibre.getInstance(context)

    // Raster tile URL — OSM standard tiles (free, no key)
    val osmStyleJson = remember {
        """
        {
          "version": 8,
          "sources": {
            "osm": {
              "type": "raster",
              "tiles": ["https://tile.openstreetmap.org/{z}/{x}/{y}.png"],
              "tileSize": 256,
              "attribution": "© OpenStreetMap contributors"
            }
          },
          "layers": [{
            "id": "osm",
            "type": "raster",
            "source": "osm"
          }]
        }
        """.trimIndent()
    }

    // Track latest shops/runs in refs so the AndroidView lambda can read them
    // without being recreated (avoids MapView re-init on recomposition)
    val shopsRef = rememberUpdatedState(shops)
    val runsRef = rememberUpdatedState(runs)
    val myRunRef = rememberUpdatedState(myRun)
    val onShopClickRef = rememberUpdatedState(onShopClick)
    val onRunnerClickRef = rememberUpdatedState(onRunnerClick)

    fun buildFeatureCollection(
        currentShops: List<CampusShop>,
        currentRuns: List<RunDto>,
        currentMyRun: RunDto?
    ): FeatureCollection {
        val features = mutableListOf<Feature>()
        currentShops.forEach { shop ->
            features.add(
                Feature.fromGeometry(Point.fromLngLat(shop.lng, shop.lat)).apply {
                    addStringProperty("kind", "shop")
                    addStringProperty("icon", "shop-pin")
                    addStringProperty("label", shop.name)
                    addStringProperty("key", shop.name)
                }
            )
        }
        currentRuns.forEach { run ->
            val isMine = currentMyRun?.id == run.id || currentMyRun?.runnerId == run.runnerId
            features.add(
                Feature.fromGeometry(Point.fromLngLat(run.lng, run.lat)).apply {
                    addStringProperty("kind", "run")
                    addStringProperty("icon", if (isMine) "myrun-pin" else "runner-pin")
                    addStringProperty("label", run.runnerName ?: "Runner")
                    addStringProperty("key", run.id)
                }
            )
        }
        return FeatureCollection.fromFeatures(features)
    }

    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            MapView(ctx).also { mapView ->
                mapView.onCreate(null)
                mapView.getMapAsync { map: MapLibreMap ->
                    mapRef = map
                    // Load OSM style
                    map.setStyle(Style.Builder().fromJson(osmStyleJson)) { style ->
                        // Create marker bitmaps
                        style.addImage("shop-pin", makeDotBitmap(0xFFE05624.toInt()))   // brand orange = shop
                        style.addImage("runner-pin", makeDotBitmap(0xFF4CAF50.toInt())) // green = runner
                        style.addImage("myrun-pin", makeDotBitmap(0xFF2196F3.toInt()))  // blue = my run

                        val source = GeoJsonSource(
                            "campus-markers-source",
                            buildFeatureCollection(shopsRef.value, runsRef.value, myRunRef.value)
                        )
                        style.addSource(source)

                        val symbolLayer = SymbolLayer("campus-markers-layer", "campus-markers-source")
                            .withProperties(
                                PropertyFactory.iconImage(Expression.get("icon")),
                                PropertyFactory.iconSize(1.0f),
                                PropertyFactory.iconAllowOverlap(true),
                                PropertyFactory.iconIgnorePlacement(true),
                                PropertyFactory.textField(Expression.get("label")),
                                PropertyFactory.textSize(11f),
                                PropertyFactory.textOffset(arrayOf(0f, 1.5f)),
                                PropertyFactory.textColor(0xFF1F2937.toInt()),
                                PropertyFactory.textHaloColor(0xFFFFFFFF.toInt()),
                                PropertyFactory.textHaloWidth(1.5f),
                                PropertyFactory.textOptional(true)
                            )
                        style.addLayer(symbolLayer)

                        // Handle marker taps via MapLibre feature query
                        map.addOnMapClickListener { latLng ->
                            val screenPoint = map.projection.toScreenLocation(latLng)
                            val hitFeatures = map.queryRenderedFeatures(screenPoint, "campus-markers-layer")
                            val hit = hitFeatures.firstOrNull() ?: return@addOnMapClickListener false
                            val kind = hit.getStringProperty("kind") ?: return@addOnMapClickListener false
                            val key = hit.getStringProperty("key") ?: return@addOnMapClickListener false
                            when (kind) {
                                "shop" -> shopsRef.value.find { it.name == key }?.let { onShopClickRef.value(it) }
                                "run" -> runsRef.value.find { it.id == key }?.let { onRunnerClickRef.value(it) }
                            }
                            true
                        }
                    }

                    // Centre camera on LPU campus
                    map.cameraPosition = MapLibreCameraPosition.Builder()
                        .target(MapLibreLatLng(centerLat, centerLng))
                        .zoom(15.5)
                        .build()
                }
                mapView.onStart()
                mapView.onResume()
            }
        },
        update = { _ ->
            mapRef?.getStyle { style ->
                val src = style.getSourceAs<GeoJsonSource>("campus-markers-source")
                src?.setGeoJson(buildFeatureCollection(shops, runs, myRun))
            }
        },
        onReset = { mapView ->
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    )
}

/** Draw a filled circle bitmap for use as a MapLibre marker icon */
private fun makeDotBitmap(colorInt: Int, sizePx: Int = 48): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorInt }
    val r = sizePx / 2f
    canvas.drawCircle(r, r, r - 2, paint)
    // white border
    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    canvas.drawCircle(r, r, r - 3, border)
    return bmp
}
