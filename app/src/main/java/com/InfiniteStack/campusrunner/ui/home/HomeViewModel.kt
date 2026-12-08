package com.InfiniteStack.campusrunner.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.InfiniteStack.campusrunner.data.CampusLocationConfig
import com.InfiniteStack.campusrunner.data.CampusShop
import com.InfiniteStack.campusrunner.data.TokenStore
import com.InfiniteStack.campusrunner.data.remote.CreateRequestRequest
import com.InfiniteStack.campusrunner.data.remote.RealtimeEvent
import com.InfiniteStack.campusrunner.data.remote.RunDto
import com.InfiniteStack.campusrunner.data.remote.SocketManager
import com.InfiniteStack.campusrunner.data.repository.NotificationRepository
import com.InfiniteStack.campusrunner.data.repository.RequestRepository
import com.InfiniteStack.campusrunner.data.repository.RunRepository
import com.InfiniteStack.campusrunner.data.repository.StoreRepository
import com.InfiniteStack.campusrunner.location.LocationProvider
import com.InfiniteStack.campusrunner.location.LocationResult
import com.InfiniteStack.campusrunner.notification.NotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class HomeViewModel(
    private val runRepository: RunRepository,
    private val requestRepository: RequestRepository,
    private val storeRepository: StoreRepository,
    private val notificationRepository: NotificationRepository,
    private val locationClient: LocationProvider,
    private val tokenStore: TokenStore,
    private val socketManager: SocketManager? = null,
    private val appContext: Context? = null
) : ViewModel() {

    private var lastNotifiedId: String? = null

    private val _uiState = MutableStateFlow(
        HomeUiState(
            firstName = resolveFirstName(tokenStore.userName),
            savedStoreNames = tokenStore.savedStoreNames
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        refreshData()
        observeRealtimeEvents()
        startPeriodicSync()
    }

    private fun startPeriodicSync() {
        viewModelScope.launch {
            while (isActive) {
                delay(15_000)
                refreshRunsAndNotifications()
            }
        }
    }

    private fun refreshRunsAndNotifications() {
        viewModelScope.launch {
            val lat = _uiState.value.currentLat
            val lng = _uiState.value.currentLng
            val runs = runRepository.getNearbyRuns(lat, lng)
            val myRun = runRepository.getMyActiveRun()
            val notifResp = notificationRepository.getNotifications()
            checkAndPostPushNotification(notifResp.notifications)
            _uiState.update { current ->
                current.copy(
                    runs = runs,
                    filteredRuns = filterRuns(runs, current.shops, current.selectedCategory, current.searchQuery),
                    myRun = myRun,
                    unreadNotifications = notifResp.unreadCount,
                    notifications = notifResp.notifications
                )
            }
        }
    }

    private fun observeRealtimeEvents() {
        viewModelScope.launch {
            socketManager?.events?.collect { event ->
                when (event) {
                    is RealtimeEvent.RunnerAvailabilityChanged,
                    is RealtimeEvent.NotificationReceived,
                    is RealtimeEvent.Reconnected -> refreshData()
                    else -> Unit
                }
            }
        }
    }

    fun refreshData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val loc = locationClient.getCurrentLocation()
            val (lat, lng, hasReal, needsPerm, gpsOff, locStatus) = when (loc) {
                is LocationResult.Success -> LocationSnapshot(
                    lat = loc.lat,
                    lng = loc.lng,
                    hasReal = true,
                    needsPerm = false,
                    gpsOff = false,
                    status = CampusLocationConfig.LPU_CAMPUS_NAME
                )
                is LocationResult.PermissionDenied -> LocationSnapshot(
                    lat = _uiState.value.currentLat,
                    lng = _uiState.value.currentLng,
                    hasReal = false,
                    needsPerm = true,
                    gpsOff = false,
                    status = "Location permission needed (showing LPU campus)"
                )
                is LocationResult.GpsDisabled -> LocationSnapshot(
                    lat = _uiState.value.currentLat,
                    lng = _uiState.value.currentLng,
                    hasReal = false,
                    needsPerm = false,
                    gpsOff = true,
                    status = "GPS disabled (showing LPU campus)"
                )
                is LocationResult.Error -> LocationSnapshot(
                    lat = _uiState.value.currentLat,
                    lng = _uiState.value.currentLng,
                    hasReal = false,
                    needsPerm = false,
                    gpsOff = false,
                    status = "Using LPU campus area"
                )
            }

            val runs = runRepository.getNearbyRuns(lat, lng)
            val shops = storeRepository.getStores(lat, lng)
            val myRun = runRepository.getMyActiveRun()
            val notifResp = notificationRepository.getNotifications()
            checkAndPostPushNotification(notifResp.notifications)

            _uiState.update { current ->
                current.copy(
                    firstName = resolveFirstName(tokenStore.userName),
                    savedStoreNames = tokenStore.savedStoreNames,
                    currentLat = lat,
                    currentLng = lng,
                    hasRealLocation = hasReal,
                    needsLocationPermission = needsPerm,
                    gpsDisabled = gpsOff,
                    locationStatus = locStatus,
                    runs = runs,
                    shops = shops,
                    filteredRuns = filterRuns(runs, shops, current.selectedCategory, current.searchQuery),
                    filteredShops = filterShops(shops, current.selectedCategory, current.searchQuery),
                    myRun = myRun,
                    unreadNotifications = notifResp.unreadCount,
                    notifications = notifResp.notifications,
                    isLoading = false
                )
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { current ->
            current.copy(
                searchQuery = query,
                filteredShops = filterShops(current.shops, current.selectedCategory, query),
                filteredRuns = filterRuns(current.runs, current.shops, current.selectedCategory, query)
            )
        }
    }

    fun onCategorySelected(category: String) {
        _uiState.update { current ->
            current.copy(
                selectedCategory = category,
                filteredShops = filterShops(current.shops, category, current.searchQuery),
                filteredRuns = filterRuns(current.runs, current.shops, category, current.searchQuery)
            )
        }
    }

    fun toggleMapView() {
        _uiState.update { it.copy(showMapView = !it.showMapView) }
    }

    fun toggleSavedStore(shop: CampusShop) {
        val updated = tokenStore.toggleSavedStore(shop.name)
        _uiState.update { it.copy(savedStoreNames = updated) }
    }

    fun setShowStartRunSheet(show: Boolean) {
        _uiState.update { it.copy(showStartRunSheet = show) }
    }

    fun setShowNotificationsSheet(show: Boolean) {
        _uiState.update { it.copy(showNotificationsSheet = show) }
    }

    fun setShowLiveRunnersSheet(show: Boolean) {
        _uiState.update { it.copy(showLiveRunnersSheet = show) }
    }

    fun inspectShop(shop: CampusShop?) {
        _uiState.update { it.copy(inspectedShop = shop) }
    }

    fun inspectRun(run: RunDto?) {
        _uiState.update { it.copy(inspectedRun = run) }
    }

    fun openBuyForMeForShop(shop: CampusShop) {
        _uiState.update {
            it.copy(
                inspectedShop = null,
                selectedShopForRequest = shop,
                selectedRunForRequest = null
            )
        }
    }

    fun openBuyForMeForRun(run: RunDto) {
        _uiState.update {
            it.copy(
                inspectedRun = null,
                selectedRunForRequest = run,
                selectedShopForRequest = null
            )
        }
    }

    fun dismissBuyForMe() {
        _uiState.update {
            it.copy(
                actionError = null,
                selectedShopForRequest = null,
                selectedRunForRequest = null
            )
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            notificationRepository.markAllRead()
            _uiState.update { current ->
                current.copy(
                    unreadNotifications = 0,
                    notifications = current.notifications.map { it.copy(isRead = true) }
                )
            }
        }
    }

    fun dismissActionError() {
        _uiState.update { it.copy(actionError = null) }
    }

    fun startRun(storeName: String, lat: Double, lng: Double, onSuccess: (RunDto) -> Unit = {}) {
        if (_uiState.value.isStartingRun) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionError = null, isStartingRun = true) }
            val res = runRepository.createRun(storeName, lat, lng)
            if (res.isSuccess) {
                val created = res.getOrNull()!!
                _uiState.update { it.copy(myRun = created, showStartRunSheet = false, isStartingRun = false) }
                socketManager?.setRunnerSubscribed(true)
                refreshData()
                onSuccess(created)
            } else {
                _uiState.update {
                    it.copy(
                        isStartingRun = false,
                        actionError = res.exceptionOrNull()?.message ?: "Could not start Runner Mode"
                    )
                }
            }
        }
    }

    fun endRun(runId: String, onEnded: () -> Unit = {}) {
        viewModelScope.launch {
            val res = runRepository.endRun(runId)
            if (res.isSuccess) {
                _uiState.update { it.copy(myRun = null) }
                socketManager?.setRunnerSubscribed(false)
                refreshData()
                onEnded()
            } else {
                _uiState.update {
                    it.copy(actionError = res.exceptionOrNull()?.message ?: "Failed to stop Runner Mode")
                }
            }
        }
    }

    fun submitBuyForMeRequest(request: CreateRequestRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingRequest = true, actionError = null) }
            val res = requestRepository.createBuyForMeRequest(request)
            _uiState.update { it.copy(isSubmittingRequest = false) }
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(selectedShopForRequest = null, selectedRunForRequest = null)
                }
                onSuccess()
            } else {
                _uiState.update {
                    it.copy(actionError = res.exceptionOrNull()?.message ?: "Failed to submit request")
                }
            }
        }
    }

    private fun resolveFirstName(fullName: String?): String =
        (fullName ?: "Student").trim().split(" ").firstOrNull().orEmpty().ifBlank { "Student" }

    private fun filterShops(
        shops: List<CampusShop>,
        category: String,
        query: String
    ): List<CampusShop> = shops.filter { shop ->
        val matchesCategory = category == "All" || shop.category.equals(category, ignoreCase = true)
        val matchesSearch = query.isBlank() ||
            shop.name.contains(query, ignoreCase = true) ||
            shop.category.contains(query, ignoreCase = true)
        matchesCategory && matchesSearch
    }

    private fun filterRuns(
        runs: List<RunDto>,
        shops: List<CampusShop>,
        category: String,
        query: String
    ): List<RunDto> {
        val categoryStores = if (category == "All") {
            null
        } else {
            shops.filter { it.category.equals(category, ignoreCase = true) }
                .map { it.name.trim().lowercase() }
                .toSet()
        }
        return runs.filter { run ->
            val matchesCategory = categoryStores == null ||
                categoryStores.contains(run.storeName.trim().lowercase()) ||
                run.storeName.contains(category, ignoreCase = true)
            val matchesSearch = query.isBlank() ||
                run.storeName.contains(query, ignoreCase = true) ||
                (run.runnerName?.contains(query, ignoreCase = true) == true)
            matchesCategory && matchesSearch
        }
    }

    private fun checkAndPostPushNotification(notifications: List<com.InfiniteStack.campusrunner.data.remote.NotificationDto>) {
        val latestUnread = notifications.firstOrNull { !it.isRead }
        if (latestUnread != null && latestUnread.id != lastNotifiedId && appContext != null) {
            lastNotifiedId = latestUnread.id
            NotificationHelper.showPushNotification(
                appContext,
                tokenStore,
                latestUnread.title,
                latestUnread.body
            )
        }
    }

    private data class LocationSnapshot(
        val lat: Double,
        val lng: Double,
        val hasReal: Boolean,
        val needsPerm: Boolean,
        val gpsOff: Boolean,
        val status: String
    )

    class Factory(
        private val runRepository: RunRepository,
        private val requestRepository: RequestRepository,
        private val storeRepository: StoreRepository,
        private val notificationRepository: NotificationRepository,
        private val locationClient: LocationProvider,
        private val tokenStore: TokenStore,
        private val socketManager: SocketManager,
        private val appContext: Context? = null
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
                    socketManager,
                    appContext
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
