package com.InfiniteStack.campusrunner

import android.content.Context
import com.InfiniteStack.campusrunner.data.TokenStore
import com.InfiniteStack.campusrunner.data.local.AppDatabase
import com.InfiniteStack.campusrunner.data.remote.ApiService
import com.InfiniteStack.campusrunner.data.remote.AuthInterceptor
import com.InfiniteStack.campusrunner.data.remote.SessionEvents
import com.InfiniteStack.campusrunner.data.remote.SocketManager
import com.InfiniteStack.campusrunner.data.repository.AuthRepository
import com.InfiniteStack.campusrunner.data.repository.NotificationRepository
import com.InfiniteStack.campusrunner.data.repository.RequestRepository
import com.InfiniteStack.campusrunner.data.repository.RunRepository
import com.InfiniteStack.campusrunner.data.repository.StoreRepository
import com.InfiniteStack.campusrunner.location.LocationClient
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val tokenStore = TokenStore(appContext)
    val socketManager = SocketManager(tokenStore)

    private val authInterceptor = AuthInterceptor(tokenStore) {
        socketManager.disconnect()
        SessionEvents.notifyExpired()
    }
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor).build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val apiService: ApiService = retrofit.create(ApiService::class.java)

    private val database = AppDatabase()

    val authRepository = AuthRepository(apiService, tokenStore)
    val runRepository = RunRepository(apiService, database, tokenStore)
    val requestRepository = RequestRepository(apiService)
    val storeRepository = StoreRepository(apiService)
    val notificationRepository = NotificationRepository(apiService)
    val locationClient = LocationClient(appContext)
}
