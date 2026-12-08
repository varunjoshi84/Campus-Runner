 package com.InfiniteStack.campusrunner.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.InfiniteStack.campusrunner.data.TokenStore
import com.InfiniteStack.campusrunner.data.remote.ChatMessageDto
import com.InfiniteStack.campusrunner.data.remote.RealtimeEvent
import com.InfiniteStack.campusrunner.data.remote.RequestDto
import com.InfiniteStack.campusrunner.data.remote.SocketManager
import com.InfiniteStack.campusrunner.ui.components.*
import com.InfiniteStack.campusrunner.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatSheet(
    req: RequestDto,
    isRunnerView: Boolean,
    tokenStore: TokenStore,
    socketManager: SocketManager,
    onDismiss: () -> Unit,
    onCall: ((String) -> Unit)? = null
) {
    val myUserId = tokenStore.userId ?: ""
    val peerName = if (isRunnerView) (req.requesterName ?: "Customer") else (req.runnerName ?: "Runner")
    val peerId = if (isRunnerView) (req.requesterId ?: "") else (req.runnerId ?: "")
    val peerPhone = if (isRunnerView) req.requesterPhone else req.runnerPhone

    var messages by remember {
        mutableStateOf(
            listOf(
                ChatMessageDto(
                    id = "msg_init_1",
                    requestId = req.id,
                    senderId = peerId,
                    senderName = peerName,
                    text = "Hi! I am working on your order for ${req.storeName ?: "Campus Shop"}.",
                    timestamp = System.currentTimeMillis() - 60000
                )
            )
        )
    }

    var inputText by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()

    val isSessionCompleted = req.status.uppercase() in listOf("DELIVERED", "CANCELLED", "EXPIRED")

    // Automatically append system completion notice if session ended
    LaunchedEffect(isSessionCompleted) {
        if (isSessionCompleted && messages.none { it.id == "msg_sys_ended" }) {
            messages = messages + ChatMessageDto(
                id = "msg_sys_ended",
                requestId = req.id,
                senderId = "system",
                senderName = "System",
                text = "Session completed now. You can't chat.",
                timestamp = System.currentTimeMillis()
            )
        }
    }

    // Listen for incoming real-time chat messages via SocketManager
    LaunchedEffect(req.id) {
        socketManager.joinChatRoom(req.id)
        socketManager.events.collect { event ->
            if (event is RealtimeEvent.ChatMessageReceived) {
                val m = event.message
                if (m.requestId == req.id || m.requestId.isBlank()) {
                    if (m.senderId != myUserId && messages.none { it.id == m.id }) {
                        messages = messages + m
                    }
                }
            }
        }
    }

    // Scroll to latest message when message list updates
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val sendMessage: (String) -> Unit = { text ->
        if (!isSessionCompleted) {
            val trimmed = text.trim()
            if (trimmed.isNotBlank()) {
                val myName = tokenStore.userName ?: "Student"
                val newMsg = ChatMessageDto(
                    id = "msg_local_${System.currentTimeMillis()}",
                    requestId = req.id,
                    senderId = myUserId,
                    senderName = myName,
                    text = trimmed,
                    timestamp = System.currentTimeMillis()
                )
                messages = messages + newMsg
                inputText = ""
                // Send via WebSocket to server & recipient
                socketManager.sendChatMessage(
                    requestId = req.id,
                    recipientId = peerId.ifBlank { "ALL" },
                    text = trimmed,
                    senderName = myName
                )
            }
        }
    }

    val quickSuggestions = if (isRunnerView) {
        listOf("On my way!", "At the shop now", "Items purchased!", "Reaching location in 2 mins")
    } else {
        listOf("I'm at the hostel gate", "Please call when you reach", "Thanks a lot!", "Add extra tissue/bag please")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = NeoBackground,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .neoDotBackground()
        ) {
            // Header Bar (Matching Neo-Brutalist Theme)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = NeoWhite,
                border = BorderStroke(2.5.dp, NeoBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .clickable(onClick = onDismiss),
                            shape = CircleShape,
                            color = NeoWhite,
                            border = BorderStroke(2.dp, NeoDarkNavy)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = NeoDarkNavy
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = peerName,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = NeoDarkNavy
                            )
                            Text(
                                text = "${req.storeName ?: "Campus Shop"} · Live Chat",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeoDarkNavy.copy(alpha = 0.7f)
                            )
                        }
                    }

                    if (!peerPhone.isNullOrBlank() && onCall != null) {
                        Surface(
                            modifier = Modifier.clickable { onCall(peerPhone) },
                            shape = RoundedCornerShape(50),
                            color = NeoGreen,
                            border = BorderStroke(2.dp, NeoDarkNavy)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(14.dp), tint = NeoDarkNavy)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Call", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
                            }
                        }
                    }
                }
            }

            if (!isSessionCompleted) {
                // Quick Suggestion Chips Row
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quickSuggestions) { suggestion ->
                        Surface(
                            modifier = Modifier.clickable { sendMessage(suggestion) },
                            shape = RoundedCornerShape(50),
                            color = NeoYellow,
                            border = BorderStroke(2.dp, NeoDarkNavy)
                        ) {
                            Text(
                                text = suggestion,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = NeoDarkNavy,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                items(messages) { msg ->
                    val isFromMe = msg.senderId == myUserId || (myUserId.isBlank() && msg.senderId != peerId)
                    val isSystemMsg = msg.senderId == "system"
                    val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(msg.timestamp))

                    if (isSystemMsg) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFEE2E2),
                                border = BorderStroke(1.5.dp, Color(0xFFDC2626))
                            ) {
                                Text(
                                    text = msg.text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFDC2626),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (isFromMe) Alignment.End else Alignment.Start
                        ) {
                            NeoCard(
                                containerColor = if (isFromMe) NeoBlue else NeoWhite,
                                shape = if (isFromMe) {
                                    RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
                                } else {
                                    RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
                                },
                                shadowOffset = 3.dp,
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    if (!isFromMe) {
                                        Text(
                                            text = msg.senderName,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFFF7052)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                    }
                                    Text(
                                        text = msg.text,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isFromMe) Color.White else NeoDarkNavy
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = timeStr,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeoDarkNavy.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Input Section with Compact Send Button
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = NeoWhite,
                border = BorderStroke(2.5.dp, NeoBorder)
            ) {
                if (isSessionCompleted) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Session completed now. You can't chat.",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFDC2626)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("Type a message...", color = NeoDarkNavy.copy(alpha = 0.4f), fontSize = 14.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                focusManager.clearFocus()
                                sendMessage(inputText)
                            }),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = NeoDarkNavy,
                                unfocusedTextColor = NeoDarkNavy,
                                cursorColor = NeoDarkNavy,
                                focusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                                unfocusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                                focusedBorderColor = NeoBorder,
                                unfocusedBorderColor = NeoBorder,
                                focusedContainerColor = NeoWhite,
                                unfocusedContainerColor = NeoWhite
                            )
                        )

                        // Compact Send Button
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(enabled = inputText.isNotBlank()) {
                                    focusManager.clearFocus()
                                    sendMessage(inputText)
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (inputText.isNotBlank()) Color(0xFFFF7052) else Color(0xFFE5DDCB),
                            border = BorderStroke(2.dp, NeoDarkNavy)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send",
                                    tint = if (inputText.isNotBlank()) Color.White else NeoDarkNavy.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
