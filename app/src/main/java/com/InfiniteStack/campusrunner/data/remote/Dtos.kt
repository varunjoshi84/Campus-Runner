package com.InfiniteStack.campusrunner.data.remote

data class GoogleLoginRequest(val idToken: String)
data class SignupRequest(val name: String, val email: String, val password: String, val phone: String? = null)
data class CustomLoginRequest(val email: String, val password: String)

data class UserDto(
    val id: String,
    val name: String,
    val email: String,
    val phone: String?
)

data class AuthResponse(
    val token: String,
    val user: UserDto
)

data class StoreDto(
    val id: Int,
    val name: String,
    val category: String?,
    val lat: Double?,
    val lng: Double?,
    val placeId: String? = null,
    val address: String? = null,
    val distanceMeters: Int? = null
)

data class RunDto(
    val id: String,
    val runnerId: String?,
    val storeName: String,
    val lat: Double,
    val lng: Double,
    val expiresAt: String,
    val runnerName: String?,
    val isAvailable: Boolean = true,
    val lastSeenAt: String? = null,
    val distanceMeters: Int? = null
)

data class CreateRunRequest(
    val storeName: String,
    val lat: Double,
    val lng: Double
)

data class UpdateLocationRequest(
    val lat: Double,
    val lng: Double,
    val storeName: String? = null
)

data class RunHistoryResponse(
    val completedDeliveries: Int = 0,
    val totalEarnings: Int = 0,
    val runs: List<RunDto> = emptyList()
)

data class BuyForMeItemDto(
    val name: String,
    val quantity: Int = 1,
    val estimatedPrice: Int = 0
)

data class RequestDto(
    val id: String,
    val runId: String = "",
    val requesterId: String? = null,
    val runnerId: String? = null,
    val item: String,
    val items: List<BuyForMeItemDto> = emptyList(),
    val tip: Int,
    val estimatedCost: Int = 0,
    val actualCost: Int? = null,
    val status: String,
    val createdAt: String,
    val storeName: String? = null,
    val shopLat: Double? = null,
    val shopLng: Double? = null,
    val deliveryLocation: String? = null,
    val deliveryInstructions: String? = null,
    val paymentMethod: String = "UPI",
    val paymentStatus: String = "PENDING",
    val paymentRef: String? = null,
    val acceptedAt: String? = null,
    val shoppingAt: String? = null,
    val purchasedAt: String? = null,
    val onTheWayAt: String? = null,
    val deliveredAt: String? = null,
    val cancelledAt: String? = null,
    val expiresAt: String? = null,
    val requesterName: String? = null,
    val requesterPhone: String? = null,
    val runnerName: String? = null,
    val runnerPhone: String? = null,
    val distanceMeters: Int? = null
)

data class CreateRequestRequest(
    val runId: String? = null,
    val shopName: String? = null,
    val shopLat: Double? = null,
    val shopLng: Double? = null,
    val items: List<BuyForMeItemDto> = emptyList(),
    val item: String? = null,
    val tip: Int,
    val estimatedCost: Int? = null,
    val deliveryLocation: String? = null,
    val deliveryInstructions: String? = null,
    val paymentMethod: String = "UPI"
)

data class UpdateStatusRequest(
    val status: String,
    val actualCost: Int? = null
)

data class PaymentActionRequest(
    val paymentMethod: String? = null,
    val paymentRef: String? = null,
    val confirmPayment: Boolean = false
)

data class UpdateProfileRequest(
    val name: String? = null,
    val phone: String? = null
)

data class NotificationDto(
    val id: String,
    val title: String,
    val body: String,
    val type: String,
    val referenceId: String? = null,
    val isRead: Boolean = false,
    val createdAt: String
)

data class NotificationsResponse(
    val unreadCount: Int = 0,
    val notifications: List<NotificationDto> = emptyList()
)

data class ChatMessageDto(
    val id: String = "",
    val requestId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
