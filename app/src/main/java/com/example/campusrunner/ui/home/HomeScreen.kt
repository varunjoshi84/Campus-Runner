package com.example.campusrunner.ui.home

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campusrunner.data.CampusShops
import com.example.campusrunner.data.TokenStore
import com.example.campusrunner.data.remote.SocketManager
import com.example.campusrunner.data.repository.NotificationRepository
import com.example.campusrunner.data.repository.RequestRepository
import com.example.campusrunner.data.repository.RunRepository
import com.example.campusrunner.data.repository.StoreRepository
import com.example.campusrunner.location.LocationProvider
import com.example.campusrunner.location.RunnerLocationService
import com.example.campusrunner.ui.components.ErrorBanner
import com.example.campusrunner.ui.requests.RequestDetailScreen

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
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshData()
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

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
    LaunchedEffect(state.myRun?.id) {
        val active = state.myRun
        if (active != null && locationClient.hasLocationPermission()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            RunnerLocationService.start(context, active.id)
        } else if (active == null) {
            RunnerLocationService.stop(context)
        }
    }

    // Full-screen Buy For Me flow
    if (state.selectedShopForRequest != null || state.selectedRunForRequest != null) {
        RequestDetailScreen(
            shop = state.selectedShopForRequest,
            run = state.selectedRunForRequest,
            isSubmitting = state.isSubmittingRequest,
            errorMessage = state.actionError,
            onDismiss = { viewModel.dismissBuyForMe() },
            onSubmit = { payload ->
                viewModel.submitBuyForMeRequest(payload, onSuccess = onOrderCreated)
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

            HomeHeader(
                firstName = state.firstName,
                locationStatus = state.locationStatus,
                hasRealLocation = state.hasRealLocation,
                showMapView = state.showMapView,
                unreadCount = state.unreadNotifications,
                onToggleMapView = { viewModel.toggleMapView() },
                onOpenNotifications = { viewModel.setShowNotificationsSheet(true) }
            )

            if (!state.actionError.isNullOrBlank() && state.selectedShopForRequest == null && state.selectedRunForRequest == null) {
                Spacer(modifier = Modifier.height(8.dp))
                ErrorBanner(
                    message = state.actionError!!,
                    onDismiss = viewModel::dismissActionError
                )
            }

            if (state.needsLocationPermission || state.gpsDisabled) {
                Spacer(modifier = Modifier.height(8.dp))
                LocationWarningBanner(
                    needsPermission = state.needsLocationPermission,
                    onActionClick = {
                        if (state.needsLocationPermission) {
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
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            HomeSearchAndCategories(
                searchQuery = state.searchQuery,
                categories = state.categories,
                selectedCategory = state.selectedCategory,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onCategorySelected = viewModel::onCategorySelected
            )

            Spacer(modifier = Modifier.height(12.dp))

            RunnerModeCard(
                myRun = state.myRun,
                onGoOnline = {
                    if (!locationClient.hasLocationPermission()) {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    } else {
                        viewModel.setShowStartRunSheet(true)
                    }
                },
                onGoOffline = { runId ->
                    viewModel.endRun(runId) {
                        RunnerLocationService.stop(context)
                    }
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${state.filteredShops.size} Shops · ${state.filteredRuns.size} Active Runners",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (state.showMapView) "List View" else "Map View",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { viewModel.toggleMapView() }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            when {
                state.isLoading && state.shops.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                state.showMapView -> {
                    OsmMapView(
                        shops = state.filteredShops,
                        runs = state.filteredRuns,
                        myRun = state.myRun,
                        centerLat = state.currentLat,
                        centerLng = state.currentLng,
                        onShopClick = { viewModel.inspectShop(it) },
                        onRunnerClick = { run ->
                            if (state.myRun?.id != run.id) viewModel.inspectRun(run)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                else -> {
                    ShopAndRunnerList(
                        shops = state.filteredShops,
                        runs = state.filteredRuns,
                        myRun = state.myRun,
                        savedStoreNames = state.savedStoreNames,
                        onToggleSave = viewModel::toggleSavedStore,
                        onInspectShop = viewModel::inspectShop,
                        onSelectShop = viewModel::openBuyForMeForShop,
                        onSelectRun = viewModel::openBuyForMeForRun,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (state.showStartRunSheet) {
        StartRunSheet(
            shops = state.shops.ifEmpty { CampusShops.list },
            errorMessage = state.actionError,
            isStarting = state.isStartingRun,
            onDismiss = {
                viewModel.setShowStartRunSheet(false)
                viewModel.dismissActionError()
            },
            onStart = { storeName, lat, lng ->
                viewModel.startRun(storeName, lat, lng) { created ->
                    if (locationClient.hasLocationPermission()) {
                        RunnerLocationService.start(context, created.id)
                    }
                }
            }
        )
    }

    state.inspectedShop?.let { shop ->
        ShopDetailBottomSheet(
            shop = shop,
            runs = state.runs,
            myRun = state.myRun,
            onDismiss = { viewModel.inspectShop(null) },
            onSelectRunner = viewModel::openBuyForMeForRun,
            onBuyForMe = viewModel::openBuyForMeForShop
        )
    }

    state.inspectedRun?.let { run ->
        RunnerDetailBottomSheet(
            run = run,
            onDismiss = { viewModel.inspectRun(null) },
            onRequestFromRunner = viewModel::openBuyForMeForRun
        )
    }

    if (state.showNotificationsSheet) {
        NotificationsBottomSheet(
            notifications = state.notifications,
            onDismiss = { viewModel.setShowNotificationsSheet(false) },
            onMarkAllRead = viewModel::markAllNotificationsRead
        )
    }
}
