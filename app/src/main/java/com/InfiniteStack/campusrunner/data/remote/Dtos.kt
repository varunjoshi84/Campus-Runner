package com.InfiniteStack.campusrunner.data.remote

import androidx.annotation.Keep

@Keep
data class GoogleLoginRequest(val idToken: String)

@Keep
data class SignupRequest(val name: String, val email: String, val password: String, val phone: String? = null)

@Keep
data class CustomLoginRequest(val email: String, val password: String)

@Keep
data class UserDto(
    val id: String,
    val name: String,
    val email: String,
    val phone: String?
)

@Keep
data class AuthResponse(
    val token: String,
    val user: UserDto
)

@Keep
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

@Keep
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

@Keep
data class CreateRunRequest(
    val storeName: String,
    val lat: Double,
    val lng: Double
)

@Keep
data class UpdateLocationRequest(
    val lat: Double,
    val lng: Double,
    val storeName: String? = null
)

@Keep
data class RunHistoryResponse(
    val completedDeliveries: Int = 0,
    val totalEarnings: Int = 0,
    val runs: List<RunDto> = emptyList()
)

@Keep
data class BuyForMeItemDto(
    val name: String,
    val quantity: Int = 1,
    val estimatedPrice: Int = 0
)

@Keep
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

@Keep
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

@Keep
data class UpdateStatusRequest(
    val status: String,
    val actualCost: Int? = null
)

@Keep
data class PaymentActionRequest(
    val paymentMethod: String? = null,
    val paymentRef: String? = null,
    val confirmPayment: Boolean = false
)

@Keep
data class UpdateProfileRequest(
    val name: String? = null,
    val phone: String? = null
)

@Keep
data class NotificationDto(
    val id: String,
    val title: String,
    val body: String,
    val type: String,
    val referenceId: String? = null,
    val isRead: Boolean = false,
    val createdAt: String
)

@Keep
data class NotificationsResponse(
    val unreadCount: Int = 0,
    val notifications: List<NotificationDto> = emptyList()
)

@Keep
data class ChatMessageDto(
    val id: String = "",
    val requestId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
