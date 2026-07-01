package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Song
import kotlinx.coroutines.delay

import androidx.compose.ui.platform.LocalContext
import com.example.ui.MusicViewModel

@Composable
fun HomeContent(
    songs: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    viewModel: MusicViewModel,
    onSongClick: (Song) -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToPlayer: () -> Unit,
    onNavigateToLiked: () -> Unit,
    onNavigateToProfile: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    
    // Custom dynamic palette based on playback state
    val palette = PaletteProvider.animateColorPalette(isPlaying, currentSong)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Spatial Depth: Ambient Radial Glow Layer (moves slower with scroll)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(450.dp)
                .graphicsLayer {
                    // GPU-Bound constant non-recomposing parallax factor
                    translationY = -scrollState.value * 0.25f
                    // Reactive respiration pulse
                    val baseScale = 1.0f
                    scaleX = baseScale
                    scaleY = baseScale
                }
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.glow.copy(alpha = 0.25f),
                            Color.Transparent
                        )
                    )
                )
                .blur(80.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            HeaderSection(palette, onNavigateToSettings)
            BentoGrid(
                songs = songs, 
                currentSong = currentSong, 
                isPlaying = isPlaying,
                viewModel = viewModel,
                palette = palette,
                onSongClick = onSongClick, 
                onNavigateToLibrary = onNavigateToLibrary, 
                onNavigateToPlayer = onNavigateToPlayer, 
                onNavigateToLiked = onNavigateToLiked,
                onNavigateToProfile = onNavigateToProfile
            )
        }
    }
}

@Composable
fun HeaderSection(palette: StateColorScheme, onNavigateToSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .bounceClick { onNavigateToSettings() }
        ) {
            Text(
                text = "VRAGPLAYER",
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = palette.accent,
                letterSpacing = (-1).sp
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "PREMIUM OFFLINE ENGINE",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        
        HeaderIconButton(Icons.Default.Settings, palette, onNavigateToSettings)
    }
}

@Composable
fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector, 
    palette: StateColorScheme,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(palette.card)
            .border(1.dp, Color(0xFF1E293B), CircleShape)
            .bounceClick(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Settings",
            tint = palette.accent,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun BentoGrid(
    songs: List<Song>, 
    currentSong: Song?, 
    isPlaying: Boolean,
    viewModel: MusicViewModel,
    palette: StateColorScheme,
    onSongClick: (Song) -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToPlayer: () -> Unit,
    onNavigateToLiked: () -> Unit,
    onNavigateToProfile: () -> Unit = {}
) {
    val todayPlayTime by viewModel.todayPlayTimeMinutes.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Bento Widget 1: Interactive Now Playing Center Gravity Tile
        NowPlayingCard(
            currentSong = currentSong,
            isPlaying = isPlaying,
            palette = palette,
            onClick = {
                if (currentSong == null) {
                    viewModel.playRandomSong()
                } else {
                    onNavigateToPlayer()
                }
            },
            onPrevious = { viewModel.playPrevious() },
            onTogglePlay = { viewModel.togglePlayback() },
            onNext = { viewModel.playNext() },
            onPlayRandom = { viewModel.playRandomSong() }
        )

        // Bento Widget 2: Mid Cards Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatsCard(todayPlayTime, palette, Modifier.weight(1.1f).fillMaxHeight(), onClick = onNavigateToProfile)
            Column(
                modifier = Modifier.weight(0.9f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SmallCard("Library", Icons.Default.Folder, palette.accent, palette, Modifier.weight(1f), onClick = onNavigateToLibrary)
                SmallCard("Liked", Icons.Default.Favorite, Color(0xFFE11D48), palette, Modifier.weight(1f), onClick = onNavigateToLiked)
            }
        }

        // Bento Widget 3: Recent Library items
        RecentLibraryCard(songs, viewModel, palette, onSongClick, onViewAll = onNavigateToLibrary)
    }
}

@Composable
fun NowPlayingCardButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    palette: StateColorScheme,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(palette.background.copy(alpha = 0.5f))
            .border(1.dp, Color(0xFF1E293B), CircleShape)
            .bounceClick { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = palette.accent,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun NowPlayingCard(
    currentSong: Song?, 
    isPlaying: Boolean,
    palette: StateColorScheme,
    onClick: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPlayRandom: () -> Unit
) {
    val scaleFactor by animateFloatAsState(
        targetValue = if (isPlaying) 1.02f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "playing_pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(145.dp)
            .graphicsLayer {
                scaleX = scaleFactor
                scaleY = scaleFactor
            }
            .clip(RoundedCornerShape(28.dp))
            .background(palette.card)
            .border(1.dp, palette.accent.copy(alpha = 0.25f), RoundedCornerShape(28.dp))
            .bounceClick(onClick = onClick)
    ) {
        // Downsampled background palette glow anchor
        Box(
            modifier = Modifier
                .size(140.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 24.dp, y = 24.dp)
                .background(palette.accent.copy(alpha = 0.12f), CircleShape)
                .blur(36.dp)
        )

        // Audio-Reactive Decoupled Waveform Preview on Dashboard
        val waveAmplitude = rememberDecoupledWaveform(isPlaying)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(24.dp)
                .height(36.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            waveAmplitude.take(6).forEach { level ->
                val barHeight by animateFloatAsState(
                    targetValue = level * 36.dp.value,
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow),
                    label = "wave_h"
                )
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(barHeight.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(22.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.accent.copy(alpha = 0.15f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (currentSong == null) {
                            Icons.Default.MusicNote
                        } else if (isPlaying) {
                            Icons.Default.MusicNote
                        } else {
                            Icons.Default.Pause
                        },
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (currentSong == null) {
                            "IMMUNE TO SILENCE"
                        } else if (isPlaying) {
                            "NOW ECHOING"
                        } else {
                            "QUEUED IDLE"
                        },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = palette.accent,
                        letterSpacing = 1.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = currentSong?.title ?: "Immune to Silence",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = currentSong?.let { "${it.artist} • ${formatDuration(it.duration)}" } ?: "Tap the play button to start a random audio drift",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentSong == null) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                                .bounceClick { onPlayRandom() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play Random",
                                tint = Color.Black,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    } else {
                        NowPlayingCardButton(
                            icon = androidx.compose.material.icons.Icons.Default.SkipPrevious,
                            contentDescription = "Previous Song",
                            palette = palette,
                            onClick = onPrevious
                        )
                        NowPlayingCardButton(
                            icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            palette = palette,
                            onClick = onTogglePlay
                        )
                        NowPlayingCardButton(
                            icon = androidx.compose.material.icons.Icons.Default.SkipNext,
                            contentDescription = "Next Song",
                            palette = palette,
                            onClick = onNext
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatsCard(todayPlayTime: Float, palette: StateColorScheme, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(palette.card)
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(28.dp))
            .bounceClick { onClick() }
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF10B981).copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.TrendingUp, 
                    contentDescription = null, 
                    tint = Color(0xFF34D399), 
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = "${todayPlayTime.toInt()} MIN",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color.White
                )
                Text(
                    text = "TODAY PLAYTIME",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
fun SmallCard(
    title: String, 
    icon: androidx.compose.ui.graphics.vector.ImageVector, 
    iconColor: Color, 
    palette: StateColorScheme,
    modifier: Modifier = Modifier, 
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(palette.card)
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(24.dp))
            .bounceClick(onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon, 
            contentDescription = title, 
            tint = iconColor, 
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = title.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
fun RecentLibraryCard(
    songs: List<Song>, 
    viewModel: MusicViewModel,
    palette: StateColorScheme,
    onSongClick: (Song) -> Unit, 
    onViewAll: () -> Unit
) {
    val context = LocalContext.current
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsState()
    val showCovers by viewModel.showCovers.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(palette.card)
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(28.dp))
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "RECENT AUDIO ARCHIVE",
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.2.sp
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.accent.copy(alpha = 0.1f))
                    .clickable(onClick = onViewAll)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "VIEW ALL",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    color = palette.accent,
                    letterSpacing = 0.5.sp
                )
            }
        }

        // Real-time Song Sorting Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val sortType by viewModel.sortType.collectAsState()
            val sortAscending by viewModel.sortAscending.collectAsState()
            var showSortDropdown by remember { mutableStateOf(false) }

            Text("Sort:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
            Box {
                Text(
                    text = if (sortType == "Name") "Alphabetical" else "Date Added",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent,
                    modifier = Modifier
                        .clickable { showSortDropdown = true }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
                DropdownMenu(
                    expanded = showSortDropdown,
                    onDismissRequest = { showSortDropdown = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Alphabetical") },
                        onClick = {
                            viewModel.setSorting("Name", sortAscending)
                            showSortDropdown = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Date Added") },
                        onClick = {
                            viewModel.setSorting("Date Added", sortAscending)
                            showSortDropdown = false
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            IconButton(
                onClick = { viewModel.setSorting(sortType, !sortAscending) },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = if (sortAscending) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                    contentDescription = "Sort Direction",
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val displaySongs = recentlyPlayed.take(5)
            if (displaySongs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Your offline storage is clear.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            } else {
                displaySongs.forEach { song ->
                    key(song.id) { // Stable keys compilation discipline
                        var isContextMenuExpanded by remember { mutableStateOf(false) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClick { onSongClick(song) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp), 
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                             ) {
                                var hasArtError by remember(song.id) { mutableStateOf(false) }
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.background),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (showCovers && !hasArtError) {
                                        val albumArtUri = "content://media/external/audio/albumart/${song.albumId}"
                                        coil.compose.AsyncImage(
                                            model = albumArtUri,
                                            contentDescription = "Song cover",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                            onError = { hasArtError = true }
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.MusicNote,
                                            contentDescription = "Music Note",
                                            tint = palette.accent.copy(alpha = 0.6f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = song.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${song.artist} • ${formatDuration(song.duration)}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            
                            Box {
                                IconButton(onClick = { isContextMenuExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert, 
                                        contentDescription = "Options", 
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant, 
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = isContextMenuExpanded,
                                    onDismissRequest = { isContextMenuExpanded = false },
                                    modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Play Song") },
                                        leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, tint = palette.accent) },
                                        onClick = {
                                            isContextMenuExpanded = false
                                            onSongClick(song)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Add to Queue") },
                                        leadingIcon = { Icon(Icons.Default.Queue, contentDescription = null, tint = palette.accent) },
                                        onClick = {
                                            isContextMenuExpanded = false
                                            val q = viewModel.queue.value.toMutableList()
                                            q.add(song)
                                            viewModel.setQueue(q)
                                            android.widget.Toast.makeText(context, "${song.title} added to queue", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Toggle Favorite") },
                                        leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFFEF4444)) },
                                        onClick = {
                                            isContextMenuExpanded = false
                                            viewModel.toggleLike(song.id)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Add to Playlist") },
                                        leadingIcon = { Icon(Icons.Default.PlaylistAdd, contentDescription = null, tint = palette.accent) },
                                        onClick = {
                                            isContextMenuExpanded = false
                                            viewModel.requestAddToPlaylist(song)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share Track") },
                                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                                        onClick = {
                                            isContextMenuExpanded = false
                                            android.widget.Toast.makeText(context, "Sharing ${song.title}...", android.widget.Toast.LENGTH_SHORT).show()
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

@Composable
fun MiniPlayer(
    song: Song,
    isPlaying: Boolean,
    onPlayPauseToggle: () -> Unit,
    onPlayerClick: () -> Unit
) {
    val palette = PaletteProvider.animateColorPalette(isPlaying, song)

    Box(modifier = Modifier.padding(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(palette.card)
                .border(1.dp, palette.accent.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                .clickable(onClick = onPlayerClick)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp), 
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = song.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 140.dp)
                    )
                    Text(
                        text = song.artist,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 140.dp)
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp), 
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .clickable { onPlayPauseToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play Control",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

fun formatDuration(durationMs: Long): String {
    val totalSeconds = durationMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%d:%02d", minutes, seconds)
}
