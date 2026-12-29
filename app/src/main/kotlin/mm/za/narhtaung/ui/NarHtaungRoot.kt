package mm.za.narhtaung.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import mm.za.narhtaung.R
import mm.za.narhtaung.ui.browse.BrowseScreen
import mm.za.narhtaung.ui.components.MiniPlayer
import mm.za.narhtaung.ui.home.HomeScreen
import mm.za.narhtaung.ui.library.AddLinkDialog
import mm.za.narhtaung.ui.library.LibraryScreen
import mm.za.narhtaung.ui.player.PlayerScreen
import mm.za.narhtaung.ui.player.PlayerViewModel
import mm.za.narhtaung.ui.playlist.PlaylistScreen
import mm.za.narhtaung.ui.settings.SettingsScreen

private enum class Tab(val route: String, @StringRes val label: Int, @DrawableRes val icon: Int) {
    Home("home", R.string.tab_home, R.drawable.ic_home),
    Browse("browse", R.string.tab_browse, R.drawable.ic_browse),
    Library("library", R.string.tab_library, R.drawable.ic_library),
}

private object Routes {
    const val PLAYER = "player"
    const val SETTINGS = "settings"
    const val PLAYLIST_ID = "playlistId"
    const val PLAYLIST = "playlist/{$PLAYLIST_ID}"
    fun playlist(playlistId: Long) = "playlist/$playlistId"

    /** Full-screen destinations: no bottom navigation, no mini-player. */
    val fullScreen = setOf(PLAYER, SETTINGS)
}

/**
 * @param sharedText text received through Android's Share menu, or null.
 * @param onSharedTextHandled called once the add-link dialog for [sharedText] is closed.
 */
@Composable
fun NarHtaungRoot(sharedText: String? = null, onSharedTextHandled: () -> Unit = {}) {
    val container = appContainer()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val playerViewModel = viewModel {
        PlayerViewModel(container.trackRepository, container.playlistRepository, container.playbackController)
    }
    val playerState by playerViewModel.uiState.collectAsStateWithLifecycle()

    // Pick up a session that is already playing (the app was reopened from the notification).
    LaunchedEffect(Unit) { playerViewModel.connect() }

    Scaffold(
        bottomBar = {
            if (currentRoute !in Routes.fullScreen) {
                Column {
                    playerState.track?.let { track ->
                        MiniPlayer(
                            track = track,
                            isPlaying = playerState.playback.isPlaying,
                            progress = playerState.playback.progress,
                            onOpen = { navController.navigate(Routes.PLAYER) { launchSingleTop = true } },
                            onTogglePlay = playerViewModel::togglePlay,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHigh)
                    BottomNavigation(navController, currentRoute)
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Tab.Home.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Tab.Home.route) {
                HomeScreen(
                    onOpenPlaylist = { navController.navigate(Routes.playlist(it)) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenBrowse = { navController.openTab(Tab.Browse) },
                )
            }
            composable(Tab.Browse.route) {
                BrowseScreen(onOpenSettings = { navController.navigate(Routes.SETTINGS) })
            }
            composable(Tab.Library.route) {
                LibraryScreen(onOpenPlaylist = { navController.navigate(Routes.playlist(it)) })
            }
            composable(
                Routes.PLAYLIST,
                arguments = listOf(navArgument(Routes.PLAYLIST_ID) { type = NavType.LongType }),
            ) { entry ->
                PlaylistScreen(
                    playlistId = entry.arguments?.getLong(Routes.PLAYLIST_ID) ?: 0,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.PLAYER) {
                PlayerScreen(playerViewModel, onClose = { navController.popBackStack() })
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(onBack = { navController.popBackStack() })
            }
        }
    }

    if (sharedText != null) AddLinkDialog(onDismiss = onSharedTextHandled, sharedText = sharedText)
}

/** Switches tab the way a bottom bar should: one copy of each tab, each keeping its own state. */
private fun NavHostController.openTab(tab: Tab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun BottomNavigation(navController: NavHostController, currentRoute: String?) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = { navController.openTab(tab) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = Color.Transparent,
                ),
            )
        }
    }
}
