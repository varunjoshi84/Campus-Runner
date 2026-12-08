package com.InfiniteStack.campusrunner.ui.requests

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.InfiniteStack.campusrunner.data.TokenStore
import com.InfiniteStack.campusrunner.data.remote.RequestDto
import com.InfiniteStack.campusrunner.data.remote.SocketManager
import com.InfiniteStack.campusrunner.data.repository.RequestRepository
import com.InfiniteStack.campusrunner.ui.chat.ChatSheet
import com.InfiniteStack.campusrunner.ui.components.*
import com.InfiniteStack.campusrunner.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestsScreen(
    requestRepository: RequestRepository,
    tokenStore: TokenStore? = null,
    socketManager: SocketManager? = null,
    modifier: Modifier = Modifier
) {
    val viewModel: RequestsViewModel = viewModel(factory = RequestsViewModel.Factory(requestRepository, socketManager))
    val incoming by viewModel.incomingRequests.collectAsState()
    val mine by viewModel.myRequests.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var activeTab by remember { mutableStateOf(RequestTab.MY_ORDERS) }
    var selectedFilter by remember { mutableStateOf("All") }
    var selectedOrderForDetail by remember { mutableStateOf<RequestDto?>(null) }
    var chatOrder by remember { mutableStateOf<RequestDto?>(null) }

    val myOrderFilters = listOf("All", "Open", "Accepted", "Shopping", "Purchased", "On the Way", "Delivered", "Cancelled")
    val runnerFilters = listOf("Available", "Accepted", "Active", "Completed", "Cancelled")
    val filters = if (activeTab == RequestTab.MY_ORDERS) myOrderFilters else runnerFilters

    LaunchedEffect(activeTab) {
        selectedFilter = filters.first()
    }

    val context = LocalContext.current
    val dialPhone = { phoneNumber: String ->
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber")))
    }

    val currentList = if (activeTab == RequestTab.MY_ORDERS) mine else incoming
    val filteredRequests = currentList.filter { req ->
        val st = req.status.uppercase()
        if (activeTab == RequestTab.MY_ORDERS) {
            when (selectedFilter.uppercase()) {
                "ALL" -> true
                "OPEN" -> st == "OPEN"
                "ACCEPTED" -> st == "ACCEPTED"
                "SHOPPING" -> st == "SHOPPING"
                "PURCHASED" -> st == "PURCHASED" || st == "BOUGHT"
                "ON THE WAY" -> st == "ON_THE_WAY"
                "DELIVERED" -> st == "DELIVERED"
                "CANCELLED" -> st == "CANCELLED" || st == "EXPIRED"
                else -> true
            }
        } else {
            when (selectedFilter.uppercase()) {
                "AVAILABLE" -> st == "OPEN"
                "ACCEPTED" -> st == "ACCEPTED"
                "ACTIVE" -> st in listOf("SHOPPING", "PURCHASED", "BOUGHT", "ON_THE_WAY")
                "COMPLETED" -> st == "DELIVERED"
                "CANCELLED" -> st == "CANCELLED" || st == "EXPIRED"
                else -> true
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .neoDotBackground()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Orders & Requests",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 26.sp,
                    color = NeoDarkNavy,
                    letterSpacing = (-0.5).sp
                )
                IconButton(onClick = { viewModel.refresh() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = NeoDarkNavy)
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                ErrorBanner(
                    message = errorMessage!!,
                    onDismiss = viewModel::clearError,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Neo Tab Switcher
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp),
                color = NeoWhite,
                border = BorderStroke(2.dp, NeoDarkNavy)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (activeTab == RequestTab.MY_ORDERS) NeoDarkNavy else Color.Transparent)
                            .clickable { activeTab = RequestTab.MY_ORDERS },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "My Orders (${mine.size})",
                            fontWeight = FontWeight.ExtraBold,
                            color = if (activeTab == RequestTab.MY_ORDERS) Color.White else NeoDarkNavy,
                            fontSize = 13.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (activeTab == RequestTab.INCOMING_RUNS) NeoDarkNavy else Color.Transparent)
                            .clickable { activeTab = RequestTab.INCOMING_RUNS },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Runner Tasks (${incoming.size})",
                            fontWeight = FontWeight.ExtraBold,
                            color = if (activeTab == RequestTab.INCOMING_RUNS) Color.White else NeoDarkNavy,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Filter Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { filter ->
                    val isSelected = selectedFilter == filter
                    Surface(
                        modifier = Modifier.clickable { selectedFilter = filter },
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) NeoDarkNavy else NeoWhite,
                        border = BorderStroke(2.dp, NeoDarkNavy)
                    ) {
                        Text(
                            text = filter,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            color = if (isSelected) Color.White else NeoDarkNavy,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            PullToRefreshBox(
                isRefreshing = isLoading,
                onRefresh = { viewModel.refresh() },
                modifier = Modifier.fillMaxSize()
            ) {
                if (filteredRequests.isEmpty() && !isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (activeTab == RequestTab.MY_ORDERS) Icons.Default.ShoppingBag else Icons.Default.DirectionsRun,
                                contentDescription = null,
                                tint = NeoDarkNavy,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (activeTab == RequestTab.MY_ORDERS) "No orders in this filter" else "No runner tasks in this filter",
                                color = NeoDarkNavy,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(filteredRequests, key = { it.id }) { req ->
                            RequestCard(
                                req = req,
                                isRunnerView = activeTab == RequestTab.INCOMING_RUNS,
                                onOpenDetails = { selectedOrderForDetail = req },
                                onAccept = { viewModel.acceptRequest(req.id) },
                                onReject = { viewModel.rejectRequest(req.id) },
                                onUpdateStatus = { status, cost -> viewModel.updateStatus(req.id, status, cost) },
                                onConfirmPayment = { viewModel.confirmPayment(req.id) },
                                onCall = dialPhone
                            )
                        }
                    }
                }
            }
        }
    }

    // Order Tracking & Payment Bottom Sheet
    if (selectedOrderForDetail != null) {
        val current = (mine + incoming).firstOrNull { it.id == selectedOrderForDetail!!.id } ?: selectedOrderForDetail!!
        OrderTrackingSheet(
            req = current,
            isRunnerView = activeTab == RequestTab.INCOMING_RUNS,
            onDismiss = { selectedOrderForDetail = null },
            onSubmitPayment = { method, ref -> viewModel.submitPayment(current.id, method, ref) },
            onConfirmPayment = { viewModel.confirmPayment(current.id) },
            onCancel = { viewModel.updateStatus(current.id, "CANCELLED", null) },
            onCall = dialPhone,
            onOpenChat = { chatOrder = current },
            onUpdateStatus = { status, cost -> viewModel.updateStatus(current.id, status, cost) },
            onAccept = { viewModel.acceptRequest(current.id) }
        )
    }

    // Real-time Neo-Brutalist Chat Bottom Sheet
    if (chatOrder != null) {
        val currentChatOrder = chatOrder!!
        val store = tokenStore ?: TokenStore(context)
        val socket = socketManager ?: SocketManager(store)
        ChatSheet(
            req = currentChatOrder,
            isRunnerView = activeTab == RequestTab.INCOMING_RUNS,
            tokenStore = store,
            socketManager = socket,
            onDismiss = { chatOrder = null },
            onCall = dialPhone
        )
    }
}
