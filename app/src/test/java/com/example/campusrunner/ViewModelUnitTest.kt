package com.example.campusrunner

import com.example.campusrunner.data.TokenStore
import com.example.campusrunner.data.local.AppDatabase
import com.example.campusrunner.data.remote.*
import com.example.campusrunner.data.repository.AuthRepository
import com.example.campusrunner.data.repository.NotificationRepository
import com.example.campusrunner.data.repository.RequestRepository
import com.example.campusrunner.data.repository.RunRepository
import com.example.campusrunner.data.repository.StoreRepository
import com.example.campusrunner.location.LocationProvider
import com.example.campusrunner.location.LocationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Response

// ---------------------------------------------------------------------------
// Fake ApiService — stubs every method in the ApiService interface
// ---------------------------------------------------------------------------
class FakeApiService : ApiService {
    var nearbyRunsToReturn = mutableListOf<RunDto>()
    var myActiveRunToReturn: RunDto? = null
    var incomingRequestsToReturn = mutableListOf<RequestDto>()
    var myRequestsToReturn = mutableListOf<RequestDto>()
    var shouldFail = false

    // ---- Auth ----

    override suspend fun signup(request: SignupRequest): Response<AuthResponse> =
        if (shouldFail)
            Response.error(400, "{}".toResponseBody("application/json".toMediaType()))
        else
            Response.success(AuthResponse("fake_token_123", UserDto("u1", request.name, request.email, request.phone)))

    override suspend fun login(request: CustomLoginRequest): Response<AuthResponse> =
        if (shouldFail)
            Response.error(401, "{}".toResponseBody("application/json".toMediaType()))
        else
            Response.success(AuthResponse("fake_token_123", UserDto("u1", "Test User", request.email, "9876543210")))

    override suspend fun googleLogin(request: GoogleLoginRequest): Response<AuthResponse> =
        Response.success(AuthResponse("token_g", UserDto("u1", "Google User", "g@x.com", null)))

    override suspend fun devLogin(request: DevLoginRequest): Response<AuthResponse> =
        Response.success(AuthResponse("token_d", UserDto("u1", request.name ?: "Dev", request.email, null)))

    // ---- User ----

    override suspend fun getProfile(): Response<UserDto> =
        Response.success(UserDto("u1", "User", "u@x.com", "9876543210"))

    override suspend fun updateProfile(request: UpdateProfileRequest): Response<UserDto> =
        Response.success(UserDto("u1", request.name ?: "User", "u@x.com", request.phone))

    override suspend fun updatePhone(request: UpdatePhoneRequest): Response<Unit> =
        Response.success(Unit)

    // ---- Stores ----

    override suspend fun getStores(
        lat: Double?,
        lng: Double?,
        search: String?,
        category: String?
    ): Response<List<StoreDto>> = Response.success(
        listOf(
            StoreDto(1, "Campus Canteen", "Food", 31.256, 75.705),
            StoreDto(2, "Stationery Shop", "Stationery", 31.257, 75.706)
        )
    )

    // ---- Runs ----

    override suspend fun getNearbyRuns(lat: Double, lng: Double, search: String?): Response<List<RunDto>> =
        Response.success(nearbyRunsToReturn)

    override suspend fun getMyActiveRun(): Response<RunDto?> =
        Response.success(myActiveRunToReturn)

    override suspend fun getRunHistory(): Response<RunHistoryResponse> =
        Response.success(RunHistoryResponse(completedDeliveries = 2, totalEarnings = 50, runs = emptyList()))

    override suspend fun createRun(request: CreateRunRequest): Response<RunDto> {
        val run = RunDto("new_run_1", "runner_1", request.storeName, request.lat, request.lng, "2026-12-01T23:00:00Z", "Runner A")
        myActiveRunToReturn = run
        return Response.success(run)
    }

    override suspend fun updateRunLocation(id: String, request: UpdateLocationRequest): Response<Unit> =
        Response.success(Unit)

    override suspend fun endRun(id: String): Response<Unit> {
        myActiveRunToReturn = null
        return Response.success(Unit)
    }

    override suspend fun goOffline(): Response<Unit> = Response.success(Unit)

    // ---- Requests ----

    override suspend fun createRequest(request: CreateRequestRequest): Response<RequestDto> {
        val req = RequestDto(
            id = "req_1",
            runId = request.runId ?: "",
            requesterId = "u_buyer",
            runnerId = null,
            item = request.shopName ?: request.item ?: "Unknown",
            items = request.items,
            tip = request.tip,
            estimatedCost = request.estimatedCost ?: 0,
            actualCost = null,
            status = "OPEN",
            createdAt = "2026-12-01T22:30:00Z",
            storeName = request.shopName,
            requesterName = "Buyer",
            requesterPhone = null,
            runnerName = null,
            runnerPhone = null
        )
        myRequestsToReturn.add(req)
        return Response.success(req)
    }

    override suspend fun getIncomingRequests(): Response<List<RequestDto>> =
        Response.success(incomingRequestsToReturn)

    override suspend fun getMyRequests(): Response<List<RequestDto>> =
        Response.success(myRequestsToReturn)

    override suspend fun getRequestById(id: String): Response<RequestDto> {
        val req = myRequestsToReturn.find { it.id == id }
            ?: incomingRequestsToReturn.find { it.id == id }
        return if (req != null) Response.success(req)
        else Response.error(404, "{}".toResponseBody("application/json".toMediaType()))
    }

    override suspend fun acceptRequest(id: String): Response<RequestDto> {
        val req = incomingRequestsToReturn.find { it.id == id }
            ?: return Response.error(404, "{}".toResponseBody("application/json".toMediaType()))
        return Response.success(req.copy(status = "ACCEPTED"))
    }

    override suspend fun rejectRequest(id: String): Response<Unit> = Response.success(Unit)

    override suspend fun submitOrConfirmPayment(id: String, request: PaymentActionRequest): Response<RequestDto> {
        val req = myRequestsToReturn.find { it.id == id }
            ?: return Response.error(404, "{}".toResponseBody("application/json".toMediaType()))
        return Response.success(req.copy(status = "DELIVERED"))
    }

    override suspend fun updateRequestStatus(id: String, request: UpdateStatusRequest): Response<RequestDto> {
        val updated = RequestDto(
            id = id, runId = "r1", requesterId = "u1", runnerId = "runner1",
            item = "Item", items = emptyList(), tip = 10, estimatedCost = 100,
            actualCost = request.actualCost, status = request.status,
            createdAt = "now", storeName = "Store", requesterName = "A",
            requesterPhone = null, runnerName = "B", runnerPhone = "9999999999"
        )
        return Response.success(updated)
    }

    // ---- Notifications ----

    override suspend fun getNotifications(): Response<NotificationsResponse> =
        Response.success(NotificationsResponse(notifications = emptyList(), unreadCount = 0))

    override suspend fun markNotificationRead(id: String): Response<Unit> = Response.success(Unit)

    override suspend fun markAllNotificationsRead(): Response<Unit> = Response.success(Unit)
}

// ---------------------------------------------------------------------------
// Fake LocationProvider — no Android context required
// ---------------------------------------------------------------------------
class FakeLocationClient : LocationProvider {
    var locationToReturn: LocationResult = LocationResult.Success(31.256, 75.705)
    override suspend fun getCurrentLocation(): LocationResult = locationToReturn
    override fun hasLocationPermission(): Boolean = true
    override fun isGpsEnabled(): Boolean = true
}

// ---------------------------------------------------------------------------
// Tests — Repository-level unit tests (no viewModelScope / Android needed)
// ---------------------------------------------------------------------------
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelUnitTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeApi: FakeApiService
    private lateinit var fakeLocation: FakeLocationClient
    private lateinit var tokenStore: TokenStore
    private lateinit var authRepository: AuthRepository
    private lateinit var runRepository: RunRepository
    private lateinit var requestRepository: RequestRepository
    private lateinit var storeRepository: StoreRepository
    private lateinit var notificationRepository: NotificationRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeApi = FakeApiService()
        fakeLocation = FakeLocationClient()
        tokenStore = TokenStore()   // no-context = in-memory
        authRepository = AuthRepository(fakeApi, tokenStore)
        val database = AppDatabase()
        runRepository = RunRepository(fakeApi, database, tokenStore)
        requestRepository = RequestRepository(fakeApi, database)
        storeRepository = StoreRepository(fakeApi)
        notificationRepository = NotificationRepository(fakeApi)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ---- Auth tests ----

    @Test
    fun authRepository_customSignupSavesToken() = runTest(testDispatcher) {
        val res = authRepository.customSignup("Varun", "v@lpu.in", "pass123", "9876543210")
        assertTrue("Signup should succeed", res.isSuccess)
        assertEquals("fake_token_123", tokenStore.token)
        assertTrue("isLoggedIn should be true after signup", authRepository.isLoggedIn)
    }

    @Test
    fun authRepository_logoutClearsToken() = runTest(testDispatcher) {
        authRepository.customSignup("Varun", "v@lpu.in", "pass123", null)
        authRepository.logout()
        assertNull("Token should be null after logout", tokenStore.token)
        assertFalse("isLoggedIn should be false after logout", authRepository.isLoggedIn)
    }

    @Test
    fun authRepository_loginFailureDoesNotSetToken() = runTest(testDispatcher) {
        fakeApi.shouldFail = true
        val res = authRepository.customLogin("bad@lpu.in", "wrong")
        assertTrue("Login with shouldFail=true should return failure", res.isFailure)
        assertNull("Token should remain null on failed login", tokenStore.token)
    }

    @Test
    fun authRepository_googleLoginSucceeds() = runTest(testDispatcher) {
        val res = authRepository.googleLogin("fake_google_id_token")
        assertTrue("Google login should succeed", res.isSuccess)
        assertEquals("token_g", tokenStore.token)
    }

    // ---- Run Repository tests ----

    @Test
    fun runRepository_getNearbyRunsReturnsCorrectData() = runTest(testDispatcher) {
        fakeApi.nearbyRunsToReturn.add(
            RunDto("run_1", "r1", "Stationery Shop", 31.256, 75.705, "2026-12-01T23:00:00Z", "Runner Bob")
        )
        fakeApi.nearbyRunsToReturn.add(
            RunDto("run_2", "r2", "Campus Canteen", 31.257, 75.706, "2026-12-01T23:00:00Z", "Runner Alice")
        )

        val runs = runRepository.getNearbyRuns(31.2554, 75.7049)

        assertEquals("Should have 2 nearby runs", 2, runs.size)
        assertEquals("Stationery Shop", runs[0].storeName)
        assertEquals("Campus Canteen", runs[1].storeName)
    }

    @Test
    fun runRepository_createRunSetsActiveRun() = runTest(testDispatcher) {
        assertNull("No active run initially", runRepository.getMyActiveRun())

        val res = runRepository.createRun("Pharmacy", 31.256, 75.705)
        assertTrue("createRun should succeed", res.isSuccess)
        assertEquals("Pharmacy", res.getOrNull()?.storeName)
        assertEquals("new_run_1", tokenStore.runnerRunId)

        val active = runRepository.getMyActiveRun()
        assertNotNull("Active run should be set after createRun", active)
        assertEquals("Pharmacy", active?.storeName)
    }

    @Test
    fun runRepository_endRunClearsActiveRun() = runTest(testDispatcher) {
        fakeApi.myActiveRunToReturn = RunDto("run_1", "me", "Campus Canteen", 31.256, 75.705, "2026-12-01T23:00:00Z", "Me")
        runRepository.createRun("Campus Canteen", 31.256, 75.705)

        val endRes = runRepository.endRun("new_run_1")
        assertTrue("endRun should succeed", endRes.isSuccess)

        val active = runRepository.getMyActiveRun()
        assertNull("Active run should be null after endRun", active)
    }

    // ---- Request Repository tests ----

    @Test
    fun requestRepository_getIncomingRequests() = runTest(testDispatcher) {
        fakeApi.incomingRequestsToReturn.add(
            RequestDto(
                id = "req_in_1", runId = "run_1", requesterId = "u2", runnerId = null,
                item = "Notebook",
                items = listOf(BuyForMeItemDto("Notebook", 1, 50)),
                tip = 20, estimatedCost = 50, actualCost = null,
                status = "OPEN", createdAt = "now", storeName = "Stationery",
                requesterName = "Rahul", requesterPhone = "9876543210",
                runnerName = null, runnerPhone = null
            )
        )

        val incoming = requestRepository.getIncomingRequests()
        assertEquals(1, incoming.size)
        assertEquals("Notebook", incoming[0].item)
        assertEquals("OPEN", incoming[0].status)
    }

    @Test
    fun requestRepository_getMyRequests() = runTest(testDispatcher) {
        fakeApi.myRequestsToReturn.add(
            RequestDto(
                id = "req_my_1", runId = "run_2", requesterId = "me", runnerId = "r1",
                item = "Juice",
                items = listOf(BuyForMeItemDto("Juice", 2, 30)),
                tip = 15, estimatedCost = 60, actualCost = null,
                status = "ACCEPTED", createdAt = "now", storeName = "Canteen",
                requesterName = null, requesterPhone = null,
                runnerName = "Amit", runnerPhone = "9123456780"
            )
        )

        val mine = requestRepository.getMyRequests()
        assertEquals(1, mine.size)
        assertEquals("Juice", mine[0].item)
        assertEquals("ACCEPTED", mine[0].status)
    }

    @Test
    fun requestRepository_acceptRequest() = runTest(testDispatcher) {
        fakeApi.incomingRequestsToReturn.add(
            RequestDto(
                id = "req_accept_1", runId = "run_x", requesterId = "u3", runnerId = null,
                item = "Pen", items = listOf(BuyForMeItemDto("Pen", 2, 10)),
                tip = 5, estimatedCost = 20, actualCost = null,
                status = "OPEN", createdAt = "now", storeName = "Stationery",
                requesterName = "John", requesterPhone = "9999988888",
                runnerName = null, runnerPhone = null
            )
        )

        val res = requestRepository.acceptRequest("req_accept_1")
        assertTrue("acceptRequest should succeed", res.isSuccess)
        assertEquals("ACCEPTED", res.getOrNull()?.status)
    }

    @Test
    fun requestRepository_updateStatusToShopping() = runTest(testDispatcher) {
        val res = requestRepository.updateStatus("req_1", "SHOPPING")
        assertTrue("Status update should succeed", res.isSuccess)
        assertEquals("SHOPPING", res.getOrNull()?.status)
    }

    // ---- Store Repository tests ----

    @Test
    fun storeRepository_getStoresReturnsList() = runTest(testDispatcher) {
        // StoreRepository maps StoreDto → CampusShop; FakeApiService returns 2 stores
        val stores = storeRepository.getStores(31.2554, 75.7049)
        // The fake API returns 2 DTOs; each maps to a CampusShop
        assertTrue("Should return at least 1 store", stores.isNotEmpty())
        assertTrue("First store name should be non-empty", stores[0].name.isNotBlank())
    }

    // ---- Notification Repository tests ----

    @Test
    fun notificationRepository_getNotificationsReturnsEmpty() = runTest(testDispatcher) {
        val resp = notificationRepository.getNotifications()
        assertEquals(0, resp.unreadCount)
        assertTrue(resp.notifications.isEmpty())
    }

    // ---- Location client tests ----

    @Test
    fun fakeLocationClient_returnsConfiguredLocation() = runTest(testDispatcher) {
        val result = fakeLocation.getCurrentLocation()
        assertTrue(result is LocationResult.Success)
        val success = result as LocationResult.Success
        assertEquals(31.256, success.lat, 0.001)
        assertEquals(75.705, success.lng, 0.001)
        assertTrue(fakeLocation.hasLocationPermission())
        assertTrue(fakeLocation.isGpsEnabled())
    }

    @Test
    fun fakeLocationClient_permissionDenied() = runTest(testDispatcher) {
        fakeLocation.locationToReturn = LocationResult.PermissionDenied
        val result = fakeLocation.getCurrentLocation()
        assertTrue(result is LocationResult.PermissionDenied)
    }
}
