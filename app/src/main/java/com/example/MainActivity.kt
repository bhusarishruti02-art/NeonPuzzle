package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.PuzzleRepository
import com.example.data.UserPrefsStore
import com.example.games.GamePlayHostScreen
import com.example.model.Difficulty
import com.example.model.GameCategory
import com.example.model.UserProfile
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MultiplayerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonPuzzleTheme
import com.example.viewmodel.ActiveGameLaunch
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class HubTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    ARCADE("Arcade", Icons.Filled.Extension, Icons.Outlined.Extension),
    RANKS("Ranks", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    DUELS("Duels", Icons.Filled.Groups, Icons.Outlined.Groups),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefsStore = remember { UserPrefsStore(context.applicationContext) }
            val settings by prefsStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = com.example.data.LocalAppSettings()
            )
            NeonPuzzleTheme(darkTheme = settings.darkTheme) {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedHub(
                currentUserId = user.uid,
                initialDisplayName = user.displayName
            )
        }
    }
}

@Composable
private fun AuthenticatedHub(
    currentUserId: String,
    initialDisplayName: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: AppViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AppViewModel(
                    repository = PuzzleRepository(db),
                    prefsStore = UserPrefsStore(app),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val waitingRoomsState by viewModel.waitingRoomsState.collectAsStateWithLifecycle()
    val myRoomsState by viewModel.myRoomsState.collectAsStateWithLifecycle()
    val selectedDifficulty by viewModel.selectedDifficulty.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeGame by remember { mutableStateOf<ActiveGameLaunch?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    val profile = (profileState as? UiState.Success)?.data
        ?: UserProfile(userId = currentUserId, displayName = initialDisplayName ?: "Neon Player")

    val currentGame = activeGame
    if (currentGame != null) {
        GamePlayHostScreen(
            category = currentGame.category,
            difficulty = currentGame.difficulty,
            initialSeed = currentGame.seed,
            isDailyChallenge = currentGame.isDailyChallenge,
            isMultiplayer = currentGame.multiplayerRoom != null,
            hintsRemaining = profile.hintsRemaining,
            sfxEnabled = settings.sfxEnabled,
            onToggleSfx = { viewModel.toggleSfx(!settings.sfxEnabled) },
            onConsumeHint = { viewModel.consumeHint() },
            onRecordMatch = { cat, diff, won, base, duration, hintsUsed, daily ->
                viewModel.recordMatch(
                    category = cat,
                    difficulty = diff,
                    won = won,
                    baseScore = base,
                    durationSeconds = duration,
                    hintsUsed = hintsUsed,
                    dailyChallenge = daily,
                    multiplayerRoom = currentGame.multiplayerRoom
                )
            },
            onExit = { activeGame = null }
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        HubTab.entries.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        HubTab.entries.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val pState = profileState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = ElectricCyan)
                            }
                        }
                        is UiState.Error -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = pState.message,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(24.dp)
                                )
                            }
                        }
                        is UiState.Success -> {
                            when (HubTab.entries[selectedTab]) {
                                HubTab.ARCADE -> {
                                    val (dailyCat, dailySeed) = viewModel.dailyPuzzleForToday()
                                    DashboardScreen(
                                        profile = pState.data,
                                        selectedDifficulty = selectedDifficulty,
                                        settings = settings,
                                        dailyChallengeCategory = dailyCat,
                                        dailyChallengeSeed = dailySeed,
                                        todayKey = viewModel.todayKey(),
                                        onSelectDifficulty = { viewModel.selectDifficulty(it) },
                                        onToggleTheme = { viewModel.toggleDarkTheme(it) },
                                        onToggleSfx = { viewModel.toggleSfx(it) },
                                        onClaimDailyReward = { viewModel.claimDailyReward() },
                                        onLaunchGame = { cat, diff, seed, daily ->
                                            activeGame = ActiveGameLaunch(
                                                category = cat,
                                                difficulty = diff,
                                                seed = seed,
                                                isDailyChallenge = daily
                                            )
                                        }
                                    )
                                }
                                HubTab.RANKS -> {
                                    LeaderboardScreen(
                                        leaderboardState = leaderboardState,
                                        currentUserId = currentUserId
                                    )
                                }
                                HubTab.DUELS -> {
                                    MultiplayerScreen(
                                        currentUserId = currentUserId,
                                        waitingRoomsState = waitingRoomsState,
                                        myRoomsState = myRoomsState,
                                        onCreateRoom = { cat, diff ->
                                            viewModel.createMultiplayerRoom(cat, diff) { }
                                        },
                                        onJoinRoom = { room ->
                                            viewModel.joinMultiplayerRoom(room) { }
                                        },
                                        onJoinByCode = { code ->
                                            viewModel.joinRoomByCode(code) { }
                                        },
                                        onPlayRoom = { room ->
                                            activeGame = ActiveGameLaunch(
                                                category = GameCategory.fromId(room.gameId),
                                                difficulty = Difficulty.fromId(room.difficulty),
                                                seed = room.puzzleSeed,
                                                isDailyChallenge = false,
                                                multiplayerRoom = room
                                            )
                                        },
                                        onCancelRoom = { roomId ->
                                            viewModel.cancelWaitingRoom(roomId)
                                        }
                                    )
                                }
                                HubTab.PROFILE -> {
                                    ProfileScreen(
                                        profile = pState.data,
                                        historyState = historyState,
                                        settings = settings,
                                        onUpdateProfile = { name, avatar ->
                                            viewModel.updateProfile(name, avatar)
                                        },
                                        onToggleTheme = { viewModel.toggleDarkTheme(it) },
                                        onToggleSfx = { viewModel.toggleSfx(it) },
                                        onToggleMusic = { viewModel.toggleMusic(it) },
                                        onSignOut = {
                                            signOutUser(credentialManager, scope) {
                                                currentUserId
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
