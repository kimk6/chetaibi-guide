package dz.chetaibi.guide

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dz.chetaibi.guide.ui.MainViewModel
import dz.chetaibi.guide.ui.components.DockNavItem
import dz.chetaibi.guide.ui.components.FloatingPillDock
import dz.chetaibi.guide.ui.i18n.stringsFor
import dz.chetaibi.guide.ui.screens.AnnouncementsArchiveScreen
import dz.chetaibi.guide.ui.screens.EmergencyScreen
import dz.chetaibi.guide.ui.screens.ExploreScreen
import dz.chetaibi.guide.ui.screens.FavoritesScreen
import dz.chetaibi.guide.ui.screens.HomeScreen
import dz.chetaibi.guide.ui.screens.MapScreen
import dz.chetaibi.guide.ui.screens.MoreHubScreen
import dz.chetaibi.guide.ui.screens.MunicipalityHeritageScreen
import dz.chetaibi.guide.ui.screens.NotificationsScreen
import dz.chetaibi.guide.ui.screens.OnboardingScreen
import dz.chetaibi.guide.ui.screens.PlaceDetailScreen
import dz.chetaibi.guide.ui.screens.ReportScreen
import dz.chetaibi.guide.ui.screens.RoutesAndHistoryScreen
import dz.chetaibi.guide.ui.screens.SettingsScreen
import dz.chetaibi.guide.ui.screens.WeatherMarineScreen
import dz.chetaibi.guide.ui.theme.ChetaibiTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val pendingNotificationRoute = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        pendingNotificationRoute.value = intent?.getStringExtra(dz.chetaibi.guide.data.sync.ChetaibiNotificationHelper.EXTRA_OPEN_ROUTE)
        setContent {
            ChetaibiRoot(
                vm = viewModel,
                pendingRoute = pendingNotificationRoute.value,
                onConsumePendingRoute = { pendingNotificationRoute.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val route = intent.getStringExtra(dz.chetaibi.guide.data.sync.ChetaibiNotificationHelper.EXTRA_OPEN_ROUTE)
        if (!route.isNullOrBlank()) {
            pendingNotificationRoute.value = route
        }
    }
}

@Composable
private fun ChetaibiRoot(vm: MainViewModel, pendingRoute: String? = null, onConsumePendingRoute: () -> Unit = {}) {
    val language by vm.language.collectAsState()
    val darkMode by vm.darkMode.collectAsState()
    val colorTheme by vm.colorTheme.collectAsState()
    val pushNotificationsEnabled by vm.pushNotificationsEnabled.collectAsState()
    val onboardingDone by vm.onboardingDone.collectAsState()
    val categories by vm.categories.collectAsState()
    val places by vm.places.collectAsState()
    val itineraries by vm.itineraries.collectAsState()
    val events by vm.events.collectAsState()
    val announcements by vm.announcements.collectAsState()
    val directoryItems by vm.directoryItems.collectAsState()
    val onboardingSlides by vm.onboardingSlides.collectAsState()
    val seenAnnouncementIds by vm.seenAnnouncementIds.collectAsState()
    val seenEventIds by vm.seenEventIds.collectAsState()
    val heroDismissedAnnIds by vm.heroDismissedAnnIds.collectAsState()
    val emergencyContacts by vm.emergencyContacts.collectAsState()
    val historyEntries by vm.historyEntries.collectAsState()
    val municipalityProfile by vm.municipalityProfile.collectAsState()
    val mayors by vm.mayors.collectAsState()
    val archivePhotos by vm.archivePhotos.collectAsState()
    val thenAndNow by vm.thenAndNow.collectAsState()
    val favoriteIds by vm.favoriteIds.collectAsState()
    val liveReviews by vm.liveReviews.collectAsState()
    val weather by vm.weather.collectAsState()
    val weatherLoading by vm.weatherLoading.collectAsState()
    val heroMoodImages by vm.heroMoodImages.collectAsState()
    val heroCustomSubtitleAr by vm.heroCustomSubtitleAr.collectAsState()
    val heroCustomSubtitleFr by vm.heroCustomSubtitleFr.collectAsState()
    val heroReady by vm.heroReady.collectAsState()
    val heroTypewriterDone by vm.heroTypewriterDone.collectAsState()
    val internalMediaBase = vm.internalMediaBase

    val s = stringsFor(language)
    val layoutDir = if (language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

    var selectedCategoryForExplore by remember { mutableStateOf<String?>(null) }
    var initialExploreTab by remember { mutableIntStateOf(0) }
    var exploreTabTrigger by remember { mutableIntStateOf(0) }
    var searchFocusTrigger by remember { mutableIntStateOf(0) }
    var initialHeritageTab by remember { mutableIntStateOf(0) }
    var previewOnboarding by remember { mutableStateOf(false) }
    var homeHeroVisible by remember { mutableStateOf(true) }

    val view = LocalView.current

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        ChetaibiTheme(darkTheme = darkMode, isArabic = s.isArabic, paletteId = colorTheme) {
            if (onboardingDone == null && !previewOnboarding) {
                // Prevent brief OnboardingScreen flash while DataStore loads persisted flag
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF061E29)))
            } else if (onboardingDone == false || previewOnboarding) {
                SideEffect {
                    val window = (view.context as? Activity)?.window ?: return@SideEffect
                    WindowInsetsControllerCompat(window, view).isAppearanceLightStatusBars = false
                    WindowInsetsControllerCompat(window, view).isAppearanceLightNavigationBars = false
                }
                OnboardingScreen(
                    slides = onboardingSlides,
                    serverApiBase = internalMediaBase,
                    language = language,
                    s = s,
                    onLanguageChange = vm::setLanguage,
                    onDone = {
                        if (previewOnboarding) previewOnboarding = false
                        else vm.completeOnboarding()
                    },
                )
            } else {
                val navController = rememberNavController()
                val backStack by navController.currentBackStackEntryAsState()
                val currentRoute = backStack?.destination?.route
                val hostContext = LocalContext.current
                val notifPermLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        pushNotificationsEnabled &&
                        !dz.chetaibi.guide.data.sync.ChetaibiNotificationHelper.hasSystemPermission(hostContext)
                    ) {
                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                LaunchedEffect(pendingRoute) {
                    if (!pendingRoute.isNullOrBlank()) {
                        navController.navigate(pendingRoute) {
                            launchSingleTop = true
                        }
                        onConsumePendingRoute()
                    }
                }

                // Automatically switch Status Bar icons between white (on dark Hero/Weather) and dark (on light screens/scrolled Home!)
                val screenHasDarkTop = currentRoute == "weather" || currentRoute == "heritage" || (currentRoute == "home" && homeHeroVisible)
                SideEffect {
                    val window = (view.context as? Activity)?.window ?: return@SideEffect
                    val controller = WindowInsetsControllerCompat(window, view)
                    controller.isAppearanceLightStatusBars = !darkMode && !screenHasDarkTop
                    controller.isAppearanceLightNavigationBars = !darkMode
                }

                val dockItems = remember(s) {
                    listOf(
                        DockNavItem("home", s.navHome, Icons.Default.Home),
                        DockNavItem("explore", s.navExplore, Icons.Default.Explore),
                        DockNavItem("heritage", s.navRoutes, Icons.Default.AccountBalance),
                        DockNavItem("more", s.navMore, Icons.Default.GridView),
                    )
                }
                val topRoutes = remember { dockItems.map { it.route }.toSet() }
                val enterSlide = AnimatedContentTransitionScope.SlideDirection.Start
                val exitSlide = AnimatedContentTransitionScope.SlideDirection.End

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        modifier = Modifier.fillMaxSize(),
                        enterTransition = {
                            val toTop = targetState.destination.route in topRoutes
                            val fromTop = initialState.destination.route in topRoutes
                            if (toTop && fromTop) {
                                fadeIn(tween(190, easing = FastOutSlowInEasing)) +
                                    scaleIn(tween(190, easing = FastOutSlowInEasing), initialScale = 0.985f)
                            } else {
                                slideIntoContainer(enterSlide, tween(290, easing = FastOutSlowInEasing)) +
                                    fadeIn(tween(220))
                            }
                        },
                        exitTransition = {
                            val toTop = targetState.destination.route in topRoutes
                            val fromTop = initialState.destination.route in topRoutes
                            if (toTop && fromTop) {
                                fadeOut(tween(160, easing = FastOutSlowInEasing))
                            } else {
                                fadeOut(tween(200)) + scaleOut(tween(260), targetScale = 0.97f)
                            }
                        },
                        popEnterTransition = {
                            val toTop = targetState.destination.route in topRoutes
                            val fromTop = initialState.destination.route in topRoutes
                            if (toTop && fromTop) {
                                fadeIn(tween(190, easing = FastOutSlowInEasing))
                            } else {
                                fadeIn(tween(220)) + scaleIn(tween(260), initialScale = 0.97f)
                            }
                        },
                        popExitTransition = {
                            val toTop = targetState.destination.route in topRoutes
                            val fromTop = initialState.destination.route in topRoutes
                            if (toTop && fromTop) {
                                fadeOut(tween(160, easing = FastOutSlowInEasing))
                            } else {
                                slideOutOfContainer(exitSlide, tween(270, easing = FastOutSlowInEasing)) +
                                    fadeOut(tween(190))
                            }
                        },
                    ) {
                        composable("home") {
                            HomeScreen(
                                categories = categories,
                                places = places,
                                events = events,
                                announcements = announcements,
                                seenAnnouncementIds = seenAnnouncementIds,
                                seenEventIds = seenEventIds,
                        heroDismissedAnnIds = heroDismissedAnnIds,
                                municipality = municipalityProfile,
                                thenAndNow = thenAndNow,
                                weather = weather,
                                weatherLoading = weatherLoading,
                                heroMoodImages = heroMoodImages,
                        heroCustomSubtitle = if (s.isArabic) heroCustomSubtitleAr else heroCustomSubtitleFr.ifBlank { heroCustomSubtitleAr },
                                heroReady = heroReady,
                                favoriteIds = favoriteIds,
                                serverApiBase = internalMediaBase,
                                heroBeachSeed = vm.heroBeachSeed,
                                typewriterDone = heroTypewriterDone,
                                onTypewriterDone = vm::markHeroTypewriterDone,
                                onHeroVisibilityChanged = { visible -> homeHeroVisible = visible },
                                s = s,
                                onSelectCategory = { catId ->
                                    selectedCategoryForExplore = catId
                                    initialExploreTab = 0
                                    exploreTabTrigger++
                                    navController.navigate("explore") { popUpTo("home") { inclusive = false }; launchSingleTop = true }
                                },
                                onOpenExploreSearch = {
                            searchFocusTrigger++
                                    selectedCategoryForExplore = "all"
                                    initialExploreTab = 0
                                    exploreTabTrigger++
                                    navController.navigate("explore") { popUpTo("home") { inclusive = false }; launchSingleTop = true }
                                },
                                onOpenPlace = { id -> navController.navigate("place/${Uri.encode(id)}") },
                                onToggleFavorite = vm::toggleFavorite,
                                onOpenMap = { navController.navigate("map") },
                                onOpenEmergency = { navController.navigate("emergency") },
                                onOpenMunicipality = { tab ->
                                    initialHeritageTab = tab
                                    navController.navigate("heritage") { popUpTo("home") { inclusive = false }; launchSingleTop = true }
                                },
                                onOpenRoutes = { navController.navigate("routes") },
                                onOpenWeather = { navController.navigate("weather") },
                                onOpenNotifications = { navController.navigate("notifications") },
                                onOpenDirectory = {
                                    initialExploreTab = 1
                                    exploreTabTrigger++
                                    navController.navigate("explore") { popUpTo("home") { inclusive = false }; launchSingleTop = true }
                                },
                                onOpenReport = { navController.navigate("report") },
                                onOpenAnnouncementsArchive = { navController.navigate("announcements_archive") },
                                onAnnouncementSeen = vm::markAnnouncementSeen,
                                onEventSeen = vm::markEventSeen,
                        onEventsSeen = vm::markEventsSeen,
                        onDismissHeroAnnouncements = vm::dismissHeroAnnouncements,
                            )
                        }
                        composable("notifications") {
                            NotificationsScreen(
                                events = events,
                                announcements = announcements,
                                seenAnnouncementIds = seenAnnouncementIds,
                                weather = weather,
                                serverApiBase = internalMediaBase,
                                s = s,
                                onBack = { navController.popBackStack() },
                                onOpenWeather = { navController.navigate("weather") },
                                onOpenAnnouncementsArchive = { navController.navigate("announcements_archive") },
                                onAnnouncementSeen = vm::markAnnouncementSeen,
                            )
                        }
                        composable("announcements_archive") {
                            AnnouncementsArchiveScreen(
                                announcements = announcements,
                                seenAnnouncementIds = seenAnnouncementIds,
                                serverApiBase = internalMediaBase,
                                s = s,
                                onAnnouncementSeen = vm::markAnnouncementSeen,
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable("weather") {
                            WeatherMarineScreen(
                                weather = weather,
                                loading = weatherLoading,
                                s = s,
                                onBack = { navController.popBackStack() },
                                onRefresh = vm::refreshWeather,
                            )
                        }
                        composable("explore") {
                            ExploreScreen(
                                categories = categories,
                                places = places,
                                directoryItems = directoryItems,
                                favoriteIds = favoriteIds,
                                initialCategoryId = selectedCategoryForExplore,
                                initialTab = initialExploreTab,
                                tabRequestKey = exploreTabTrigger,
                        searchFocusTrigger = searchFocusTrigger,
                                serverApiBase = internalMediaBase,
                                s = s,
                                onOpenPlace = { id -> navController.navigate("place/${Uri.encode(id)}") },
                                onToggleFavorite = vm::toggleFavorite,
                                onOpenMap = { navController.navigate("map") },
                            )
                        }
                        composable("map") {
                            MapScreen(
                                places = places,
                                categories = categories,
                                serverApiBase = internalMediaBase,
                                s = s,
                                onBack = { navController.popBackStack() },
                                onOpenPlace = { id -> navController.navigate("place/${Uri.encode(id)}") },
                            )
                        }
                        composable("heritage") {
                            MunicipalityHeritageScreen(
                                profile = municipalityProfile,
                                mayors = mayors,
                                historyEntries = historyEntries,
                                archivePhotos = archivePhotos,
                                thenAndNow = thenAndNow,
                                events = events,
                        seenEventIds = seenEventIds,
                        onEventSeen = vm::markEventSeen,
                                serverApiBase = internalMediaBase,
                                initialSection = initialHeritageTab,
                                s = s,
                                onOpenPlace = { id -> navController.navigate("place/${Uri.encode(id)}") },
                            )
                        }
                        composable("routes") {
                            RoutesAndHistoryScreen(
                                itineraries = itineraries,
                                historyEntries = historyEntries,
                                places = places,
                                serverApiBase = internalMediaBase,
                                s = s,
                                onOpenPlace = { id -> navController.navigate("place/${Uri.encode(id)}") },
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable("more") {
                            MoreHubScreen(
                                favoriteCount = favoriteIds.size,
                                s = s,
                                onOpenFavorites = { navController.navigate("favorites") },
                                onOpenRoutes = { navController.navigate("routes") },
                                onOpenEmergency = { navController.navigate("emergency") },
                                onOpenReport = { navController.navigate("report") },
                                onOpenSettings = { navController.navigate("settings") },
                            )
                        }
                        composable(
                            route = "place/{id}",
                            arguments = listOf(navArgument("id") { type = NavType.StringType }),
                        ) { entry ->
                            val placeId = entry.arguments?.getString("id")
                            val place = if (placeId != null) places.find { it.id == placeId } else null
                            if (place == null) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(24.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = if (s.isArabic) "هذا المعلم غير متوفر حالياً." else "Ce lieu n'est plus disponible.",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Button(onClick = { navController.popBackStack() }) {
                                        Text(if (s.isArabic) "رجوع" else "Retour")
                                    }
                                }
                                return@composable
                            }
                            PlaceDetailScreen(
                                place = place,
                                isFavorite = favoriteIds.contains(place.id),
                                serverApiBase = internalMediaBase,
                                reviews = liveReviews,
                                s = s,
                                onBack = { navController.popBackStack() },
                                onToggleFavorite = { vm.toggleFavorite(place.id) },
                                onLoadReviews = vm::loadPlaceReviews,
                                onSubmitReview = vm::submitReview,
                            )
                        }
                        composable("favorites") {
                            FavoritesScreen(
                                places = places,
                                favoriteIds = favoriteIds,
                                serverApiBase = internalMediaBase,
                                s = s,
                                onBack = { navController.popBackStack() },
                                onOpenPlace = { id -> navController.navigate("place/${Uri.encode(id)}") },
                                onToggleFavorite = vm::toggleFavorite,
                            )
                        }
                        composable("emergency") {
                            EmergencyScreen(
                                contacts = emergencyContacts,
                                s = s,
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable("report") {
                            ReportScreen(
                                s = s,
                                onBack = { navController.popBackStack() },
                                onSubmitReport = { type, title, details, contact, cb ->
                                    vm.submitReport(type, null, title, details, contact, cb)
                                },
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                language = language,
                                darkMode = darkMode,
                                colorTheme = colorTheme,
                                s = s,
                                onBack = { navController.popBackStack() },
                                onLanguageChange = vm::setLanguage,
                                onDarkModeChange = vm::setDarkMode,
                                onColorThemeChange = vm::setColorTheme,
                                onPreviewOnboarding = { previewOnboarding = true },
                            )
                        }
                    }

                    if (currentRoute in topRoutes) {
                        FloatingPillDock(
                            items = dockItems,
                            currentRoute = currentRoute,
                            onSelect = { route ->
                                if (route == "heritage") initialHeritageTab = 0
                                if (route == "explore") {
                                    selectedCategoryForExplore = null
                                    initialExploreTab = 0
                                    exploreTabTrigger++
                                }
                                navController.navigate(route) {
                                    popUpTo("home") { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }
}
