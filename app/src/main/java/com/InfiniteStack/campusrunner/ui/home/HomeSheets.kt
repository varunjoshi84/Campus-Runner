package com.InfiniteStack.campusrunner.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.InfiniteStack.campusrunner.data.CampusLocationConfig
import com.InfiniteStack.campusrunner.data.CampusShop
import com.InfiniteStack.campusrunner.data.remote.NotificationDto
import com.InfiniteStack.campusrunner.data.remote.RunDto
import com.InfiniteStack.campusrunner.ui.components.*
import com.InfiniteStack.campusrunner.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopDetailBottomSheet(
    shop: CampusShop,
    runs: List<RunDto>,
    myRun: RunDto?,
    onDismiss: () -> Unit,
    onSelectRunner: (RunDto) -> Unit,
    onBuyForMe: (CampusShop) -> Unit
) {
    val nearbyRunners = remember(shop, runs, myRun) {
        runs.filter { it.id != myRun?.id && it.runnerId != myRun?.runnerId }
            .map { run ->
                val dist = CampusLocationConfig.distanceMeters(shop.lat, shop.lng, run.lat, run.lng)
                run to dist
            }
            .sortedBy { it.second }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(shop.name, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "${shop.category} · ${shop.address ?: "LPU Campus"} · ${CampusLocationConfig.formatDistance(shop.distanceMeters)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Nearby Runners (${nearbyRunners.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (nearbyRunners.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No active runners right at this shop yet. You can still post a Buy For Me request and nearby runners will be notified.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(nearbyRunners) { (run, distFromShop) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = run.runnerName ?: "Campus Runner",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "At ${run.storeName} · ${CampusLocationConfig.formatDistance(distFromShop)} from shop",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onSelectRunner(run) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Request", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { onBuyForMe(shop) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Buy For Me from this Shop", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RunnerDetailBottomSheet(
    run: RunDto,
    onDismiss: () -> Unit,
    onRequestFromRunner: (RunDto) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(run.runnerName ?: "Campus Runner", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Currently at ${run.storeName} · ${CampusLocationConfig.formatDistance(run.distanceMeters)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { onRequestFromRunner(run) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Request Item from Runner", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsBottomSheet(
    notifications: List<NotificationDto>,
    onDismiss: () -> Unit,
    onMarkAllRead: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notifications", style = MaterialTheme.typography.titleLarge)
                if (notifications.isNotEmpty()) {
                    TextButton(onClick = onMarkAllRead) {
                        Text("Mark all read")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No notifications yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notifications) { n ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (n.isRead) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(n.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(n.body, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveRunnersSheet(
    runs: List<RunDto>,
    myRun: RunDto?,
    onDismiss: () -> Unit,
    onSelectRunner: (RunDto) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = NeoBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live Campus Runners",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NeoDarkNavy
                )
                NeoPill(
                    text = "${runs.size} ACTIVE",
                    containerColor = if (runs.isNotEmpty()) NeoGreen else NeoYellow,
                    contentColor = NeoDarkNavy
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (runs.isEmpty()) {
                NeoCard(containerColor = NeoWhite) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No active runners on campus right now.",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeoDarkNavy
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "At a campus shop? Toggle Runner Mode ON from the Home tab to start receiving request bounties!",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = NeoDarkNavy.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(runs) { run ->
                        val isMyRun = myRun?.id == run.id || myRun?.runnerId == run.runnerId
                        NeoCard(containerColor = NeoWhite) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = NeoYellow,
                                        border = BorderStroke(2.dp, NeoDarkNavy),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = (run.runnerName ?: "RN").take(2).uppercase(),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp,
                                                color = NeoDarkNavy
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = run.runnerName ?: "Campus Runner",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = NeoDarkNavy
                                        )
                                        Text(
                                            text = "At ${run.storeName}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NeoDarkNavy.copy(alpha = 0.7f)
                                        )
                                    }
                                }

                                if (!isMyRun) {
                                    Surface(
                                        modifier = Modifier.clickable { onSelectRunner(run) },
                                        shape = RoundedCornerShape(50),
                                        color = NeoGreen,
                                        border = BorderStroke(2.dp, NeoDarkNavy)
                                    ) {
                                        Text(
                                            text = "Request Item",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = NeoDarkNavy,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                } else {
                                    NeoPill(text = "You", containerColor = NeoYellow, contentColor = NeoDarkNavy)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun StartRunSheet(
    shops: List<CampusShop>,
    errorMessage: String? = null,
    isStarting: Boolean = false,
    onDismiss: () -> Unit,
    onStart: (String, Double, Double) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredStores = shops.filter {
        it.name.contains(searchQuery, ignoreCase = true) || it.category.contains(searchQuery, ignoreCase = true)
    }

    NeoDialog(onDismissRequest = onDismiss) {
        Text(
            text = "Select Your Current Shop",
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = NeoDarkNavy
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Choose the campus shop you're at to go online as a runner:",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = NeoDarkNavy.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search shop or block...", color = NeoDarkNavy.copy(alpha = 0.4f), fontSize = 13.sp) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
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

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(errorMessage, color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        if (isStarting) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = NeoDarkNavy)
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredStores) { shop ->
                NeoCard(
                    containerColor = NeoWhite,
                    onClick = { if (!isStarting) onStart(shop.name, shop.lat, shop.lng) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(NeoYellow)
                                .border(1.5.dp, NeoDarkNavy, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = NeoDarkNavy,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(shop.name, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = NeoDarkNavy)
                            Text(shop.category, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeoDarkNavy.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onDismiss),
            shape = RoundedCornerShape(50),
            color = NeoWhite,
            border = BorderStroke(2.dp, NeoDarkNavy)
        ) {
            Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                Text("Cancel", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
            }
        }
    }
}
