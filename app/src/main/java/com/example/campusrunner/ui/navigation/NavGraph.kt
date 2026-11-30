package com.example.campusrunner.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.example.campusrunner.AppContainer
import com.example.campusrunner.BuildConfig
import com.example.campusrunner.data.ThemeMode
import com.example.campusrunner.data.remote.SessionEvents
import com.example.campusrunner.location.RunnerLocationService
import com.example.campusrunner.ui.auth.LoginScreen
import com.example.campusrunner.ui.home.HomeScreen
import com.example.campusrunner.ui.onboarding.OnboardingScreen
import com.example.campusrunner.ui.requests.RequestsScreen
import com.example.campusrunner.ui.runs.RunsScreen
import com.example.campusrunner.ui.splash.SplashScreen
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Splash : Screen("splash", "Splash", Icons.Default.Home)
    object Onboarding : Screen("onboarding", "Onboarding", Icons.Default.Home)
    object Login : Screen("login", "Login", Icons.Default.Person)
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Requests : Screen("requests", "Orders", Icons.Default.ReceiptLong)
    object Runs : Screen("runs", "Runs", Icons.Default.DirectionsRun)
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
                popUpTo(0) { inclusive = true }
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
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    bottomNavItems.forEach { screen ->
                        NavigationBarItem(
                            icon = { Icon(screen.icon, contentDescription = screen.title) },
                            label = { Text(screen.title, fontSize = 11.sp) },
                            selected = currentRoute == screen.route,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            onClick = {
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
                        )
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
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}

data class ProfileMenuItem(val title: String, val icon: ImageVector)

@Composable
fun ProfileScreen(
    container: AppContainer,
    navController: NavController,
    onLoggedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var userName by remember { mutableStateOf(container.tokenStore.userName ?: "Campus Student") }
    var userEmail by remember { mutableStateOf(container.tokenStore.userEmail ?: "") }
    var userPhone by remember { mutableStateOf(container.tokenStore.userPhone ?: "") }
    val currentTheme by container.tokenStore.themeMode.collectAsState()

    var showEditDialog by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf(userName) }
    var editPhone by remember { mutableStateOf(userPhone) }
    var editError by remember { mutableStateOf<String?>(null) }

    var showSettingsDialog by remember { mutableStateOf(false) }
    var showSavedStoresDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        container.authRepository.getProfile().onSuccess { u ->
            userName = u.name
            userEmail = u.email
            userPhone = u.phone ?: ""
        }
    }

    val menuItems = listOf(
        ProfileMenuItem("My Runs", Icons.Default.DirectionsRun),
        ProfileMenuItem("My Requests", Icons.Default.ReceiptLong),
        ProfileMenuItem("Saved Shops", Icons.Default.Bookmark),
        ProfileMenuItem("Settings", Icons.Default.Settings),
        ProfileMenuItem("Help & Support", Icons.AutoMirrored.Filled.Help)
    )

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Profile", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = MaterialTheme.colorScheme.onBackground)
                IconButton(onClick = {
                    editName = userName
                    editPhone = userPhone
                    editError = null
                    showEditDialog = true
                }) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = MaterialTheme.colorScheme.onBackground)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = userName.trim().firstOrNull()?.uppercase() ?: "S",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(userName, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    if (userEmail.isNotBlank()) {
                        Text(userEmail, fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                    }
                    if (userPhone.isNotBlank()) {
                        Text(userPhone, fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(menuItems) { item ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (item.title) {
                                    "My Requests" -> navController.navigate(Screen.Requests.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                    "My Runs" -> navController.navigate(Screen.Runs.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                    "Saved Shops" -> showSavedStoresDialog = true
                                    "Settings" -> showSettingsDialog = true
                                    "Help & Support" -> showHelpDialog = true
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(item.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(item.title, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                            }
                            Text("›", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    scope.launch {
                        container.runRepository.goOffline()
                        RunnerLocationService.stop(context)
                        container.authRepository.logout()
                        onLoggedOut()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = editPhone, onValueChange = { editPhone = it }, label = { Text("Phone Number") }, singleLine = true)
                    if (editError != null) {
                        Text(editError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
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
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Settings & Theme") },
            text = {
                Column {
                    Text("Appearance", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    listOf(
                        ThemeMode.SYSTEM to "System Default",
                        ThemeMode.LIGHT to "Light Mode",
                        ThemeMode.DARK to "Dark Mode"
                    ).forEach { (mode, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { container.tokenStore.setThemeMode(mode) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = currentTheme == mode, onClick = { container.tokenStore.setThemeMode(mode) })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("API: ${BuildConfig.API_BASE_URL}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { Button(onClick = { showSettingsDialog = false }) { Text("Done") } }
        )
    }

    if (showSavedStoresDialog) {
        val saved = container.tokenStore.savedStoreNames.toList().sorted()
        AlertDialog(
            onDismissRequest = { showSavedStoresDialog = false },
            title = { Text("Saved Shops") },
            text = {
                if (saved.isEmpty()) {
                    Text("Tap the bookmark icon on any shop on the Home screen to save it here.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        saved.forEach { Text("• $it") }
                    }
                }
            },
            confirmButton = { Button(onClick = { showSavedStoresDialog = false }) { Text("Close") } }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Help & Support") },
            text = {
                Text("Need help with an order or runner verification? Contact support@campusrunner.app.")
            },
            confirmButton = { Button(onClick = { showHelpDialog = false }) { Text("OK") } }
        )
    }
}
