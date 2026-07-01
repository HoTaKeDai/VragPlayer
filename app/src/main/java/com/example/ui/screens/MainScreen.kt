package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.VragApplication
import com.example.data.Song
import com.example.ui.MusicViewModel

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Search : Screen("search")
    object Library : Screen("library")
    object Profile : Screen("profile")
    object Settings : Screen("settings")
    object Player : Screen("player")
    object Liked : Screen("liked")
    object Equalizer : Screen("equalizer")
    object SleepTimer : Screen("sleeptimer")
    object Queue : Screen("queue")
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    viewModel: MusicViewModel = viewModel(
        factory = MusicViewModel.Factory(
            VragApplication.diContainer.mediaRepository
        )
    )
) {
    val songs by viewModel.songs.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    
    val context = LocalContext.current
    var hasPermission by remember {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPermission = isGranted
        if (isGranted) {
            viewModel.loadMedia()
        }
    }

    LaunchedEffect(hasPermission) {
        if (!hasPermission) {
            val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
            launcher.launch(permission)
        } else {
            viewModel.loadMedia()
        }
        viewModel.initializeController(context)
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isFullScreen = currentRoute == Screen.Player.route
    
    val interfaceScale by viewModel.interfaceScale.collectAsState()
    val songToAddToPlaylist by viewModel.songToAddToPlaylist.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    
    val normalDensity = androidx.compose.ui.platform.LocalDensity.current
    val scaledDensity = remember(normalDensity, interfaceScale) {
        object : androidx.compose.ui.unit.Density by normalDensity {
            override val density: Float get() = normalDensity.density * interfaceScale
            override val fontScale: Float get() = normalDensity.fontScale * interfaceScale
        }
    }
    
    CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides scaledDensity) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!isFullScreen) {
                    Column {
                        AnimatedVisibility(
                            visible = currentSong != null,
                            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                        ) {
                            currentSong?.let { song ->
                                MiniPlayer(
                                    song = song,
                                    isPlaying = isPlaying,
                                    onPlayPauseToggle = { viewModel.togglePlayback() },
                                    onPlayerClick = { navController.navigate(Screen.Player.route) }
                                )
                            }
                        }
                        BottomNavBar(navController, isPlaying, currentSong)
                    }
                }
            }
        ) { innerPadding ->
        if (!hasPermission) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("Permission required to read audio files.", color = MaterialTheme.colorScheme.onSurface)
            }
        } else if (songs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                modifier = Modifier.padding(innerPadding),
                enterTransition = { fadeIn(animationSpec = tween(300)) },
                exitTransition = { fadeOut(animationSpec = tween(300)) }
            ) {
                composable(Screen.Home.route) {
                    HomeContent(
                        songs = songs, 
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        viewModel = viewModel,
                        onSongClick = { 
                            viewModel.playSong(it)
                            navController.navigate(Screen.Player.route)
                        }, 
                        onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                        onNavigateToLibrary = { navController.navigate(Screen.Library.route) },
                        onNavigateToPlayer = { navController.navigate(Screen.Player.route) },
                        onNavigateToLiked = { navController.navigate(Screen.Liked.route) },
                        onNavigateToProfile = { navController.navigate(Screen.Profile.route) }
                    )
                }
                composable(Screen.Search.route) {
                    SearchContent(songs, viewModel, { 
                        viewModel.playSong(it)
                        navController.navigate(Screen.Player.route)
                    })
                }
                composable(Screen.Library.route) {
                    LibraryContent(
                        songs = songs,
                        title = "Your Library",
                        viewModel = viewModel,
                        onSongClick = { 
                            viewModel.playSong(it)
                            navController.navigate(Screen.Player.route)
                        },
                        onBack = { navController.navigateUp() }
                    )
                }
                composable(Screen.Liked.route) {
                    val authLiked by viewModel.likedSongs.collectAsState()
                    val favSongs = songs.filter { it.id in authLiked }
                    LibraryContent(
                        songs = favSongs,
                        title = "Liked Songs",
                        viewModel = viewModel,
                        isLikedSection = true,
                        onSongClick = { song ->
                            viewModel.playSong(song)
                            navController.navigate(Screen.Player.route)
                        },
                        onBack = { navController.navigateUp() }
                    )
                }
                composable(Screen.Profile.route) {
                    StatsContent(songs, viewModel)
                }
                composable(Screen.Settings.route) {
                    SettingsContent(
                        onBack = { navController.popBackStack() },
                        onNavigateToEqualizer = { navController.navigate(Screen.Equalizer.route) },
                        onNavigateToSleepTimer = { navController.navigate(Screen.SleepTimer.route) },
                        viewModel = viewModel
                    )
                }
                composable(Screen.Equalizer.route) {
                    EqualizerContent(viewModel = viewModel, onBack = { navController.popBackStack() })
                }
                composable(Screen.SleepTimer.route) {
                    SleepTimerContent(onBack = { navController.popBackStack() })
                }
                composable(Screen.Player.route) {
                    var currentPosition by remember { mutableStateOf(0L) }
                    
                    LaunchedEffect(isPlaying) {
                        while(isPlaying) {
                            currentPosition = viewModel.mediaController?.currentPosition ?: 0L
                            kotlinx.coroutines.delay(100L)
                        }
                    }
                    if (!isPlaying) {
                        currentPosition = viewModel.mediaController?.currentPosition ?: 0L
                    }
                    
                    val likedSongs by viewModel.likedSongs.collectAsState()
                    val isLiked = currentSong?.let { it.id in likedSongs } == true
                    val repeatMode by viewModel.repeatMode.collectAsState()
                    val shuffleModeEnabled by viewModel.shuffleModeEnabled.collectAsState()
                    val playbackSpeed by viewModel.playbackSpeed.collectAsState()
                    val showCovers by viewModel.showCovers.collectAsState()

                    PlayerContent(
                        song = currentSong,
                        isPlaying = isPlaying,
                        onPlayPauseToggle = { viewModel.togglePlayback() },
                        onNext = { viewModel.playNext() },
                        onPrevious = { viewModel.playPrevious() },
                        onBack = { navController.popBackStack() },
                        isLiked = isLiked,
                        onLikeToggle = { currentSong?.let { viewModel.toggleLike(it.id) } },
                        currentPosition = currentPosition,
                        onSeek = { 
                            currentPosition = it
                            viewModel.seekTo(it) 
                        },
                        repeatMode = repeatMode,
                        onRepeatToggle = { viewModel.toggleRepeatMode() },
                        shuffleModeEnabled = shuffleModeEnabled,
                        onShuffleToggle = { viewModel.toggleShuffleMode() },
                        onNavigateToQueue = { navController.navigate(Screen.Queue.route) },
                        playbackSpeed = playbackSpeed,
                        onSpeedChange = { viewModel.setPlaybackSpeed(it) },
                        showCovers = showCovers
                    )
                }
                composable(Screen.Queue.route) {
                    val queueSongs by viewModel.queue.collectAsState()
                    QueueContent(
                        songs = queueSongs,
                        currentSong = currentSong,
                        onSongClick = { 
                            viewModel.playSong(it)
                        },
                        onMoveQueueItem = { fromIndex, toIndex ->
                            viewModel.moveQueueItem(fromIndex, toIndex)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
        
        if (songToAddToPlaylist != null) {
            val song = songToAddToPlaylist!!
            var showCreatePlaylistDialog by remember { mutableStateOf(false) }
            var newPlaylistName by remember { mutableStateOf("") }
            
            AlertDialog(
                onDismissRequest = { viewModel.requestAddToPlaylist(null) },
                title = { Text("Add to Playlist", fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (playlists.isEmpty()) {
                            Text(
                                "No playlists created yet.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 14.sp
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(playlists) { playlist ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable {
                                                viewModel.addSongToPlaylist(playlist.id, song.id)
                                                viewModel.requestAddToPlaylist(null)
                                            }
                                            .padding(14.dp)
                                    ) {
                                        Text(
                                            text = playlist.name,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                        
                        if (showCreatePlaylistDialog) {
                            OutlinedTextField(
                                value = newPlaylistName,
                                onValueChange = { newPlaylistName = it },
                                label = { Text("Playlist Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                },
                confirmButton = {
                    if (showCreatePlaylistDialog) {
                        Button(
                            onClick = {
                                if (newPlaylistName.isNotBlank()) {
                                    viewModel.createPlaylist(newPlaylistName)
                                    newPlaylistName = ""
                                    showCreatePlaylistDialog = false
                                }
                            }
                        ) {
                            Text("Create")
                        }
                    } else {
                        Button(
                            onClick = { showCreatePlaylistDialog = true }
                        ) {
                            Text("New Playlist")
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            if (showCreatePlaylistDialog) {
                                showCreatePlaylistDialog = false
                            } else {
                                viewModel.requestAddToPlaylist(null)
                            }
                        }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun BottomNavBar(navController: NavHostController, isPlaying: Boolean, currentSong: Song?) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val palette = PaletteProvider.animateColorPalette(isPlaying, currentSong)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.card)
            .border(1.dp, palette.accent.copy(alpha = 0.15f))
            .navigationBarsPadding()
            .padding(top = 14.dp, bottom = 26.dp, start = 24.dp, end = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val navItems = listOf(
            Screen.Home.route to Icons.Default.Home,
            Screen.Search.route to Icons.Default.Search,
            Screen.Library.route to Icons.Default.LibraryMusic,
            Screen.Profile.route to Icons.Default.Person
        )
        
        navItems.forEach { (route, icon) ->
            NavItem(
                icon = icon,
                isSelected = currentRoute == route,
                palette = palette,
                onClick = {
                    navController.navigate(route) {
                        popUpTo(Screen.Home.route) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}

@Composable
fun NavItem(icon: ImageVector, isSelected: Boolean, palette: StateColorScheme, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .bounceClick { onClick() }
            .background(
                if (isSelected) palette.accent.copy(alpha = 0.15f) else Color.Transparent,
                CircleShape
            )
            .padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) palette.accent else Color.White.copy(alpha = 0.6f)
        )
    }
}
