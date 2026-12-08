package com.InfiniteStack.campusrunner.ui.home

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.InfiniteStack.campusrunner.data.CampusShops
import com.InfiniteStack.campusrunner.data.TokenStore
import com.InfiniteStack.campusrunner.data.remote.SocketManager
import com.InfiniteStack.campusrunner.data.repository.NotificationRepository
import com.InfiniteStack.campusrunner.data.repository.RequestRepository
import com.InfiniteStack.campusrunner.data.repository.RunRepository
import com.InfiniteStack.campusrunner.data.repository.StoreRepository
import com.InfiniteStack.campusrunner.location.LocationProvider
import com.InfiniteStack.campusrunner.location.RunnerLocationService
import com.InfiniteStack.campusrunner.ui.components.*
import com.InfiniteStack.campusrunner.ui.requests.RequestDetailScreen
import com.InfiniteStack.campusrunner.ui.theme.*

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
    val context = LocalContext.current
    val viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(
            runRepository,
            requestRepository,
            storeRepository,
            notificationRepository,
            locationClient,
            tokenStore,
            socketManager,
            context.applicationContext
        )
    )
    val state by viewModel.uiState.collectAsState()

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

    // Refresh location & GPS state whenever screen comes back into focus (e.g. from Settings)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshData()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .neoDotBackground()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            HomeHeader(
                firstName = state.firstName,
                locationStatus = state.locationStatus,
                hasRealLocation = state.hasRealLocation,
                showMapView = state.showMapView,
                unreadCount = state.unreadNotifications,
                activeRunnersCount = state.filteredRuns.size,
                onToggleMapView = { viewModel.toggleMapView() },
                onOpenNotifications = { viewModel.setShowNotificationsSheet(true) },
                onOpenLiveRunners = { viewModel.setShowLiveRunnersSheet(true) }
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

            Spacer(modifier = Modifier.height(14.dp))

            HomeSearchAndCategories(
                searchQuery = state.searchQuery,
                categories = state.categories,
                selectedCategory = state.selectedCategory,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onCategorySelected = viewModel::onCategorySelected
            )

            Spacer(modifier = Modifier.height(14.dp))

            when {
                state.isLoading && state.shops.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = NeoDarkNavy)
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

    if (state.showLiveRunnersSheet) {
        LiveRunnersSheet(
            runs = state.runs,
            myRun = state.myRun,
            onDismiss = { viewModel.setShowLiveRunnersSheet(false) },
            onSelectRunner = { run ->
                viewModel.setShowLiveRunnersSheet(false)
                viewModel.openBuyForMeForRun(run)
            }
        )
    }
}
