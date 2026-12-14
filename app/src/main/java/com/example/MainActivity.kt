package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.BusSimRepository
import com.example.data.model.AppTabRoutes
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.tr
import com.example.data.osm.OsmRoadRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.isFirebaseConfigured
import com.example.ui.game.DriveScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.MultiplayerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.R8BusSimTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            R8BusSimTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val firebaseReady = remember(context) { isFirebaseConfigured(context) }
    var currentUser by remember {
        mutableStateOf(if (firebaseReady) Firebase.auth.currentUser else null)
    }
    var offlineGuestMode by remember { mutableStateOf(false) }

    DisposableEffect(firebaseReady) {
        if (!firebaseReady) {
            onDispose {}
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }
    }

    when {
        currentUser != null -> {
            val uid = currentUser!!.uid
            key(uid) {
                AuthenticatedAppShell(
                    currentUserId = uid,
                    isOfflineGuest = false,
                    onSignedOut = { currentUser = null }
                )
            }
        }
        offlineGuestMode -> {
            key("offline_guest") {
                AuthenticatedAppShell(
                    currentUserId = "offline_guest",
                    isOfflineGuest = true,
                    onSignedOut = { offlineGuestMode = false }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    if (firebaseReady) currentUser = Firebase.auth.currentUser
                },
                onContinueOffline = { offlineGuestMode = true }
            )
        }
    }
}

private data class NavTab(
    val route: String,
    val labelEn: String,
    val labelBn: String,
    val icon: ImageVector
)

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    isOfflineGuest: Boolean = false,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                GameViewModel(
                    currentUserId = currentUserId,
                    repository = if (isOfflineGuest) null else BusSimRepository(context.applicationContext),
                    osmRepository = OsmRoadRepository(),
                    appContext = context.applicationContext
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentRoute by remember { mutableStateOf(AppTabRoutes.HOME) }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val profile = when (val state = profileState) {
        is UiState.Success -> state.data
        else -> UserProfile(userId = currentUserId)
    }
    val lang = profile.languageCode

    if (currentRoute == AppTabRoutes.DRIVE) {
        DriveScreen(
            viewModel = viewModel,
            onExit = { currentRoute = AppTabRoutes.HOME }
        )
        return
    }

    // Back handler on non-home tabs returns to Home
    if (currentRoute != AppTabRoutes.HOME) {
        BackHandler { currentRoute = AppTabRoutes.HOME }
    }

    val tabs = remember {
        listOf(
            NavTab(AppTabRoutes.HOME, "Home", "হোম", Icons.Default.Home),
            NavTab(AppTabRoutes.GARAGE, "Garage", "গ্যারেজ", Icons.Default.DirectionsBus),
            NavTab(AppTabRoutes.MISSIONS, "Missions", "মিশন", Icons.Default.Flag),
            NavTab(AppTabRoutes.MULTIPLAYER, "Convoy", "কনভয়", Icons.Default.Groups),
            NavTab(AppTabRoutes.SETTINGS, "Settings", "সেটিংস", Icons.Default.Settings)
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = NavyDeep,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(
                containerColor = NavyVoid,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentRoute = tab.route },
                        icon = { Icon(tab.icon, contentDescription = tab.labelEn) },
                        label = { Text(tr(lang, tab.labelEn, tab.labelBn)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = NavyVoid,
                            selectedTextColor = CyanPrimary,
                            indicatorColor = CyanPrimary,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            when (profileState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CyanPrimary)
                    }
                }
                is UiState.Error -> {
                    // Gracefully allow browsing cached pilot UI while showing sync warning
                    when (currentRoute) {
                        AppTabRoutes.HOME -> HomeScreen(
                            viewModel = viewModel,
                            profile = profile,
                            onStartDrive = { currentRoute = AppTabRoutes.DRIVE },
                            onOpenMultiplayer = { currentRoute = AppTabRoutes.MULTIPLAYER },
                            onOpenGarage = { currentRoute = AppTabRoutes.GARAGE }
                        )
                        AppTabRoutes.GARAGE -> GarageScreen(viewModel, profile)
                        AppTabRoutes.MISSIONS -> MissionsScreen(viewModel, profile) { currentRoute = AppTabRoutes.DRIVE }
                        AppTabRoutes.MULTIPLAYER -> MultiplayerScreen(viewModel, profile) { currentRoute = AppTabRoutes.DRIVE }
                        else -> SettingsScreen(viewModel, profile, onSignedOut)
                    }
                }
                is UiState.Success -> {
                    when (currentRoute) {
                        AppTabRoutes.HOME -> HomeScreen(
                            viewModel = viewModel,
                            profile = profile,
                            onStartDrive = { currentRoute = AppTabRoutes.DRIVE },
                            onOpenMultiplayer = { currentRoute = AppTabRoutes.MULTIPLAYER },
                            onOpenGarage = { currentRoute = AppTabRoutes.GARAGE }
                        )
                        AppTabRoutes.GARAGE -> GarageScreen(viewModel, profile)
                        AppTabRoutes.MISSIONS -> MissionsScreen(viewModel, profile) { currentRoute = AppTabRoutes.DRIVE }
                        AppTabRoutes.MULTIPLAYER -> MultiplayerScreen(viewModel, profile) { currentRoute = AppTabRoutes.DRIVE }
                        AppTabRoutes.SETTINGS -> SettingsScreen(viewModel, profile, onSignedOut)
                    }
                }
            }
        }
    }
}
