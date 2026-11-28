package com.example.campusrunner.data.repository

import com.example.campusrunner.data.CampusLocationConfig
import com.example.campusrunner.data.CampusShop
import com.example.campusrunner.data.CampusShops
import com.example.campusrunner.data.TokenStore
import com.example.campusrunner.data.local.AppDatabase
import com.example.campusrunner.data.local.RunEntity
import com.example.campusrunner.data.remote.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private fun parseError(errorBody: String?, fallback: String): String {
    return try {
        val msg = JSONObject(errorBody ?: "").optString("error", "")
        msg.ifBlank { fallback }
    } catch (_: Exception) {
        fallback
    }
}

class AuthRepository(
    private val apiService: ApiService,
    private val tokenStore: TokenStore
) {
    private fun persistAuth(body: AuthResponse) {
        tokenStore.token = body.token
        tokenStore.userId = body.user.id
        tokenStore.userName = body.user.name
        tokenStore.userEmail = body.user.email
        tokenStore.userPhone = body.user.phone
        tokenStore.userAvatarUrl = body.user.avatarUrl
    }

    suspend fun customSignup(name: String, email: String, password: String, phone: String?): Result<UserDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.signup(SignupRequest(name, email, password, phone))
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    persistAuth(body)
                    Result.success(body.user)
                } else {
                    Result.failure(Exception(parseError(response.errorBody()?.string(), "Sign up failed")))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun customLogin(email: String, password: String): Result<UserDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.login(CustomLoginRequest(email, password))
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    persistAuth(body)
                    Result.success(body.user)
                } else {
                    Result.failure(Exception(parseError(response.errorBody()?.string(), "Invalid email or password")))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun googleLogin(idToken: String): Result<UserDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.googleLogin(GoogleLoginRequest(idToken))
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    persistAuth(body)
                    Result.success(body.user)
                } else {
                    Result.failure(Exception(parseError(response.errorBody()?.string(), "Google login failed")))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun devLogin(email: String, name: String?): Result<UserDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.devLogin(DevLoginRequest(name, email))
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    persistAuth(body)
                    Result.success(body.user)
                } else {
                    Result.failure(Exception(parseError(response.errorBody()?.string(), "Dev login failed")))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun getProfile(): Result<UserDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getProfile()
                if (response.isSuccessful && response.body() != null) {
                    val user = response.body()!!
                    tokenStore.userId = user.id
                    tokenStore.userName = user.name
                    tokenStore.userEmail = user.email
                    tokenStore.userPhone = user.phone
                    tokenStore.userAvatarUrl = user.avatarUrl
                    Result.success(user)
                } else {
                    Result.failure(Exception("Failed to fetch profile"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun updateProfile(name: String?, phone: String?): Result<UserDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.updateProfile(UpdateProfileRequest(name, phone))
                if (response.isSuccessful && response.body() != null) {
                    val user = response.body()!!
                    tokenStore.userName = user.name
                    tokenStore.userPhone = user.phone
                    Result.success(user)
                } else {
                    Result.failure(Exception(parseError(response.errorBody()?.string(), "Failed to update profile")))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun updatePhone(phone: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.updatePhone(UpdatePhoneRequest(phone))
                if (response.isSuccessful) {
                    tokenStore.userPhone = phone
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Failed to update phone"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun logout() {
        tokenStore.clearSession()
    }

    val isLoggedIn: Boolean
        get() = !tokenStore.token.isNullOrBlank()
}

class StoreRepository(private val apiService: ApiService) {
    suspend fun getStores(lat: Double?, lng: Double?, search: String? = null, category: String? = null): List<CampusShop> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getStores(lat, lng, search?.ifBlank { null }, category?.takeIf { it != "All" })
                if (response.isSuccessful && response.body() != null) {
                    val remote = response.body()!!.map { dto ->
                        val shopLat = dto.lat ?: CampusLocationConfig.LPU_LAT
                        val shopLng = dto.lng ?: CampusLocationConfig.LPU_LNG
                        CampusShop(
                            id = dto.id,
                            name = dto.name,
                            category = dto.category ?: "Shop",
                            lat = shopLat,
                            lng = shopLng,
                            placeId = dto.placeId,
                            address = dto.address,
                            distanceMeters = dto.distanceMeters
                                ?: if (lat != null && lng != null) CampusLocationConfig.distanceMeters(lat, lng, shopLat, shopLng) else null
                        )
                    }
                    if (remote.isNotEmpty()) return@withContext deduplicateShops(remote)
                }
            } catch (_: Exception) {
                // Fallback to curated local LPU campus shops when offline
            }

            val fallback = CampusShops.list.map { shop ->
                shop.copy(
                    distanceMeters = if (lat != null && lng != null) {
                        CampusLocationConfig.distanceMeters(lat, lng, shop.lat, shop.lng)
                    } else null
                )
            }
            deduplicateShops(fallback)
                .filter { shop ->
                    val matchCat = category.isNullOrBlank() || category == "All" || shop.category.equals(category, ignoreCase = true)
                    val matchSearch = search.isNullOrBlank() || shop.name.contains(search, ignoreCase = true) || shop.category.contains(search, ignoreCase = true)
                    matchCat && matchSearch
                }
                .sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
        }

    private fun deduplicateShops(shops: List<CampusShop>): List<CampusShop> {
        val seenPlaceIds = mutableSetOf<String>()
        val seenKeys = mutableSetOf<String>()
        return shops.filter { s ->
            val pidOk = s.placeId.isNullOrBlank() || seenPlaceIds.add(s.placeId)
            val key = "${s.name.trim().lowercase()}_${"%.4f".format(s.lat)}_${"%.4f".format(s.lng)}"
            pidOk && seenKeys.add(key)
        }
    }
}

class RunRepository(
    private val apiService: ApiService,
    private val database: AppDatabase,
    private val tokenStore: TokenStore? = null
) {
    suspend fun getNearbyRuns(lat: Double, lng: Double, search: String? = null): List<RunDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getNearbyRuns(lat, lng, search?.ifBlank { null })
                if (response.isSuccessful && response.body() != null) {
                    val runs = response.body()!!
                    database.runDao().clearRuns()
                    database.runDao().insertRuns(runs.map {
                        RunEntity(it.id, it.runnerId, it.storeName, it.lat, it.lng, it.expiresAt, it.runnerName)
                    })
                    runs
                } else {
                    database.runDao().getAllRuns().map {
                        RunDto(it.id, it.runnerId, it.storeName, it.lat, it.lng, it.expiresAt, it.runnerName)
                    }
                }
            } catch (_: Exception) {
                database.runDao().getAllRuns().map {
                    RunDto(it.id, it.runnerId, it.storeName, it.lat, it.lng, it.expiresAt, it.runnerName)
                }
            }
        }

    suspend fun getMyActiveRun(): RunDto? =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getMyActiveRun()
                if (response.isSuccessful) {
                    val run = response.body()
                    tokenStore?.runnerRunId = run?.id
                    run
                } else null
            } catch (_: Exception) {
                null
            }
        }

    suspend fun getRunHistory(): Result<RunHistoryResponse> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getRunHistory()
                if (response.isSuccessful && response.body() != null) {
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception("Failed to fetch run history"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun createRun(storeName: String, lat: Double, lng: Double): Result<RunDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.createRun(CreateRunRequest(storeName, lat, lng))
                if (response.isSuccessful && response.body() != null) {
                    val run = response.body()!!
                    tokenStore?.runnerRunId = run.id
                    Result.success(run)
                } else {
                    Result.failure(Exception(parseError(response.errorBody()?.string(), "Failed to start run")))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun updateLocation(runId: String, lat: Double, lng: Double): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.updateRunLocation(runId, UpdateLocationRequest(lat, lng))
                if (response.isSuccessful) Result.success(Unit)
                else Result.failure(Exception("Failed to update location"))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun endRun(id: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.endRun(id)
                if (response.isSuccessful) {
                    tokenStore?.runnerRunId = null
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Failed to end run"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun goOffline(): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.goOffline()
                tokenStore?.runnerRunId = null
                if (response.isSuccessful) Result.success(Unit)
                else Result.failure(Exception("Failed to go offline"))
            } catch (e: Exception) {
                tokenStore?.runnerRunId = null
                Result.failure(e)
            }
        }
}

class RequestRepository(
    private val apiService: ApiService,
    private val database: AppDatabase
) {
    suspend fun createRequest(runId: String, item: String, tip: Int): Result<RequestDto> =
        createBuyForMeRequest(
            CreateRequestRequest(
                runId = runId,
                item = item,
                tip = tip
            )
        )

    suspend fun createBuyForMeRequest(request: CreateRequestRequest): Result<RequestDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.createRequest(request)
                if (response.isSuccessful && response.body() != null) {
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception(parseError(response.errorBody()?.string(), "Failed to create request")))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun getIncomingRequests(): List<RequestDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getIncomingRequests()
                if (response.isSuccessful && response.body() != null) {
                    response.body()!!
                } else emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        }

    suspend fun getMyRequests(): List<RequestDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getMyRequests()
                if (response.isSuccessful && response.body() != null) {
                    response.body()!!
                } else emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        }

    suspend fun getRequestById(id: String): Result<RequestDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getRequestById(id)
                if (response.isSuccessful && response.body() != null) {
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception(parseError(response.errorBody()?.string(), "Order not found")))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun acceptRequest(id: String): Result<RequestDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.acceptRequest(id)
                if (response.isSuccessful && response.body() != null) {
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception(parseError(response.errorBody()?.string(), "Request no longer available")))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun rejectRequest(id: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.rejectRequest(id)
                if (response.isSuccessful) Result.success(Unit)
                else Result.failure(Exception("Failed to reject request"))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun submitPayment(id: String, method: String, reference: String?): Result<RequestDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.submitOrConfirmPayment(
                    id,
                    PaymentActionRequest(paymentMethod = method, paymentRef = reference, confirmPayment = false)
                )
                if (response.isSuccessful && response.body() != null) {
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception(parseError(response.errorBody()?.string(), "Payment submission failed")))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun confirmPayment(id: String): Result<RequestDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.submitOrConfirmPayment(
                    id,
                    PaymentActionRequest(confirmPayment = true)
                )
                if (response.isSuccessful && response.body() != null) {
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception(parseError(response.errorBody()?.string(), "Payment confirmation failed")))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun updateStatus(id: String, status: String, actualCost: Int? = null): Result<RequestDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.updateRequestStatus(id, UpdateStatusRequest(status, actualCost))
                if (response.isSuccessful && response.body() != null) {
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception(parseError(response.errorBody()?.string(), "Failed to update status")))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}

class NotificationRepository(private val apiService: ApiService) {
    suspend fun getNotifications(): NotificationsResponse =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getNotifications()
                if (response.isSuccessful && response.body() != null) {
                    response.body()!!
                } else NotificationsResponse()
            } catch (_: Exception) {
                NotificationsResponse()
            }
        }

    suspend fun markRead(id: String) =
        withContext(Dispatchers.IO) {
            try {
                apiService.markNotificationRead(id)
            } catch (_: Exception) {
            }
        }

    suspend fun markAllRead() =
        withContext(Dispatchers.IO) {
            try {
                apiService.markAllNotificationsRead()
            } catch (_: Exception) {
            }
        }
}
