package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.auth.GoogleAuthHelper
import com.example.data.LocalProRepository
import com.example.data.UiState
import com.example.data.WorkspaceMode
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.BookingPageScreen
import com.example.ui.screens.BookingTrackingScreen
import com.example.ui.screens.CustomerBookingsListScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.CustomerProfileScreen
import com.example.ui.screens.CustomerSupportScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PaymentPageScreen
import com.example.ui.screens.ProviderDashboardScreen
import com.example.ui.screens.ProviderProfileScreen
import com.example.ui.screens.SearchResultsScreen
import com.example.ui.screens.ServiceCategoriesScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WelcomeAndAuthScreen
import com.example.ui.theme.LocalProTheme
import com.example.viewmodel.LocalProViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

object Routes {
    const val HOME = "route_home"
    const val CATEGORIES = "route_categories"
    const val SEARCH = "route_search"
    const val PROVIDER_PROFILE = "route_provider_profile/{providerId}"
    const val BOOKING = "route_booking"
    const val PAYMENT = "route_payment"
    const val BOOKINGS = "route_bookings"
    const val TRACKING = "route_tracking/{bookingId}"
    const val PROFILE = "route_profile"
    const val PROVIDER_DASHBOARD = "route_provider_dashboard"
    const val ADMIN_DASHBOARD = "route_admin_dashboard"
    const val NOTIFICATIONS = "route_notifications"
    const val SUPPORT = "route_support"

    fun providerProfile(providerId: String) = "route_provider_profile/$providerId"
    fun tracking(bookingId: String) = "route_tracking/$bookingId"
}

private data class NavDest(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun LocalProRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var splashResolved by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        GoogleAuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
                splashResolved = true
            },
            onUnauthenticated = {
                splashResolved = true
            },
            scope = scope
        )
        delay(900)
        splashResolved = true
    }

    val user = currentUser
    if (!splashResolved) {
        LocalProTheme(darkTheme = false) {
            SplashScreen()
        }
    } else if (user == null) {
        LocalProTheme(darkTheme = false) {
            WelcomeAndAuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        val uid = user.uid
        val email = user.email.orEmpty()
        val displayName = user.displayName.orEmpty().ifBlank { email.substringBefore("@").ifBlank { "LocalPro User" } }
        val isAdmin = GoogleAuthHelper.isBootstrappedAdmin(user)

        key(uid) {
            val viewModel: LocalProViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        LocalProViewModel(
                            repository = LocalProRepository(db),
                            currentUserId = uid,
                            currentUserEmail = email,
                            currentUserName = displayName,
                            isAdminUser = isAdmin
                        )
                    }
                }
            )
            val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
            val darkMode = (profileState as? UiState.Success)?.data?.darkMode ?: false

            LocalProTheme(darkTheme = darkMode) {
                AuthenticatedMarketplaceShell(
                    viewModel = viewModel,
                    onSignOut = {
                        GoogleAuthHelper.signOut(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = { currentUser = null }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedMarketplaceShell(
    viewModel: LocalProViewModel,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val topDestinations = remember(viewModel.isAdminUser) {
        buildList {
            add(NavDest(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"))
            add(NavDest(Routes.SEARCH, "Explore", Icons.Rounded.Search, Icons.Outlined.Search, "nav_explore"))
            add(NavDest(Routes.BOOKINGS, "Bookings", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_bookings"))
            add(NavDest(Routes.PROVIDER_DASHBOARD, "Provider", Icons.Rounded.Handyman, Icons.Outlined.Handyman, "nav_provider"))
            if (viewModel.isAdminUser) {
                add(NavDest(Routes.ADMIN_DASHBOARD, "Admin", Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin"))
            }
            add(NavDest(Routes.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"))
        }
    }

    val topRoutes = remember(topDestinations) { topDestinations.map { it.route }.toSet() }
    val showPrimaryNav = currentRoute in topRoutes

    val navigateTopLevel: (String) -> Unit = { route ->
        when (route) {
            Routes.PROVIDER_DASHBOARD -> viewModel.setWorkspaceMode(WorkspaceMode.PROVIDER)
            Routes.ADMIN_DASHBOARD -> viewModel.setWorkspaceMode(WorkspaceMode.ADMIN)
            else -> viewModel.setWorkspaceMode(WorkspaceMode.CUSTOMER)
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showPrimaryNav && !useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        // Keep bottom nav clean (max 5 items on compact phones; Admin is accessible via Profile or Rail)
                        val compactDests = if (topDestinations.size > 5) {
                            listOf(
                                topDestinations[0], // Home
                                topDestinations[1], // Explore
                                topDestinations[2], // Bookings
                                topDestinations[4], // Admin
                                topDestinations[5]  // Profile (has Provider switch)
                            )
                        } else {
                            topDestinations
                        }
                        compactDests.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showPrimaryNav && useNavRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 960.dp).fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME
                        ) {
                            composable(Routes.HOME) {
                                CustomerHomeScreen(
                                    viewModel = viewModel,
                                    onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                                    onOpenSearch = { catId ->
                                        viewModel.selectCategoryFilter(catId)
                                        navigateTopLevel(Routes.SEARCH)
                                    },
                                    onOpenProvider = { provider ->
                                        navController.navigate(Routes.providerProfile(provider.id))
                                    },
                                    onOpenBooking = { booking ->
                                        navController.navigate(Routes.tracking(booking.id))
                                    },
                                    onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                    onOpenSupport = { navController.navigate(Routes.SUPPORT) }
                                )
                            }

                            composable(Routes.CATEGORIES) {
                                ServiceCategoriesScreen(
                                    viewModel = viewModel,
                                    onSelectCategory = { catId ->
                                        viewModel.selectCategoryFilter(catId)
                                        navigateTopLevel(Routes.SEARCH)
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.SEARCH) {
                                SearchResultsScreen(
                                    viewModel = viewModel,
                                    onOpenProvider = { provider ->
                                        navController.navigate(Routes.providerProfile(provider.id))
                                    }
                                )
                            }

                            composable(
                                route = Routes.PROVIDER_PROFILE,
                                arguments = listOf(navArgument("providerId") { type = NavType.StringType })
                            ) { entry ->
                                val providerId = entry.arguments?.getString("providerId").orEmpty()
                                val approvedState by viewModel.approvedProviders.collectAsStateWithLifecycle()
                                val myProvState by viewModel.myProviders.collectAsStateWithLifecycle()
                                val provider = ((approvedState as? UiState.Success)?.data.orEmpty() +
                                    (myProvState as? UiState.Success)?.data.orEmpty())
                                    .firstOrNull { it.id == providerId }
                                if (provider != null) {
                                    ProviderProfileScreen(
                                        provider = provider,
                                        viewModel = viewModel,
                                        onBookService = { prov, offering ->
                                            viewModel.startBookingDraft(prov, offering)
                                            navController.navigate(Routes.BOOKING)
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                } else {
                                    com.example.ui.components.CenteredLoading("Loading provider profile...")
                                }
                            }

                            composable(Routes.BOOKING) {
                                BookingPageScreen(
                                    viewModel = viewModel,
                                    onProceedToPayment = { navController.navigate(Routes.PAYMENT) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.PAYMENT) {
                                PaymentPageScreen(
                                    viewModel = viewModel,
                                    onBookingConfirmed = { bookingId ->
                                        navController.navigate(Routes.tracking(bookingId)) {
                                            popUpTo(Routes.HOME) { inclusive = false }
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.BOOKINGS) {
                                CustomerBookingsListScreen(
                                    viewModel = viewModel,
                                    onSelectBooking = { booking ->
                                        navController.navigate(Routes.tracking(booking.id))
                                    }
                                )
                            }

                            composable(
                                route = Routes.TRACKING,
                                arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
                            ) { entry ->
                                val bookingId = entry.arguments?.getString("bookingId").orEmpty()
                                BookingTrackingScreen(
                                    bookingId = bookingId,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.PROFILE) {
                                CustomerProfileScreen(
                                    viewModel = viewModel,
                                    onOpenProvider = { provider ->
                                        navController.navigate(Routes.providerProfile(provider.id))
                                    },
                                    onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                    onOpenSupport = { navController.navigate(Routes.SUPPORT) },
                                    onSwitchWorkspace = { mode ->
                                        when (mode) {
                                            WorkspaceMode.PROVIDER -> navigateTopLevel(Routes.PROVIDER_DASHBOARD)
                                            WorkspaceMode.ADMIN -> navigateTopLevel(Routes.ADMIN_DASHBOARD)
                                            WorkspaceMode.CUSTOMER -> navigateTopLevel(Routes.HOME)
                                        }
                                    },
                                    onSignOut = onSignOut
                                )
                            }

                            composable(Routes.PROVIDER_DASHBOARD) {
                                ProviderDashboardScreen(
                                    viewModel = viewModel,
                                    onOpenBookingChat = { booking ->
                                        navController.navigate(Routes.tracking(booking.id))
                                    },
                                    onSwitchToCustomer = { navigateTopLevel(Routes.HOME) }
                                )
                            }

                            composable(Routes.ADMIN_DASHBOARD) {
                                AdminDashboardScreen(
                                    viewModel = viewModel,
                                    onSwitchToCustomer = { navigateTopLevel(Routes.HOME) }
                                )
                            }

                            composable(Routes.NOTIFICATIONS) {
                                NotificationsScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.SUPPORT) {
                                CustomerSupportScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
