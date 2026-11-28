package com.example.campusrunner.data.remote

import com.example.campusrunner.BuildConfig
import com.example.campusrunner.data.TokenStore
import io.socket.client.IO
import io.socket.client.Socket
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URI

sealed class RealtimeEvent {
    data object NewRequest : RealtimeEvent()
    data object RequestAccepted : RealtimeEvent()
    data object RequestTaken : RealtimeEvent()
    data object RequestCancelled : RealtimeEvent()
    data object OrderStatusUpdated : RealtimeEvent()
    data object RunnerAvailabilityChanged : RealtimeEvent()
    data object NotificationReceived : RealtimeEvent()
    data object Reconnected : RealtimeEvent()
}

class SocketManager(private val tokenStore: TokenStore) {
    private var socket: Socket? = null
    private var hasConnectedOnce = false

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _events = MutableSharedFlow<RealtimeEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<RealtimeEvent> = _events.asSharedFlow()

    fun connect() {
        val token = tokenStore.token ?: return
        if (socket?.connected() == true) return

        disconnect()
        try {
            val baseUrl = BuildConfig.API_BASE_URL.trimEnd('/')
            val options = IO.Options.builder()
                .setAuth(mapOf("token" to token))
                .setReconnection(true)
                .setReconnectionAttempts(Int.MAX_VALUE)
                .setReconnectionDelay(2000)
                .build()

            val s = IO.socket(URI.create(baseUrl), options)
            s.on(Socket.EVENT_CONNECT) {
                _isConnected.value = true
                if (hasConnectedOnce) {
                    _events.tryEmit(RealtimeEvent.Reconnected)
                }
                hasConnectedOnce = true
                if (!tokenStore.runnerRunId.isNullOrBlank()) {
                    s.emit("runner:subscribe", true)
                }
            }
            s.on(Socket.EVENT_DISCONNECT) {
                _isConnected.value = false
            }
            s.on("new_request") { _events.tryEmit(RealtimeEvent.NewRequest) }
            s.on("request_accepted") { _events.tryEmit(RealtimeEvent.RequestAccepted) }
            s.on("request_taken") { _events.tryEmit(RealtimeEvent.RequestTaken) }
            s.on("request_cancelled") { _events.tryEmit(RealtimeEvent.RequestCancelled) }
            s.on("order_status_updated") { _events.tryEmit(RealtimeEvent.OrderStatusUpdated) }
            s.on("runner_availability") { _events.tryEmit(RealtimeEvent.RunnerAvailabilityChanged) }
            s.on("notification") { _events.tryEmit(RealtimeEvent.NotificationReceived) }
            s.connect()
            socket = s
        } catch (_: Exception) {
            _isConnected.value = false
        }
    }

    fun setRunnerSubscribed(available: Boolean) {
        socket?.emit("runner:subscribe", available)
    }

    fun disconnect() {
        socket?.disconnect()
        socket?.off()
        socket = null
        _isConnected.value = false
        hasConnectedOnce = false
    }
}
