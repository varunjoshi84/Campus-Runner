package com.example.campusrunner.ui.requests

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusrunner.data.CampusLocationConfig
import com.example.campusrunner.data.remote.RequestDto
import com.example.campusrunner.ui.components.*
import com.example.campusrunner.ui.theme.*

@Composable
fun RequestCard(
    req: RequestDto,
    isRunnerView: Boolean,
    onOpenDetails: () -> Unit,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onUpdateStatus: (String, Int?) -> Unit,
    onConfirmPayment: () -> Unit,
    onCall: (String) -> Unit
) {
    var showCostDialog by remember { mutableStateOf(false) }
    var actualCostInput by remember { mutableStateOf((req.estimatedCost.takeIf { it > 0 } ?: 0).toString()) }
    val productCost = req.actualCost ?: req.estimatedCost
    val totalPayable = productCost + req.tip

    NeoCard(
        containerColor = NeoWhite,
        onClick = onOpenDetails
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = req.storeName ?: "Campus Shop",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = NeoDarkNavy
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (req.items.isNotEmpty()) {
                            req.items.joinToString(", ") { "${it.quantity}x ${it.name}" }
                        } else req.item,
                        fontSize = 13.sp,
                        color = NeoDarkNavy.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                NeoPill(
                    text = "+₹${req.tip} REWARD",
                    containerColor = NeoGreen,
                    contentColor = NeoDarkNavy
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Metadata row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        if (productCost > 0) append("Est. ₹$productCost · ")
                        if (!req.deliveryLocation.isNullOrBlank()) append("To: ${req.deliveryLocation}")
                    }.trimEnd(' ', '·'),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeoDarkNavy.copy(alpha = 0.7f),
                    modifier = Modifier.weight(1f)
                )
                StatusChip(status = req.status)
            }

            Spacer(modifier = Modifier.height(10.dp))
            NeoDottedLine()
            Spacer(modifier = Modifier.height(10.dp))

            if (isRunnerView) {
                when (req.status.uppercase()) {
                    "OPEN" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(onClick = onReject),
                                shape = RoundedCornerShape(50),
                                color = NeoWhite,
                                border = BorderStroke(2.dp, NeoDarkNavy)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text("Reject", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1.4f)
                                    .clickable(onClick = onAccept),
                                shape = RoundedCornerShape(50),
                                color = NeoYellow,
                                border = BorderStroke(2.dp, NeoDarkNavy)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text("Accept (+₹${req.tip})", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
                                }
                            }
                        }
                    }
                    "ACCEPTED" -> {
                        NeoButton(onClick = { onUpdateStatus("SHOPPING", null) }, containerColor = NeoBlue, modifier = Modifier.fillMaxWidth()) {
                            Text("Start Shopping ➔", color = Color.White, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    "SHOPPING" -> {
                        NeoButton(onClick = { showCostDialog = true }, containerColor = NeoGreen, modifier = Modifier.fillMaxWidth()) {
                            Text("Mark Items Purchased ➔", color = NeoDarkNavy, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    "PURCHASED", "BOUGHT" -> {
                        NeoButton(onClick = { onUpdateStatus("ON_THE_WAY", null) }, containerColor = NeoBlue, modifier = Modifier.fillMaxWidth()) {
                            Text("Out for Delivery ➔", color = Color.White, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    "ON_THE_WAY" -> {
                        NeoButton(onClick = { onUpdateStatus("DELIVERED", null) }, containerColor = NeoGreen, modifier = Modifier.fillMaxWidth()) {
                            Text("Confirm Delivered ➔", color = NeoDarkNavy, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    "DELIVERED" -> {
                        if (req.paymentStatus in listOf("SUBMITTED", "PENDING", "UNPAID")) {
                            NeoButton(onClick = onConfirmPayment, containerColor = NeoGreen, modifier = Modifier.fillMaxWidth()) {
                                Text("Confirm Payment Received (₹$totalPayable) ➔", color = NeoDarkNavy, fontWeight = FontWeight.ExtraBold)
                            }
                        } else {
                            Text(
                                text = "Delivered · Payment Confirmed ✓",
                                fontSize = 13.sp,
                                color = NeoDarkNavy,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tap to track order & payment ➔",
                        fontSize = 13.sp,
                        color = NeoBlue,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (req.status.uppercase() in listOf("OPEN", "ACCEPTED")) {
                        Text(
                            text = "Cancel",
                            color = Color(0xFFFF7052),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.clickable { onUpdateStatus("CANCELLED", null) }
                        )
                    }
                }
            }
        }
    }

    if (showCostDialog) {
        NeoDialog(onDismissRequest = { showCostDialog = false }) {
            Text(
                text = "Confirm Purchase Cost",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = NeoDarkNavy
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = actualCostInput,
                onValueChange = { if (it.all { c -> c.isDigit() }) actualCostInput = it },
                label = { Text("Actual Product Cost (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = NeoDarkNavy,
                    unfocusedTextColor = NeoDarkNavy,
                    focusedBorderColor = NeoBorder,
                    unfocusedBorderColor = NeoBorder,
                    focusedContainerColor = NeoWhite,
                    unfocusedContainerColor = NeoWhite
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showCostDialog = false },
                    shape = RoundedCornerShape(50),
                    color = NeoWhite,
                    border = BorderStroke(2.dp, NeoDarkNavy)
                ) {
                    Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text("Cancel", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
                    }
                }

                NeoButton(
                    onClick = {
                        showCostDialog = false
                        onUpdateStatus("PURCHASED", actualCostInput.toIntOrNull())
                    },
                    containerColor = NeoGreen,
                    contentColor = NeoDarkNavy,
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("Save & Purchased", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderTrackingSheet(
    req: RequestDto,
    isRunnerView: Boolean,
    onDismiss: () -> Unit,
    onSubmitPayment: (String, String?) -> Unit,
    onConfirmPayment: () -> Unit,
    onCancel: () -> Unit,
    onCall: (String) -> Unit,
    onOpenChat: (() -> Unit)? = null,
    onUpdateStatus: ((String, Int?) -> Unit)? = null,
    onAccept: (() -> Unit)? = null
) {
    var paymentMethod by remember { mutableStateOf(req.paymentMethod) }
    var paymentRef by remember { mutableStateOf(req.paymentRef ?: "") }
    var showCostDialogInSheet by remember { mutableStateOf(false) }
    var actualCostInputInSheet by remember { mutableStateOf((req.estimatedCost.takeIf { it > 0 } ?: 0).toString()) }

    val steps = listOf(
        "OPEN" to "Posted",
        "ACCEPTED" to "Accepted",
        "SHOPPING" to "Shopping",
        "PURCHASED" to "Purchased",
        "ON_THE_WAY" to "On the way",
        "DELIVERED" to "Delivered"
    )
    val normalizedStatus = if (req.status == "BOUGHT") "PURCHASED" else req.status.uppercase()
    val activeIdx = steps.indexOfFirst { it.first == normalizedStatus }.coerceAtLeast(0)

    val productCost = req.actualCost ?: req.estimatedCost
    val totalPayable = productCost + req.tip

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = NeoBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            // Header (Image 6 - YOUR RUN / On the way.)
            Text(
                text = "YOUR RUN",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = NeoDarkNavy.copy(alpha = 0.7f),
                letterSpacing = 0.5.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${steps.getOrNull(activeIdx)?.second ?: "On the way"}.",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NeoDarkNavy,
                    letterSpacing = (-0.5).sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                // Orange status dot
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF7052))
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Stepper Card (Matching Image 6)
            NeoCard(containerColor = NeoWhite) {
                Column(modifier = Modifier.padding(18.dp)) {
                    steps.forEachIndexed { idx, (_, label) ->
                        val isDone = activeIdx > idx
                        val isCurrent = activeIdx == idx

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            // Step Node Circle (Image 6)
                            if (isDone) {
                                Surface(
                                    shape = CircleShape,
                                    color = NeoGreen,
                                    border = BorderStroke(2.dp, NeoDarkNavy),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeoDarkNavy)
                                    }
                                }
                            } else if (isCurrent) {
                                Surface(
                                    shape = CircleShape,
                                    color = NeoBlue,
                                    border = BorderStroke(2.dp, NeoDarkNavy),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = NeoWhite,
                                    border = BorderStroke(2.dp, NeoDarkNavy.copy(alpha = 0.4f)),
                                    modifier = Modifier.size(28.dp)
                                ) {}
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Text(
                                text = label,
                                fontSize = 16.sp,
                                fontWeight = if (isCurrent || isDone) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isCurrent || isDone) NeoDarkNavy else NeoDarkNavy.copy(alpha = 0.5f),
                                modifier = Modifier.weight(1f)
                            )

                            if (isCurrent) {
                                NeoPill(text = "NOW", containerColor = NeoYellow, contentColor = NeoDarkNavy)
                            }
                        }

                        if (idx < steps.size - 1) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 13.dp)
                                    .width(2.dp)
                                    .height(14.dp)
                                    .background(if (activeIdx > idx) NeoDarkNavy else NeoDarkNavy.copy(alpha = 0.3f))
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Runner All-Stage Control Card (when in Runner View)
            if (isRunnerView) {
                RunnerStageControlCard(
                    req = req,
                    onAccept = { onAccept?.invoke() },
                    onStartShopping = { onUpdateStatus?.invoke("SHOPPING", null) },
                    onOpenCostDialog = { showCostDialogInSheet = true },
                    onOutForDelivery = { onUpdateStatus?.invoke("ON_THE_WAY", null) },
                    onMarkDelivered = { onUpdateStatus?.invoke("DELIVERED", null) },
                    onConfirmPayment = onConfirmPayment
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Your Runner Info Card (Matching Image 6)
            NeoCard(containerColor = NeoYellow) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = NeoWhite,
                            border = BorderStroke(2.dp, NeoDarkNavy),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = ((if (isRunnerView) req.requesterName else req.runnerName) ?: "RN").take(2).uppercase(),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = NeoDarkNavy
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isRunnerView) "Customer: ${req.requesterName ?: "Student"}" else "Your runner",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = NeoDarkNavy
                            )
                            Text(
                                text = "HEADING TO ${req.deliveryLocation?.uppercase() ?: "CAMPUS"}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeoDarkNavy.copy(alpha = 0.8f),
                                letterSpacing = 0.5.sp
                            )
                        }
                    }

                    // Chat Button (Image 6 - White Pill)
                    Surface(
                        modifier = Modifier.clickable {
                            if (onOpenChat != null) {
                                onOpenChat()
                            } else {
                                val phone = if (isRunnerView) req.requesterPhone else req.runnerPhone
                                phone?.let { onCall(it) }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = NeoWhite,
                        border = BorderStroke(2.dp, NeoDarkNavy)
                    ) {
                        Text(
                            text = "Chat",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeoDarkNavy,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Payment Summary Card with Angled PAID Stamp (Matching Image 6)
            NeoCard(containerColor = NeoWhite) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "₹$productCost ITEMS + ₹${req.tip} TIP",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeoDarkNavy.copy(alpha = 0.7f),
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "₹$totalPayable",
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeoDarkNavy
                        )
                    }

                    // Tilted PAID Stamp (Image 6)
                    NeoStamp(
                        text = if (req.paymentStatus in listOf("PAID", "CONFIRMED")) "PAID" else req.paymentStatus.uppercase(),
                        containerColor = Color(0xFFFF7052),
                        rotationDegrees = -10f
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive Payment Confirmation Section
            NeoCard(containerColor = NeoWhite) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "PAYMENT ACTION",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeoDarkNavy.copy(alpha = 0.7f),
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (isRunnerView) {
                        // Runner View Payment Confirmation
                        if (req.paymentStatus in listOf("SUBMITTED", "PENDING", "UNPAID")) {
                            Text(
                                text = if (req.paymentStatus == "SUBMITTED") "Customer submitted payment. Confirm receipt below:" else "Awaiting payment from customer:",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeoDarkNavy
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            NeoButton(
                                onClick = onConfirmPayment,
                                containerColor = NeoGreen,
                                contentColor = NeoDarkNavy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Confirm Payment Received (₹$totalPayable)", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = NeoDarkNavy)
                            }
                        } else {
                            Text(
                                text = "Payment Received & Confirmed ✓",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = NeoDarkNavy
                            )
                        }
                    } else {
                        // Customer View Payment Submission
                        if (req.paymentStatus in listOf("PENDING", "UNPAID")) {
                            Text(
                                text = "Select payment method:",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeoDarkNavy
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf("UPI" to "UPI (GPay / PhonePe)", "CASH" to "Cash on Delivery").forEach { (code, label) ->
                                    val isSelected = paymentMethod == code
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { paymentMethod = code },
                                        shape = RoundedCornerShape(50),
                                        color = if (isSelected) NeoYellow else NeoWhite,
                                        border = BorderStroke(2.dp, NeoDarkNavy)
                                    ) {
                                        Box(modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp), contentAlignment = Alignment.Center) {
                                            Text(
                                                text = label,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp,
                                                color = NeoDarkNavy
                                            )
                                        }
                                    }
                                }
                            }

                            if (paymentMethod == "UPI") {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = paymentRef,
                                    onValueChange = { paymentRef = it },
                                    placeholder = { Text("UPI Ref / Txn ID (Optional)", color = NeoDarkNavy.copy(alpha = 0.4f), fontSize = 13.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = NeoDarkNavy,
                                        unfocusedTextColor = NeoDarkNavy,
                                        focusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                                        unfocusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                                        focusedBorderColor = NeoBorder,
                                        unfocusedBorderColor = NeoBorder,
                                        focusedContainerColor = NeoWhite,
                                        unfocusedContainerColor = NeoWhite
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            NeoButton(
                                onClick = { onSubmitPayment(paymentMethod, paymentRef.ifBlank { null }) },
                                containerColor = Color(0xFFFF7052),
                                contentColor = Color.White,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Submit Payment (₹$totalPayable)", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color.White)
                            }
                        } else if (req.paymentStatus == "SUBMITTED") {
                            Text(
                                text = "Payment submitted to runner. Awaiting runner confirmation.",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeoDarkNavy
                            )
                        } else {
                            Text(
                                text = "Payment Confirmed by Runner ✓",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = NeoDarkNavy
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showCostDialogInSheet) {
        NeoDialog(onDismissRequest = { showCostDialogInSheet = false }) {
            Text(
                text = "Confirm Purchase Cost",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = NeoDarkNavy
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = actualCostInputInSheet,
                onValueChange = { if (it.all { c -> c.isDigit() }) actualCostInputInSheet = it },
                label = { Text("Actual Product Cost (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = NeoDarkNavy,
                    unfocusedTextColor = NeoDarkNavy,
                    focusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                    unfocusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                    focusedBorderColor = NeoBorder,
                    unfocusedBorderColor = NeoBorder,
                    focusedContainerColor = NeoWhite,
                    unfocusedContainerColor = NeoWhite
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showCostDialogInSheet = false },
                    shape = RoundedCornerShape(50),
                    color = NeoWhite,
                    border = BorderStroke(2.dp, NeoDarkNavy)
                ) {
                    Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text("Cancel", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
                    }
                }

                NeoButton(
                    onClick = {
                        showCostDialogInSheet = false
                        onUpdateStatus?.invoke("PURCHASED", actualCostInputInSheet.toIntOrNull())
                    },
                    containerColor = NeoGreen,
                    contentColor = NeoDarkNavy,
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("Save & Purchased", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
                }
            }
        }
    }
}

@Composable
private fun RunnerStageControlCard(
    req: RequestDto,
    onAccept: () -> Unit,
    onStartShopping: () -> Unit,
    onOpenCostDialog: () -> Unit,
    onOutForDelivery: () -> Unit,
    onMarkDelivered: () -> Unit,
    onConfirmPayment: () -> Unit
) {
    val status = req.status.uppercase()
    val paymentStatus = req.paymentStatus.uppercase()
    val totalPayable = (req.actualCost ?: req.estimatedCost) + req.tip

    val stages = listOf(
        "ACCEPTED" to "1. Accept Order",
        "SHOPPING" to "2. Start Shopping",
        "PURCHASED" to "3. Mark Items Purchased",
        "ON_THE_WAY" to "4. Out for Delivery",
        "DELIVERED" to "5. Mark Delivered",
        "PAYMENT_CONFIRMED" to "6. Confirm Payment Received"
    )

    fun isCompleted(stageCode: String): Boolean = when (stageCode) {
        "ACCEPTED" -> status in listOf("ACCEPTED", "SHOPPING", "PURCHASED", "BOUGHT", "ON_THE_WAY", "DELIVERED")
        "SHOPPING" -> status in listOf("SHOPPING", "PURCHASED", "BOUGHT", "ON_THE_WAY", "DELIVERED")
        "PURCHASED" -> status in listOf("PURCHASED", "BOUGHT", "ON_THE_WAY", "DELIVERED")
        "ON_THE_WAY" -> status in listOf("ON_THE_WAY", "DELIVERED")
        "DELIVERED" -> status == "DELIVERED"
        "PAYMENT_CONFIRMED" -> status == "DELIVERED" && paymentStatus in listOf("PAID", "CONFIRMED")
        else -> false
    }

    fun isActive(stageCode: String): Boolean = when (stageCode) {
        "ACCEPTED" -> status == "OPEN"
        "SHOPPING" -> status == "ACCEPTED"
        "PURCHASED" -> status == "SHOPPING"
        "ON_THE_WAY" -> status in listOf("PURCHASED", "BOUGHT")
        "DELIVERED" -> status == "ON_THE_WAY"
        "PAYMENT_CONFIRMED" -> status == "DELIVERED" && paymentStatus in listOf("SUBMITTED", "PENDING", "UNPAID")
        else -> false
    }

    NeoCard(containerColor = NeoWhite) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "RUNNER STAGE CONTROL",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = NeoDarkNavy.copy(alpha = 0.7f),
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            stages.forEach { (code, label) ->
                val completed = isCompleted(code)
                val active = isActive(code)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        fontWeight = if (active || completed) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (active || completed) NeoDarkNavy else NeoDarkNavy.copy(alpha = 0.4f),
                        modifier = Modifier.weight(1f)
                    )

                    when {
                        completed -> {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = NeoGreen,
                                border = BorderStroke(1.5.dp, NeoDarkNavy)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp), tint = NeoDarkNavy)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Done", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
                                }
                            }
                        }
                        active -> {
                            val btnColor = when (code) {
                                "ACCEPTED" -> NeoYellow
                                "SHOPPING", "ON_THE_WAY" -> NeoBlue
                                "PURCHASED", "DELIVERED", "PAYMENT_CONFIRMED" -> NeoGreen
                                else -> NeoBlue
                            }
                            val txtColor = if (btnColor == NeoBlue) Color.White else NeoDarkNavy

                            NeoButton(
                                onClick = {
                                    when (code) {
                                        "ACCEPTED" -> onAccept()
                                        "SHOPPING" -> onStartShopping()
                                        "PURCHASED" -> onOpenCostDialog()
                                        "ON_THE_WAY" -> onOutForDelivery()
                                        "DELIVERED" -> onMarkDelivered()
                                        "PAYMENT_CONFIRMED" -> onConfirmPayment()
                                    }
                                },
                                containerColor = btnColor,
                                contentColor = txtColor,
                                shadowOffset = 2.dp,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (code == "PAYMENT_CONFIRMED") "Confirm ₹$totalPayable ➔" else "Update ➔",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = txtColor
                                )
                            }
                        }
                        else -> {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = NeoWhite,
                                border = BorderStroke(1.dp, NeoDarkNavy.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "Pending",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeoDarkNavy.copy(alpha = 0.4f),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
