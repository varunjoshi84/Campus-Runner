package com.InfiniteStack.campusrunner.ui.home

import com.InfiniteStack.campusrunner.data.CampusLocationConfig
import com.InfiniteStack.campusrunner.data.CampusShop
import com.InfiniteStack.campusrunner.data.remote.NotificationDto
import com.InfiniteStack.campusrunner.data.remote.RunDto

data class HomeUiState(
    val firstName: String = "Student",
    val runs: List<RunDto> = emptyList(),
    val shops: List<CampusShop> = emptyList(),
    val filteredRuns: List<RunDto> = emptyList(),
    val filteredShops: List<CampusShop> = emptyList(),
    val myRun: RunDto? = null,
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val categories: List<String> = DEFAULT_CATEGORIES,
    val showMapView: Boolean = false,
    val savedStoreNames: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val locationStatus: String = "Locating...",
    val needsLocationPermission: Boolean = false,
    val gpsDisabled: Boolean = false,
    val hasRealLocation: Boolean = false,
    val currentLat: Double = CampusLocationConfig.LPU_LAT,
    val currentLng: Double = CampusLocationConfig.LPU_LNG,
    val unreadNotifications: Int = 0,
    val notifications: List<NotificationDto> = emptyList(),
    val actionError: String? = null,
    val isSubmittingRequest: Boolean = false,
    val isStartingRun: Boolean = false,
    val showStartRunSheet: Boolean = false,
    val showNotificationsSheet: Boolean = false,
    val showLiveRunnersSheet: Boolean = false,
    val inspectedShop: CampusShop? = null,
    val inspectedRun: RunDto? = null,
    val selectedShopForRequest: CampusShop? = null,
    val selectedRunForRequest: RunDto? = null
) {
    companion object {
        val DEFAULT_CATEGORIES = listOf(
            "All",
            "UniMall",
            "Canteen",
            "Tuck Shop",
            "Food Court",
            "Pharmacy",
            "Stationery"
        )
    }
}
