package com.InfiniteStack.campusrunner.ui.requests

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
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
import com.InfiniteStack.campusrunner.data.CampusShop
import com.InfiniteStack.campusrunner.data.remote.BuyForMeItemDto
import com.InfiniteStack.campusrunner.data.remote.CreateRequestRequest
import com.InfiniteStack.campusrunner.data.remote.RunDto
import com.InfiniteStack.campusrunner.ui.components.*
import com.InfiniteStack.campusrunner.ui.theme.*

private data class DraftProduct(
    val id: Long,
    val name: String = "",
    val quantity: Int = 1,
    val estimatedPrice: Int = 0
)

@Composable
fun RequestDetailScreen(
    shop: CampusShop? = null,
    run: RunDto? = null,
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onSubmit: (CreateRequestRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    val storeName = shop?.name ?: run?.storeName ?: "Campus Shop"

    // Removed hardcoded "Notebook A4" and "Bread" - start with 1 clean item
    var products by remember {
        mutableStateOf(
            listOf(
                DraftProduct(id = 1L, name = "", quantity = 1, estimatedPrice = 0)
            )
        )
    }
    var nextId by remember { mutableLongStateOf(2L) }

    val tipPresets = listOf(20, 30, 50)
    var selectedTip by remember { mutableIntStateOf(30) }

    // Removed hardcoded delivery location/instructions - start clean
    var deliveryLocation by remember { mutableStateOf("") }
    var deliveryInstructions by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("UPI") }
    var localError by remember { mutableStateOf<String?>(null) }

    val validItems = products.mapNotNull { p ->
        val name = p.name.trim()
        if (name.isEmpty()) null
        else BuyForMeItemDto(name = name, quantity = p.quantity, estimatedPrice = p.estimatedPrice)
    }
    val estimatedProductCost = validItems.sumOf { it.quantity * it.estimatedPrice }
    val totalPayable = estimatedProductCost + selectedTip

    Box(
        modifier = modifier
            .fillMaxSize()
            .neoDotBackground()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Back circular button
                    Surface(
                        modifier = Modifier
                            .size(44.dp)
                            .clickable(onClick = onDismiss),
                        shape = CircleShape,
                        color = NeoWhite,
                        border = BorderStroke(2.5.dp, NeoBorder)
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
                    Text(
                        text = "New run",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeoDarkNavy
                    )
                }

                // Green shop pill badge
                NeoPill(
                    text = storeName,
                    containerColor = NeoGreen,
                    contentColor = NeoDarkNavy
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main White Card Container
            NeoCard(containerColor = NeoWhite) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // SHOPPING LIST Header
                    Text(
                        text = "SHOPPING LIST",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeoDarkNavy.copy(alpha = 0.7f),
                        letterSpacing = 0.5.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Products List
                    products.forEach { draft ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Item Name Input with explicit visible dark text
                            OutlinedTextField(
                                value = draft.name,
                                onValueChange = { newName ->
                                    products = products.map { if (it.id == draft.id) it.copy(name = newName) else it }
                                },
                                placeholder = {
                                    Text(
                                        "Item name (e.g. Notebook)",
                                        color = NeoDarkNavy.copy(alpha = 0.4f),
                                        fontSize = 13.sp
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1.6f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = NeoDarkNavy,
                                    unfocusedTextColor = NeoDarkNavy,
                                    focusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                                    unfocusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                                    focusedBorderColor = NeoBorder,
                                    unfocusedBorderColor = NeoDarkNavy.copy(alpha = 0.3f),
                                    focusedContainerColor = NeoWhite,
                                    unfocusedContainerColor = NeoWhite
                                )
                            )

                            // Circular Minus / Qty / Plus Buttons
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clickable {
                                            if (draft.quantity > 1) {
                                                products = products.map { if (it.id == draft.id) it.copy(quantity = it.quantity - 1) else it }
                                            } else if (products.size > 1) {
                                                products = products.filterNot { it.id == draft.id }
                                            }
                                        },
                                    shape = CircleShape,
                                    color = NeoWhite,
                                    border = BorderStroke(2.dp, NeoDarkNavy)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(14.dp), tint = NeoDarkNavy)
                                    }
                                }

                                Text(
                                    text = "${draft.quantity}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = NeoDarkNavy,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )

                                Surface(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clickable {
                                            products = products.map { if (it.id == draft.id) it.copy(quantity = it.quantity + 1) else it }
                                        },
                                    shape = CircleShape,
                                    color = NeoWhite,
                                    border = BorderStroke(2.dp, NeoDarkNavy)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = NeoDarkNavy)
                                    }
                                }
                            }

                            // Price Input field with visible dark text
                            OutlinedTextField(
                                value = if (draft.estimatedPrice > 0) draft.estimatedPrice.toString() else "",
                                onValueChange = { priceStr ->
                                    val priceInt = priceStr.filter { it.isDigit() }.toIntOrNull() ?: 0
                                    products = products.map { if (it.id == draft.id) it.copy(estimatedPrice = priceInt) else it }
                                },
                                placeholder = { Text("₹ Price", color = NeoDarkNavy.copy(alpha = 0.4f), fontSize = 12.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(0.9f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = NeoDarkNavy,
                                    unfocusedTextColor = NeoDarkNavy,
                                    focusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                                    unfocusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                                    focusedBorderColor = NeoBorder,
                                    unfocusedBorderColor = NeoDarkNavy.copy(alpha = 0.3f),
                                    focusedContainerColor = NeoWhite,
                                    unfocusedContainerColor = NeoWhite
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // + Add Item Button (Dashed Border)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                products = products + DraftProduct(id = nextId, name = "", quantity = 1, estimatedPrice = 0)
                                nextId++
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = NeoWhite,
                        border = BorderStroke(2.dp, NeoDarkNavy)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+ Add item",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = NeoDarkNavy
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    NeoDottedLine()
                    Spacer(modifier = Modifier.height(14.dp))

                    // RUNNER TIP Header & Presets
                    Text(
                        text = "RUNNER TIP",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeoDarkNavy.copy(alpha = 0.7f),
                        letterSpacing = 0.5.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        tipPresets.forEach { tip ->
                            val isSelected = selectedTip == tip
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedTip = tip },
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) NeoYellow else NeoWhite,
                                border = BorderStroke(2.dp, NeoDarkNavy)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "₹$tip",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = NeoDarkNavy
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    NeoDottedLine()
                    Spacer(modifier = Modifier.height(14.dp))

                    // Delivery Location Row
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Coral Red Circle Icon
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF7052))
                                .border(2.dp, NeoDarkNavy, CircleShape)
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = deliveryLocation,
                                onValueChange = { deliveryLocation = it },
                                placeholder = {
                                    Text("Delivery Location (e.g. Block C, Room 214)", color = NeoDarkNavy.copy(alpha = 0.4f), fontSize = 12.sp)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = NeoDarkNavy,
                                    unfocusedTextColor = NeoDarkNavy,
                                    focusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                                    unfocusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                                    focusedBorderColor = NeoBorder,
                                    unfocusedBorderColor = NeoDarkNavy.copy(alpha = 0.3f),
                                    focusedContainerColor = NeoWhite,
                                    unfocusedContainerColor = NeoWhite
                                )
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedTextField(
                                value = deliveryInstructions,
                                onValueChange = { deliveryInstructions = it },
                                placeholder = {
                                    Text("Instructions (e.g. Call on arrival)", color = NeoDarkNavy.copy(alpha = 0.4f), fontSize = 11.sp)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = NeoDarkNavy,
                                    unfocusedTextColor = NeoDarkNavy,
                                    focusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                                    unfocusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                                    focusedBorderColor = NeoBorder,
                                    unfocusedBorderColor = NeoDarkNavy.copy(alpha = 0.3f),
                                    focusedContainerColor = NeoWhite,
                                    unfocusedContainerColor = NeoWhite
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    NeoDottedLine()
                    Spacer(modifier = Modifier.height(14.dp))

                    // TOTAL PAYABLE Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TOTAL PAYABLE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeoDarkNavy.copy(alpha = 0.7f),
                            letterSpacing = 0.5.sp
                        )

                        Text(
                            text = "₹$totalPayable",
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeoDarkNavy
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Coral Red Action Button "Post this run →"
            NeoButton(
                onClick = {
                    when {
                        validItems.isEmpty() -> localError = "Please enter at least one product name"
                        deliveryLocation.isBlank() -> localError = "Please enter delivery location"
                        else -> {
                            localError = null
                            onSubmit(
                                CreateRequestRequest(
                                    runId = run?.id,
                                    shopName = storeName,
                                    shopLat = shop?.lat ?: run?.lat,
                                    shopLng = shop?.lng ?: run?.lng,
                                    items = validItems,
                                    item = validItems.joinToString(", ") { "${it.quantity}x ${it.name}" },
                                    tip = selectedTip,
                                    estimatedCost = estimatedProductCost,
                                    deliveryLocation = deliveryLocation.trim(),
                                    deliveryInstructions = deliveryInstructions.trim().ifBlank { null },
                                    paymentMethod = paymentMethod
                                )
                            )
                        }
                    }
                },
                containerColor = Color(0xFFFF7052),
                contentColor = Color.White,
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Post this run ➔",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
            }

            val shownError = localError ?: errorMessage
            if (!shownError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = shownError,
                    color = Color(0xFFDC2626),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
