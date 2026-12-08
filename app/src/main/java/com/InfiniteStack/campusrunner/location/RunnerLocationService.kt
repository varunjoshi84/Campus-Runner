package com.InfiniteStack.campusrunner.location

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.InfiniteStack.campusrunner.AppContainer
import com.InfiniteStack.campusrunner.MainActivity
import com.InfiniteStack.campusrunner.R
import com.InfiniteStack.campusrunner.data.remote.UpdateLocationRequest
import com.google.android.gms.location.*
import kotlinx.coroutines.*

class RunnerLocationService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var fusedClient: FusedLocationProviderClient
    private lateinit var appContainer: AppContainer
    private var runId: String? = null
    private var locationCallback: LocationCallback? = null

    override fun onCreate() {
        super.onCreate()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        appContainer = AppContainer(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopLocationUpdates()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                runId = intent?.getStringExtra(EXTRA_RUN_ID) ?: appContainer.tokenStore.runnerRunId
                if (runId.isNullOrBlank() || appContainer.tokenStore.token.isNullOrBlank()) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForeground(NOTIFICATION_ID, buildNotification())
                startLocationUpdates()
                return START_STICKY
            }
        }
    }

    private fun startLocationUpdates() {
        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            stopSelf()
            return
        }

        stopLocationUpdates()

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 20_000L)
            .setMinUpdateIntervalMillis(10_000L)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: com.google.android.gms.location.LocationResult) {
                val loc = result.lastLocation ?: return
                val activeRunId = runId ?: appContainer.tokenStore.runnerRunId ?: return
                serviceScope.launch {
                    try {
                        val resp = appContainer.apiService.updateRunLocation(
                            activeRunId,
                            UpdateLocationRequest(loc.latitude, loc.longitude)
                        )
                        if (resp.code() == 401 || resp.code() == 404) {
                            appContainer.tokenStore.runnerRunId = null
                            stopSelf()
                        }
                    } catch (_: Exception) {
                        // Network blip; next interval will retry
                    }
                }
            }
        }
        locationCallback = callback
        try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (_: SecurityException) {
            stopSelf()
        }
    }

    private fun stopLocationUpdates() {
        locationCallback?.let { fusedClient.removeLocationUpdates(it) }
        locationCallback = null
    }

    private fun buildNotification() =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Runner Mode Active")
            .setContentText("Sharing your live campus location for nearby requests")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Runner Mode Location",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active while you are available as a Campus Runner"
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stopLocationUpdates()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "campus_runner_location"
        private const val NOTIFICATION_ID = 1001
        const val EXTRA_RUN_ID = "extra_run_id"
        const val ACTION_START = "com.InfiniteStack.campusrunner.action.START_RUNNER"
        const val ACTION_STOP = "com.InfiniteStack.campusrunner.action.STOP_RUNNER"

        fun start(context: Context, runId: String) {
            val intent = Intent(context, RunnerLocationService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RUN_ID, runId)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, RunnerLocationService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
