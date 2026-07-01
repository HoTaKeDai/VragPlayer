package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Song
import com.example.ui.MusicViewModel

@Composable
fun SongRow(
    song: Song,
    onAddToQueue: ((Song) -> Unit)? = null,
    onToggleLike: ((Song) -> Unit)? = null,
    onAddToPlaylist: ((Song) -> Unit)? = null,
    showCovers: Boolean = true,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var isMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick { onClick() }
            .padding(vertical = 10.dp, horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp), 
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            var hasArtError by remember(song.id) { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1D1B20)),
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
                    Text(
                        text = song.title.take(2).uppercase(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column {
                Text(
                    text = song.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.artist,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        
        // Triple dot more option items
        Box {
            IconButton(
                onClick = { isMenuExpanded = true }
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            DropdownMenu(
                expanded = isMenuExpanded,
                onDismissRequest = { isMenuExpanded = false },
                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                DropdownMenuItem(
                    text = { Text("Play Now", color = MaterialTheme.colorScheme.onSurface) },
                    leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    onClick = {
                        isMenuExpanded = false
                        onClick()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to Queue", color = MaterialTheme.colorScheme.onSurface) },
                    leadingIcon = { Icon(Icons.Default.Queue, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    onClick = {
                        isMenuExpanded = false
                        if (onAddToQueue != null) {
                            onAddToQueue(song)
                        } else {
                            Toast.makeText(context, "${song.title} added to queue", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                DropdownMenuItem(
                    text = { Text("Toggle Favorite", color = MaterialTheme.colorScheme.onSurface) },
                    leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFFEF4444)) },
                    onClick = {
                        isMenuExpanded = false
                        onToggleLike?.invoke(song) ?: Toast.makeText(context, "Added to Favorites!", Toast.LENGTH_SHORT).show()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to Playlist", color = MaterialTheme.colorScheme.onSurface) },
                    leadingIcon = { Icon(Icons.Default.PlaylistAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    onClick = {
                        isMenuExpanded = false
                        onAddToPlaylist?.invoke(song)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Share Track", color = MaterialTheme.colorScheme.onSurface) },
                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                    onClick = {
                        isMenuExpanded = false
                        Toast.makeText(context, "Sharing ${song.title}...", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

@Composable
fun SearchContent(
    songs: List<Song>,
    viewModel: MusicViewModel,
    onSongClick: (Song) -> Unit
) {
    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }
    
    val recentSearches by viewModel.recentSearches.collectAsState()
    val searchPlayedIds by viewModel.searchPlayedIds.collectAsState()
    val showCovers by viewModel.showCovers.collectAsState()

    val filteredSongs = if (searchQuery.text.isEmpty()) {
        emptyList()
    } else {
        songs.filter { 
            it.title.contains(searchQuery.text, ignoreCase = true) || 
            it.artist.contains(searchQuery.text, ignoreCase = true) 
        }
    }

    // Resolve real songs played from search safely
    val searchPlayedSongs by remember(songs, searchPlayedIds) {
        derivedStateOf {
            searchPlayedIds.mapNotNull { id -> songs.find { it.id == id } }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, tint = MaterialTheme.colorScheme.onSurfaceVariant, contentDescription = null)
            Spacer(modifier = Modifier.width(12.dp))
            BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.weight(1f),
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { innerTextField ->
                    if (searchQuery.text.isEmpty()) {
                        Text("Search songs, artists...", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    }
                    innerTextField()
                }
            )
            if (searchQuery.text.isNotEmpty()) {
                Icon(
                    Icons.Default.Close,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDescription = "Clear",
                    modifier = Modifier.clickable { searchQuery = TextFieldValue("") }
                )
            }
        }
        
        if (searchQuery.text.isNotEmpty() && filteredSongs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No results found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (searchQuery.text.isEmpty()) {
                    // Recent Searches Section (Real and non-fake!)
                    if (recentSearches.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Recent Searches", 
                                    fontWeight = FontWeight.Bold, 
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "Clear All", 
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.clickable { viewModel.clearRecentSearches() }
                                )
                            }
                        }
                        items(recentSearches) { term ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { searchQuery = TextFieldValue(term) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Text(term, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Icon(
                                    Icons.Default.Close, 
                                    contentDescription = "Remove Search", 
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { viewModel.removeRecentSearch(term) }
                                )
                            }
                        }
                    }

                    // Songs Played via Search Section
                    if (searchPlayedSongs.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Recently Played from Search", 
                                fontWeight = FontWeight.Bold, 
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                        
                        items(searchPlayedSongs) { song ->
                            SongRow(
                                song = song,
                                onAddToQueue = { 
                                    // Add to flow queue
                                    val q = viewModel.queue.value.toMutableList()
                                    q.add(song)
                                    viewModel.setQueue(q)
                                },
                                onToggleLike = { viewModel.toggleLike(song.id) },
                                onAddToPlaylist = { viewModel.requestAddToPlaylist(it) },
                                showCovers = showCovers
                            ) {
                                viewModel.addRecentSearch(song.title)
                                viewModel.registerSearchPlayedSong(song.id)
                                onSongClick(song)
                            }
                        }
                    }
                } else {
                    // Search results
                    items(filteredSongs) { song ->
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
                            viewModel.addRecentSearch(searchQuery.text)
                            viewModel.registerSearchPlayedSong(song.id)
                            onSongClick(song)
                        }
                    }
                }
            }
        }
    }
}
