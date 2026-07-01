package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Song
import com.example.ui.MusicViewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

@Composable
fun LibraryContent(
    songs: List<Song>, 
    title: String, 
    viewModel: MusicViewModel,
    onSongClick: (Song) -> Unit,
    isLikedSection: Boolean = false,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val showCovers by viewModel.showCovers.collectAsState()
    val authLiked by viewModel.likedSongs.collectAsState()
    val importedSongs by viewModel.importedSongs.collectAsState()

    var isMultiSelectMode by remember { mutableStateOf(false) }
    var selectedSongs by remember { mutableStateOf(setOf<Song>()) }

    if (isLikedSection) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.library_banner),
                    contentDescription = "Library Banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f))
                )
                
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Go Back",
                            tint = Color.White
                        )
                    }
                }

                Text(
                    text = title.uppercase(),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 2.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(24.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (songs.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No liked songs yet.\nTap the heart icon on any song to add it here.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    items(songs) { song ->
                        SongRow(
                            song = song,
                            onAddToQueue = { 
                                val q = viewModel.queue.value.toMutableList()
                                q.add(song)
                                viewModel.setQueue(q)
                            },
                            onToggleLike = { viewModel.toggleLike(song.id) },
                            onAddToPlaylist = { viewModel.requestAddToPlaylist(it) },
                            showCovers = showCovers
                        ) { onSongClick(song) }
                    }
                }
            }
        }
    } else {
        var selectedTabIndex by remember { mutableStateOf(0) }
        val tabs = listOf("Favorites", "Tracks", "Imported", "Albums", "Artists", "Genres", "Folders")

        // Grouping logic
        val favoriteSongs = songs.filter { it.id in authLiked }
        val allTracks = songs
        
        val albums by remember(songs) { derivedStateOf { songs.groupBy { it.album } } }
        val artists by remember(songs) { derivedStateOf { songs.groupBy { it.artist } } }
        val genres by remember(songs) { derivedStateOf { songs.groupBy { it.genre } } }
        val folders by remember(songs) { derivedStateOf { songs.groupBy { it.folderName } } }

        val activeList = when (selectedTabIndex) {
            0 -> favoriteSongs
            1 -> allTracks
            2 -> importedSongs
            else -> emptyList()
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.library_banner),
                    contentDescription = "Library Banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f))
                )

                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Go Back",
                            tint = Color.White
                        )
                    }
                }

                Text(
                    text = title.uppercase(),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 2.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(24.dp)
                )
            }
            
            ScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = Color.Transparent,
                edgePadding = 16.dp,
                divider = {}
            ) {
                tabs.forEachIndexed { index, tabTitle ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { 
                            selectedTabIndex = index 
                            isMultiSelectMode = false
                            selectedSongs = emptySet()
                        },
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = tabTitle,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTabIndex == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
            // Sorting & Importer Controls Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sortType by viewModel.sortType.collectAsState()
                val sortAscending by viewModel.sortAscending.collectAsState()
                var showSortDropdown by remember { mutableStateOf(false) }

                Text(
                    text = "Sort:", 
                    fontSize = 11.sp, 
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
                Box {
                    Text(
                        text = if (sortType == "Name") "Alphabetical" else "Date Added",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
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

                IconButton(
                    onClick = { viewModel.setSorting(sortType, !sortAscending) },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = if (sortAscending) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                        contentDescription = "Sort Direction",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // File Importer Launcher
                val launcher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenMultipleDocuments(),
                    onResult = { uris ->
                        if (uris.isNotEmpty()) {
                            viewModel.importLocalSongs(uris, context)
                        }
                    }
                )

                Button(
                    onClick = {
                        try {
                            launcher.launch(arrayOf("audio/*"))
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import Files", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // Checklist Toggle for Multi-Select
                if (selectedTabIndex in 0..2) {
                    IconButton(
                        onClick = { 
                            isMultiSelectMode = !isMultiSelectMode
                            if (!isMultiSelectMode) {
                                selectedSongs = emptySet()
                            }
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (isMultiSelectMode) Icons.Default.Close else Icons.Default.Checklist,
                            contentDescription = "Toggle Multi-Select",
                            tint = if (isMultiSelectMode) Color.Red else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    when (selectedTabIndex) {
                        0, 1, 2 -> {
                            if (activeList.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 40.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val noSongsText = when (selectedTabIndex) {
                                            0 -> "No favorite songs found.\nTap the heart icon on your tracks to add them here."
                                            1 -> "No audio tracks found on this device."
                                            else -> "No imported tracks.\nTap 'Import Files' to load audio from local storage."
                                        }
                                        Text(
                                            text = noSongsText,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            } else {
                                items(activeList) { song ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (isMultiSelectMode) {
                                            Checkbox(
                                                checked = song in selectedSongs,
                                                onCheckedChange = { checked ->
                                                    selectedSongs = if (checked) {
                                                        selectedSongs + song
                                                    } else {
                                                        selectedSongs - song
                                                    }
                                                },
                                                modifier = Modifier.padding(end = 4.dp)
                                            )
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            SongRow(
                                                song = song,
                                                onAddToQueue = { 
                                                    val q = viewModel.queue.value.toMutableList()
                                                    q.add(song)
                                                    viewModel.setQueue(q)
                                                },
                                                onToggleLike = { viewModel.toggleLike(song.id) },
                                                onAddToPlaylist = { viewModel.requestAddToPlaylist(it) },
                                                showCovers = showCovers
                                            ) {
                                                if (isMultiSelectMode) {
                                                    val checked = song in selectedSongs
                                                    selectedSongs = if (!checked) {
                                                        selectedSongs + song
                                                    } else {
                                                        selectedSongs - song
                                                    }
                                                } else {
                                                    onSongClick(song)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        3 -> {
                            items(albums.keys.toList()) { album ->
                                GroupRow(title = album ?: "Unknown Album", count = albums[album]?.size ?: 0, icon = Icons.Default.Album)
                            }
                        }
                        4 -> {
                            items(artists.keys.toList()) { artist ->
                                GroupRow(title = artist ?: "Unknown Artist", count = artists[artist]?.size ?: 0, icon = Icons.Default.Person)
                            }
                        }
                        5 -> {
                            items(genres.keys.toList()) { genre ->
                                GroupRow(title = genre ?: "Unknown Genre", count = genres[genre]?.size ?: 0, icon = Icons.Default.Album)
                            }
                        }
                        6 -> {
                            items(folders.keys.toList()) { folder ->
                                GroupRow(title = folder ?: "Root Folder", count = folders[folder]?.size ?: 0, icon = Icons.Default.Folder)
                            }
                        }
                    }
                }

                // Floating Multi-Select Operation Drawer
                if (isMultiSelectMode && selectedSongs.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(16.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        tonalElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedSongs.size} Selected",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(
                                    onClick = {
                                        viewModel.setQueue(selectedSongs.toList())
                                        if (selectedSongs.isNotEmpty()) {
                                            viewModel.playSong(selectedSongs.first())
                                        }
                                        isMultiSelectMode = false
                                        selectedSongs = emptySet()
                                    }
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Play Selected", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(
                                    onClick = {
                                        val currentQueue = viewModel.queue.value.toMutableList()
                                        currentQueue.addAll(selectedSongs)
                                        viewModel.setQueue(currentQueue)
                                        isMultiSelectMode = false
                                        selectedSongs = emptySet()
                                    }
                                ) {
                                    Icon(Icons.Default.Queue, contentDescription = "Queue Selected", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(
                                    onClick = {
                                        selectedSongs.forEach { song ->
                                            viewModel.requestAddToPlaylist(song)
                                        }
                                        isMultiSelectMode = false
                                        selectedSongs = emptySet()
                                    }
                                ) {
                                    Icon(Icons.Default.PlaylistAdd, contentDescription = "Add Selected to Playlist", tint = MaterialTheme.colorScheme.primary)
                                }
                                if (selectedTabIndex == 2) { // Imported tab
                                    IconButton(
                                        onClick = {
                                            viewModel.removeImportedSongs(selectedSongs.toList())
                                            isMultiSelectMode = false
                                            selectedSongs = emptySet()
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Selected Files", tint = Color.Red)
                                    }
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
fun GroupRow(title: String, count: Int, icon: ImageVector) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .clickable { /* Handle group click to show list of songs */ }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text("$count Tracks", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
