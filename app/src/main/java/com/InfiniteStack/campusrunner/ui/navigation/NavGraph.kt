package com.InfiniteStack.campusrunner.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.InfiniteStack.campusrunner.AppContainer
import com.InfiniteStack.campusrunner.BuildConfig
import com.InfiniteStack.campusrunner.data.remote.SessionEvents
import com.InfiniteStack.campusrunner.location.RunnerLocationService
import com.InfiniteStack.campusrunner.notification.NotificationHelper
import com.InfiniteStack.campusrunner.ui.auth.LoginScreen
import com.InfiniteStack.campusrunner.ui.components.*
import com.InfiniteStack.campusrunner.ui.home.HomeScreen
import com.InfiniteStack.campusrunner.ui.onboarding.OnboardingScreen
import com.InfiniteStack.campusrunner.ui.requests.RequestsScreen
import com.InfiniteStack.campusrunner.ui.runs.RunsScreen
import com.InfiniteStack.campusrunner.ui.splash.SplashScreen
import com.InfiniteStack.campusrunner.ui.theme.*
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Splash : Screen("splash", "Splash", Icons.Default.Home)
    object Onboarding : Screen("onboarding", "Onboarding", Icons.Default.Home)
    object Login : Screen("login", "Login", Icons.Default.Person)
    object Home : Screen("home", "Shops", Icons.Default.Storefront)
    object Requests : Screen("requests", "Orders", Icons.Default.Bookmark)
    object Runs : Screen("runs", "Runner", Icons.Default.Bolt)
    object Profile : Screen("profile", "Profile", Icons.Default.Person)
}

@Composable
fun NavGraph(container: AppContainer, modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val isLoggedIn = container.authRepository.isLoggedIn
    val startDestination = if (isLoggedIn) Screen.Home.route else Screen.Splash.route

    // Connect socket on session start & restore profile
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) {
            container.socketManager.connect()
            container.authRepository.getProfile()
        }
    }

    // Handle 401 token expiration globally
    LaunchedEffect(Unit) {
        SessionEvents.sessionExpired.collect {
            RunnerLocationService.stop(container.appContext)
            navController.navigate(Screen.Login.route) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    val bottomNavItems = listOf(
        Screen.Home,
        Screen.Requests,
        Screen.Runs,
        Screen.Profile
    )

    Scaffold(
        bottomBar = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route
            val showBottomNav = currentRoute in bottomNavItems.map { it.route }

            if (showBottomNav) {
                // Floating Neo-Brutalist Bottom Navigation Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        color = NeoDarkNavy,
                        contentColor = Color.White,
                        border = BorderStroke(2.5.dp, NeoBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            bottomNavItems.forEach { screen ->
                                val selected = currentRoute == screen.route
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(if (selected) NeoYellow else Color.Transparent)
                                        .clickable {
                                            if (currentRoute != screen.route) {
                                                navController.navigate(screen.route) {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = screen.icon,
                                            contentDescription = screen.title,
                                            tint = if (selected) NeoDarkNavy else Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = screen.title,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) NeoDarkNavy else Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Splash.route) {
                SplashScreen(
                    onNavigateNext = {
                        navController.navigate(Screen.Onboarding.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    onSkip = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    },
                    onNext = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Login.route) {
                LoginScreen(
                    authRepository = container.authRepository,
                    onLoggedIn = {
                        container.socketManager.connect()
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Home.route) {
                HomeScreen(
                    runRepository = container.runRepository,
                    requestRepository = container.requestRepository,
                    storeRepository = container.storeRepository,
                    notificationRepository = container.notificationRepository,
                    locationClient = container.locationClient,
                    tokenStore = container.tokenStore,
                    socketManager = container.socketManager,
                    onOrderCreated = {
                        navController.navigate(Screen.Requests.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable(Screen.Requests.route) {
                RequestsScreen(
                    requestRepository = container.requestRepository,
                    tokenStore = container.tokenStore,
                    socketManager = container.socketManager
                )
            }
            composable(Screen.Runs.route) {
                RunsScreen(
                    runRepository = container.runRepository,
                    requestRepository = container.requestRepository,
                    locationProvider = container.locationClient,
                    socketManager = container.socketManager,
                    onOpenTasks = {
                        navController.navigate(Screen.Requests.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable(Screen.Profile.route) {
                ProfileScreen(
                    container = container,
                    navController = navController,
                    onLoggedOut = {
                        RunnerLocationService.stop(container.appContext)
                        container.socketManager.disconnect()
                        navController.navigate(Screen.Login.route) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun ProfileScreen(
    container: AppContainer,
    navController: NavController,
    onLoggedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var userName by remember { mutableStateOf(container.tokenStore.userName ?: "Student") }
    var userEmail by remember { mutableStateOf(container.tokenStore.userEmail ?: "") }
    var userPhone by remember { mutableStateOf(container.tokenStore.userPhone ?: "") }

    var orderHistoryCount by remember { mutableIntStateOf(0) }
    var deliveryHistoryCount by remember { mutableIntStateOf(0) }

    var notificationsEnabled by remember { mutableStateOf(container.tokenStore.notificationsEnabled) }
    var showEditDialog by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf(userName) }
    var editPhone by remember { mutableStateOf(userPhone) }
    var editError by remember { mutableStateOf<String?>(null) }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        container.authRepository.getProfile().onSuccess { u ->
            userName = u.name
            userEmail = u.email
            if (!u.phone.isNullOrBlank()) userPhone = u.phone
        }

        // Fetch dynamic counts
        val myRequests = container.requestRepository.getMyRequests()
        orderHistoryCount = myRequests.size

        val runHistory = container.runRepository.getRunHistory().getOrNull()
        deliveryHistoryCount = runHistory?.completedDeliveries ?: 0
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .neoDotBackground()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // Header Avatar & Name Row (matching Image 1)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(NeoYellow)
                            .border(3.dp, NeoDarkNavy, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = userName.trim().firstOrNull()?.uppercase() ?: "S",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 32.sp,
                            color = NeoDarkNavy
                        )
                    }
                    // Red/Orange online dot
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(Color(0xFFFF5232))
                            .border(2.5.dp, NeoDarkNavy, CircleShape)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = userName,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeoDarkNavy,
                        letterSpacing = (-0.5).sp
                    )
                    if (userEmail.isNotBlank()) {
                        Text(
                            text = userEmail.uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeoDarkNavy.copy(alpha = 0.7f),
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Role Badges Row: [CUSTOMER] [RUNNER]
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeoPill(text = "Customer", containerColor = NeoGreen, contentColor = NeoDarkNavy)
                NeoPill(text = "Runner", containerColor = NeoPurple, contentColor = NeoDarkNavy)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // History Stat Cards (Image 1 - Dynamic numbers)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ORDER HISTORY Card
                NeoCard(
                    containerColor = NeoGreen,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "ORDER HISTORY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeoDarkNavy,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$orderHistoryCount",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeoDarkNavy
                        )
                    }
                }

                // DELIVERY HISTORY Card
                NeoCard(
                    containerColor = NeoPurple,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "DELIVERY HISTORY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeoDarkNavy,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$deliveryHistoryCount",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeoDarkNavy
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Account Details Card (Image 1)
            NeoCard(containerColor = NeoWhite) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ACCOUNT",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeoDarkNavy.copy(alpha = 0.7f),
                            letterSpacing = 0.5.sp
                        )
                        Surface(
                            modifier = Modifier.clickable {
                                editName = userName
                                editPhone = userPhone
                                editError = null
                                showEditDialog = true
                            },
                            shape = RoundedCornerShape(50),
                            color = NeoWhite,
                            border = BorderStroke(2.dp, NeoDarkNavy)
                        ) {
                            Text(
                                text = "Edit",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeoDarkNavy,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("NAME", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeoDarkNavy.copy(alpha = 0.6f))
                    Text(userName.ifBlank { "Not provided" }, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("PHONE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeoDarkNavy.copy(alpha = 0.6f))
                    Text(userPhone.ifBlank { "Not provided" }, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Push Notifications Toggle Card (Image 1 - Persisted & Active)
            val notifPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    NotificationHelper.showPushNotification(
                        context,
                        container.tokenStore,
                        "Push Notifications Enabled 🏃",
                        "You will now receive real-time order status and runner updates."
                    )
                }
            }

            NeoCard(containerColor = NeoWhite) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Push notifications",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeoDarkNavy
                    )
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = { checked ->
                            notificationsEnabled = checked
                            container.tokenStore.notificationsEnabled = checked
                            if (checked) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    NotificationHelper.showPushNotification(
                                        context,
                                        container.tokenStore,
                                        "Push Notifications Enabled 🏃",
                                        "You will now receive real-time order status and runner updates."
                                    )
                                }
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NeoDarkNavy,
                            checkedTrackColor = NeoGreen,
                            uncheckedThumbColor = NeoDarkNavy,
                            uncheckedTrackColor = Color(0xFFE5DDCB),
                            checkedBorderColor = NeoDarkNavy,
                            uncheckedBorderColor = NeoDarkNavy
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Log out Button (Matching Image 1 Original)
            NeoCard(
                containerColor = NeoWhite,
                onClick = {
                    scope.launch {
                        try {
                            container.runRepository.goOffline()
                        } catch (_: Exception) {}
                        RunnerLocationService.stop(context)
                        container.authRepository.logout()
                        onLoggedOut()
                    }
                }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Log out",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFDC2626)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Delete Account Button (Matching Neo-Brutalist Theme)
            NeoCard(
                containerColor = NeoWhite,
                onClick = {
                    deleteError = null
                    showDeleteDialog = true
                }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Delete Account",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFDC2626)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDeleteDialog) {
        NeoDialog(onDismissRequest = { if (!isDeletingAccount) showDeleteDialog = false }) {
            Text(
                text = "Delete Account?",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = NeoDarkNavy
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "This will permanently delete your profile, active/past runs, requests, and notifications. This action cannot be undone.",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = NeoDarkNavy.copy(alpha = 0.8f)
            )
            if (deleteError != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = deleteError!!,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFDC2626)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeoButton(
                    onClick = { showDeleteDialog = false },
                    enabled = !isDeletingAccount,
                    containerColor = NeoWhite,
                    contentColor = NeoDarkNavy,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
                }
                NeoButton(
                    onClick = {
                        isDeletingAccount = true
                        deleteError = null
                        scope.launch {
                            try {
                                container.runRepository.goOffline()
                            } catch (_: Exception) {}
                            val res = container.authRepository.deleteAccount()
                            isDeletingAccount = false
                            if (res.isSuccess) {
                                showDeleteDialog = false
                                RunnerLocationService.stop(context)
                                onLoggedOut()
                            } else {
                                deleteError = res.exceptionOrNull()?.message ?: "Failed to delete account"
                            }
                        }
                    },
                    enabled = !isDeletingAccount,
                    containerColor = Color(0xFFDC2626),
                    contentColor = Color.White,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (isDeletingAccount) "Deleting..." else "Delete",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }
    }

    if (showEditDialog) {
        NeoDialog(onDismissRequest = { showEditDialog = false }) {
            Text(
                text = "Edit Account Info",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = NeoDarkNavy
            )
            Spacer(modifier = Modifier.height(16.dp))

            Text("FULL NAME", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeoDarkNavy.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = editName,
                onValueChange = { editName = it },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = NeoDarkNavy,
                    unfocusedTextColor = NeoDarkNavy,
                    cursorColor = NeoDarkNavy,
                    focusedBorderColor = NeoBorder,
                    unfocusedBorderColor = NeoBorder,
                    focusedContainerColor = NeoWhite,
                    unfocusedContainerColor = NeoWhite
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text("PHONE NUMBER", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeoDarkNavy.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = editPhone,
                onValueChange = { editPhone = it },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = NeoDarkNavy,
                    unfocusedTextColor = NeoDarkNavy,
                    cursorColor = NeoDarkNavy,
                    focusedBorderColor = NeoBorder,
                    unfocusedBorderColor = NeoBorder,
                    focusedContainerColor = NeoWhite,
                    unfocusedContainerColor = NeoWhite
                )
            )

            if (editError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(editError!!, color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showEditDialog = false },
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
                        scope.launch {
                            val res = container.authRepository.updateProfile(editName.trim(), editPhone.trim())
                            if (res.isSuccess) {
                                val u = res.getOrNull()!!
                                userName = u.name
                                userPhone = u.phone ?: ""
                                showEditDialog = false
                            } else {
                                editError = res.exceptionOrNull()?.message ?: "Update failed"
                            }
                        }
                    },
                    containerColor = NeoYellow,
                    contentColor = NeoDarkNavy,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
                }
            }
        }
    }
}
