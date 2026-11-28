package com.example.campusrunner.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @POST("auth/signup")
    suspend fun signup(@Body request: SignupRequest): Response<AuthResponse>

    @POST("auth/login")
    suspend fun login(@Body request: CustomLoginRequest): Response<AuthResponse>

    @POST("auth/google")
    suspend fun googleLogin(@Body request: GoogleLoginRequest): Response<AuthResponse>

    @POST("auth/dev")
    suspend fun devLogin(@Body request: DevLoginRequest): Response<AuthResponse>

    @GET("users/me")
    suspend fun getProfile(): Response<UserDto>

    @PATCH("users/me")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): Response<UserDto>

    @PATCH("users/me")
    suspend fun updatePhone(@Body request: UpdatePhoneRequest): Response<Unit>

    @GET("stores")
    suspend fun getStores(
        @Query("lat") lat: Double? = null,
        @Query("lng") lng: Double? = null,
        @Query("search") search: String? = null,
        @Query("category") category: String? = null
    ): Response<List<StoreDto>>

    @GET("runs")
    suspend fun getNearbyRuns(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("search") search: String? = null
    ): Response<List<RunDto>>

    @GET("runs/mine")
    suspend fun getMyActiveRun(): Response<RunDto?>

    @GET("runs/history")
    suspend fun getRunHistory(): Response<RunHistoryResponse>

    @POST("runs")
    suspend fun createRun(@Body request: CreateRunRequest): Response<RunDto>

    @PATCH("runs/{id}/location")
    suspend fun updateRunLocation(
        @Path("id") id: String,
        @Body request: UpdateLocationRequest
    ): Response<Unit>

    @POST("runs/{id}/end")
    suspend fun endRun(@Path("id") id: String): Response<Unit>

    @POST("runs/offline")
    suspend fun goOffline(): Response<Unit>

    @POST("requests")
    suspend fun createRequest(@Body request: CreateRequestRequest): Response<RequestDto>

    @GET("requests/incoming")
    suspend fun getIncomingRequests(): Response<List<RequestDto>>

    @GET("requests/mine")
    suspend fun getMyRequests(): Response<List<RequestDto>>

    @GET("requests/{id}")
    suspend fun getRequestById(@Path("id") id: String): Response<RequestDto>

    @POST("requests/{id}/accept")
    suspend fun acceptRequest(@Path("id") id: String): Response<RequestDto>

    @POST("requests/{id}/reject")
    suspend fun rejectRequest(@Path("id") id: String): Response<Unit>

    @POST("requests/{id}/payment")
    suspend fun submitOrConfirmPayment(
        @Path("id") id: String,
        @Body request: PaymentActionRequest
    ): Response<RequestDto>

    @PATCH("requests/{id}")
    suspend fun updateRequestStatus(
        @Path("id") id: String,
        @Body request: UpdateStatusRequest
    ): Response<RequestDto>

    @GET("notifications")
    suspend fun getNotifications(): Response<NotificationsResponse>

    @PATCH("notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: String): Response<Unit>

    @POST("notifications/read-all")
    suspend fun markAllNotificationsRead(): Response<Unit>
}
