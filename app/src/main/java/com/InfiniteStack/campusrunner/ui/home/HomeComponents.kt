package com.InfiniteStack.campusrunner.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.InfiniteStack.campusrunner.data.CampusLocationConfig
import com.InfiniteStack.campusrunner.data.CampusShop
import com.InfiniteStack.campusrunner.data.remote.RunDto
import com.InfiniteStack.campusrunner.ui.components.*
import com.InfiniteStack.campusrunner.ui.theme.*

@Composable
fun HomeHeader(
    firstName: String,
    locationStatus: String,
    hasRealLocation: Boolean,
    showMapView: Boolean,
    unreadCount: Int,
    activeRunnersCount: Int,
    onToggleMapView: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenLiveRunners: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "DELIVER TO",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = NeoDarkNavy.copy(alpha = 0.7f),
                letterSpacing = 0.5.sp
            )
            Text(
                text = locationStatus.ifBlank { "Hostel Block C" },
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = NeoDarkNavy,
                maxLines = 1
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            // "X RUNNERS LIVE" Badge (Clickable)
            val pillText = when (activeRunnersCount) {
                1 -> "1 RUNNER LIVE"
                else -> "$activeRunnersCount RUNNERS LIVE"
            }
            val pillColor = if (activeRunnersCount > 0) NeoGreen else NeoYellow
            NeoPill(
                text = pillText,
                containerColor = pillColor,
                contentColor = NeoDarkNavy,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .clickable(onClick = onOpenLiveRunners)
            )

            IconButton(onClick = onToggleMapView) {
                Icon(
                    imageVector = if (showMapView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.Map,
                    contentDescription = "Toggle Map View",
                    tint = NeoDarkNavy
                )
            }
            IconButton(onClick = onOpenNotifications) {
                BadgedBox(
                    badge = {
                        if (unreadCount > 0) {
                            Badge(containerColor = Color(0xFFFF5232), contentColor = Color.White) {
                                Text("$unreadCount", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                ) {
                    Icon(
                        Icons.Default.Notifications,
                        contentDescription = "Notifications",
                        tint = NeoDarkNavy
                    )
                }
            }
        }
    }
}

@Composable
fun LocationWarningBanner(
    needsPermission: Boolean,
    onActionClick: () -> Unit
) {
    NeoCard(containerColor = NeoYellow) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (needsPermission) "Enable location permission for distance calculations" else "Turn on GPS for live campus location",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = NeoDarkNavy,
                modifier = Modifier.weight(1f)
            )
            Surface(
                modifier = Modifier.clickable(onClick = onActionClick),
                shape = RoundedCornerShape(50),
                color = NeoWhite,
                border = BorderStroke(2.dp, NeoDarkNavy)
            ) {
                Text(
                    text = if (needsPermission) "Allow" else "Enable",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NeoDarkNavy,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun HomeSearchAndCategories(
    searchQuery: String,
    categories: List<String>,
    selectedCategory: String,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit
) {
    Column {
        // Main stacked title (Image 3)
        Text(
            text = "What do you\nneed today?",
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            color = NeoDarkNavy,
            lineHeight = 34.sp,
            letterSpacing = (-0.5).sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Search Bar with thick border (Image 3)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text("Search shops", color = NeoDarkNavy.copy(alpha = 0.5f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
            },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = NeoDarkNavy)
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = NeoDarkNavy,
                unfocusedTextColor = NeoDarkNavy,
                cursorColor = NeoDarkNavy,
                focusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.5f),
                unfocusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.5f),
                focusedBorderColor = NeoBorder,
                unfocusedBorderColor = NeoBorder,
                focusedContainerColor = NeoWhite,
                unfocusedContainerColor = NeoWhite
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Category Filter Chips (Image 3)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(categories) { category ->
                val isSelected = selectedCategory == category
                Surface(
                    modifier = Modifier.clickable { onCategorySelected(category) },
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) NeoDarkNavy else NeoWhite,
                    border = BorderStroke(2.dp, NeoDarkNavy)
                ) {
                    Text(
                        text = category,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                        color = if (isSelected) Color.White else NeoDarkNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun RunnerModeCard(
    myRun: RunDto?,
    onGoOnline: () -> Unit,
    onGoOffline: (String) -> Unit
) {
    if (myRun == null) {
        NeoCard(containerColor = NeoYellow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Runner Mode: OFF",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = NeoDarkNavy
                    )
                    Text(
                        text = "At a campus shop? Go online & earn rewards",
                        fontSize = 12.sp,
                        color = NeoDarkNavy.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Medium
                    )
                }
                Surface(
                    modifier = Modifier.clickable(onClick = onGoOnline),
                    shape = RoundedCornerShape(14.dp),
                    color = NeoBlue,
                    border = BorderStroke(2.dp, NeoDarkNavy)
                ) {
                    Text(
                        text = "Go Online",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    } else {
        NeoCard(containerColor = NeoGreen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Runner Mode: ON · ${myRun.storeName}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = NeoDarkNavy
                    )
                    Text(
                        text = "Sharing live campus location",
                        fontSize = 12.sp,
                        color = NeoDarkNavy.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    modifier = Modifier.clickable { onGoOffline(myRun.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFF5232),
                    border = BorderStroke(2.dp, NeoDarkNavy)
                ) {
                    Text(
                        text = "Go Offline",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MapPreviewCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    // Stylized Neo-Brutalist Map graphic matching Image 3
    NeoCard(
        containerColor = Color(0xFFD1FAE5), // Mint pastel background
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            // Grid background pattern
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gridSpacing = 24.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    drawLine(color = Color(0xFFA7F3D0), start = Offset(x, 0f), end = Offset(x, size.height), strokeWidth = 1.dp.toPx())
                    x += gridSpacing
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(color = Color(0xFFA7F3D0), start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    y += gridSpacing
                }

                // Dotted route line
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(0f, size.height * 0.7f)
                    cubicTo(size.width * 0.4f, size.height * 0.9f, size.width * 0.6f, size.height * 0.2f, size.width, size.height * 0.4f)
                }
                drawPath(
                    path = path,
                    color = NeoDarkNavy,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 3.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 8.dp.toPx()), 0f)
                    )
                )

                // Shop markers (Orange rounded squares)
                val m1 = Offset(size.width * 0.2f, size.height * 0.35f)
                val m2 = Offset(size.width * 0.6f, size.height * 0.7f)
                val m3 = Offset(size.width * 0.82f, size.height * 0.32f)

                listOf(m1, m2, m3).forEach { center ->
                    val sqSize = 22.dp.toPx()
                    drawRoundRect(
                        color = Color(0xFFFF7052),
                        topLeft = Offset(center.x - sqSize / 2, center.y - sqSize / 2),
                        size = androidx.compose.ui.geometry.Size(sqSize, sqSize),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRoundRect(
                        color = NeoDarkNavy,
                        topLeft = Offset(center.x - sqSize / 2, center.y - sqSize / 2),
                        size = androidx.compose.ui.geometry.Size(sqSize, sqSize),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                    )
                }

                // Runner circles (Blue node)
                val r1 = Offset(size.width * 0.38f, size.height * 0.72f)
                val r2 = Offset(size.width * 0.72f, size.height * 0.45f)
                listOf(r1, r2).forEach { center ->
                    drawCircle(color = NeoWhite, radius = 9.dp.toPx(), center = center)
                    drawCircle(color = NeoDarkNavy, radius = 9.dp.toPx(), center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
                    drawCircle(color = NeoBlue, radius = 4.dp.toPx(), center = center)
                }
            }
        }
    }
}

@Composable
fun ShopAndRunnerList(
    shops: List<CampusShop>,
    runs: List<RunDto>,
    myRun: RunDto?,
    savedStoreNames: Set<String>,
    onToggleSave: (CampusShop) -> Unit,
    onInspectShop: (CampusShop) -> Unit,
    onSelectShop: (CampusShop) -> Unit,
    onSelectRun: (RunDto) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MapPreviewCard(onClick = {})
        }

        if (shops.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No shops match this filter.", color = NeoDarkNavy.copy(alpha = 0.6f), fontWeight = FontWeight.Bold)
                }
            }
        } else {
            items(shops) { shop ->
                val cardColor = when {
                    shop.category.contains("grocery", ignoreCase = true) || shop.name.contains("mart", ignoreCase = true) -> NeoGreen
                    shop.category.contains("food", ignoreCase = true) || shop.name.contains("canteen", ignoreCase = true) -> NeoCoral
                    else -> NeoPurple
                }
                CampusShopCard(
                    shop = shop,
                    containerColor = cardColor,
                    isSaved = savedStoreNames.contains(shop.name),
                    onClick = { onInspectShop(shop) },
                    onToggleSave = { onToggleSave(shop) },
                    onBuyForMe = { onSelectShop(shop) }
                )
            }
        }
    }
}

@Composable
private fun CampusShopCard(
    shop: CampusShop,
    containerColor: Color,
    isSaved: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    onBuyForMe: () -> Unit
) {
    // Matching Image 3 Neo-Brutalist shop card layout
    NeoCard(
        containerColor = containerColor,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shop.name,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NeoDarkNavy,
                    letterSpacing = (-0.5).sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${shop.category.uppercase()}  ·  OPEN",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeoDarkNavy.copy(alpha = 0.8f),
                    letterSpacing = 0.5.sp
                )
            }

            // Distance Pill Badge (Image 3 - e.g. 120m / 240m)
            Surface(
                shape = RoundedCornerShape(50),
                color = NeoWhite,
                border = BorderStroke(2.dp, NeoDarkNavy),
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = CampusLocationConfig.formatDistance(shop.distanceMeters),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeoDarkNavy
                    )
                }
            }
        }
    }
}
