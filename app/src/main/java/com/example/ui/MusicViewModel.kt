package com.example.ui

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.example.ui.screens.PaletteProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.MediaRepository
import com.example.data.Song
import com.example.service.PlaybackService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class Playlist(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val songIds: List<Long> = emptyList()
)

class MusicViewModel(
    private val mediaRepository: MediaRepository
) : ViewModel() {

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _likedSongs = MutableStateFlow<Set<Long>>(emptySet())
    val likedSongs: StateFlow<Set<Long>> = _likedSongs.asStateFlow()

    private val _todayPlayTimeMinutes = MutableStateFlow(0f)
    val todayPlayTimeMinutes: StateFlow<Float> = _todayPlayTimeMinutes.asStateFlow()

    private val _showCovers = MutableStateFlow(true)
    val showCovers: StateFlow<Boolean> = _showCovers.asStateFlow()

    private val _interfaceScale = MutableStateFlow(1.0f)
    val interfaceScale: StateFlow<Float> = _interfaceScale.asStateFlow()

    private val _recentlyPlayed = MutableStateFlow<List<Song>>(emptyList())
    val recentlyPlayed: StateFlow<List<Song>> = _recentlyPlayed.asStateFlow()

    private val _importedSongs = MutableStateFlow<List<Song>>(emptyList())
    val importedSongs: StateFlow<List<Song>> = _importedSongs.asStateFlow()

    private val _equalizerPreset = MutableStateFlow("Flat")
    val equalizerPreset: StateFlow<String> = _equalizerPreset.asStateFlow()

    private val _equalizerBands = MutableStateFlow(listOf(0f, 0f, 0f, 0f, 0f))
    val equalizerBands: StateFlow<List<Float>> = _equalizerBands.asStateFlow()

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val _songToAddToPlaylist = MutableStateFlow<Song?>(null)
    val songToAddToPlaylist: StateFlow<Song?> = _songToAddToPlaylist.asStateFlow()

    // 0: Off, 1: All, 2: One
    private val _repeatMode = MutableStateFlow(0)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _shuffleModeEnabled = MutableStateFlow(false)
    val shuffleModeEnabled: StateFlow<Boolean> = _shuffleModeEnabled.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _username = MutableStateFlow("user")
    val username: StateFlow<String> = _username.asStateFlow()

    private val _lifetimePlays = MutableStateFlow(0)
    val lifetimePlays: StateFlow<Int> = _lifetimePlays.asStateFlow()

    private val _totalPlayTimeMinutes = MutableStateFlow(0f)
    val totalPlayTimeMinutes: StateFlow<Float> = _totalPlayTimeMinutes.asStateFlow()

    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _searchPlayedIds = MutableStateFlow<List<Long>>(emptyList())
    val searchPlayedIds: StateFlow<List<Long>> = _searchPlayedIds.asStateFlow()

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue.asStateFlow()

    private val _sortType = MutableStateFlow("Name") // "Name", "Date Added"
    val sortType: StateFlow<String> = _sortType.asStateFlow()

    private val _sortAscending = MutableStateFlow(true)
    val sortAscending: StateFlow<Boolean> = _sortAscending.asStateFlow()

    private var mediaControllerFuture: ListenableFuture<MediaController>? = null
    var mediaController: MediaController? = null
        private set
        
    private var sharedPrefs: android.content.SharedPreferences? = null

    init {
        // Real-time play time tracker
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(1000L)
                if (_isPlaying.value) {
                    addPlayTime(1f / 60f) // Add one second of playing time in minutes securely
                }
            }
        }
    }

    private fun getCurrentDateString(): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        return sdf.format(java.util.Date())
    }

    private fun checkAndResetTodayPlayTime() {
        val todayStr = getCurrentDateString()
        val lastDate = sharedPrefs?.getString("last_played_date", "") ?: ""
        if (lastDate != todayStr) {
            _todayPlayTimeMinutes.value = 0f
            sharedPrefs?.edit()?.putString("last_played_date", todayStr)?.putFloat("today_play_time_minutes", 0f)?.apply()
        }
    }

    fun loadPlaylists() {
        val raw = sharedPrefs?.getString("playlists_data", "") ?: ""
        if (raw.isEmpty()) {
            _playlists.value = emptyList()
            return
        }
        val list = mutableListOf<Playlist>()
        val parts = raw.split(";;")
        for (part in parts) {
            if (part.isEmpty()) continue
            val fields = part.split("##")
            if (fields.size >= 2) {
                val id = fields[0]
                val name = fields[1]
                val idsStr = if (fields.size >= 3) fields[2] else ""
                val songIds = if (idsStr.isEmpty()) emptyList() else idsStr.split(",").mapNotNull { it.toLongOrNull() }
                list.add(Playlist(id, name, songIds))
            }
        }
        _playlists.value = list
    }

    fun savePlaylists() {
        val serialized = _playlists.value.joinToString(";;") { playlist ->
            val idsStr = playlist.songIds.joinToString(",")
            "${playlist.id}##${playlist.name}##$idsStr"
        }
        sharedPrefs?.edit()?.putString("playlists_data", serialized)?.apply()
    }

    fun initializeController(context: Context) {
        if (sharedPrefs == null) {
            sharedPrefs = context.getSharedPreferences("vrag_prefs", Context.MODE_PRIVATE)
            
            val likes = sharedPrefs?.getStringSet("liked_songs", emptySet()) ?: emptySet()
            _likedSongs.value = likes.mapNotNull { it.toLongOrNull() }.toSet()
            
            // Profile & Stats Loading
            _username.value = sharedPrefs?.getString("profile_username", "user") ?: "user"
            _lifetimePlays.value = sharedPrefs?.getInt("lifetime_plays", 0) ?: 0
            _totalPlayTimeMinutes.value = sharedPrefs?.getFloat("total_play_time_minutes", 0f) ?: 0f
            _todayPlayTimeMinutes.value = sharedPrefs?.getFloat("today_play_time_minutes", 0f) ?: 0f
            checkAndResetTodayPlayTime()

            _showCovers.value = sharedPrefs?.getBoolean("settings_show_covers", true) ?: true
            _interfaceScale.value = sharedPrefs?.getFloat("settings_interface_scale", 1.0f) ?: 1.0f
            loadPlaylists()

            _equalizerPreset.value = sharedPrefs?.getString("equalizer_preset", "Flat") ?: "Flat"
            val savedBands = sharedPrefs?.getString("equalizer_bands", "0,0,0,0,0") ?: "0,0,0,0,0"
            _equalizerBands.value = savedBands.split(",").map { it.toFloatOrNull() ?: 0f }

            // Customizable colors loading safely
            val baseColorHex = sharedPrefs?.getString("color_app_base", "#06B6D4") ?: "#06B6D4"
            val playingColorHex = sharedPrefs?.getString("color_music_playing", "#F43F5E") ?: "#F43F5E"
            val pauseColorHex = sharedPrefs?.getString("color_music_pause", "#94A3B8") ?: "#94A3B8"
            
            try {
                PaletteProvider.customBaseColor = Color(android.graphics.Color.parseColor(baseColorHex))
                PaletteProvider.customPlayingColor = Color(android.graphics.Color.parseColor(playingColorHex))
                PaletteProvider.customPauseColor = Color(android.graphics.Color.parseColor(pauseColorHex))
            } catch (e: Exception) {
                e.printStackTrace()
            }

            // Searches Loading
            val searches = sharedPrefs?.getString("recent_searches", "") ?: ""
            if (searches.isNotEmpty()) {
                _recentSearches.value = searches.split(",").filter { it.isNotEmpty() }
            }
            
            val searchPlayed = sharedPrefs?.getString("search_played_song_ids", "") ?: ""
            if (searchPlayed.isNotEmpty()) {
                _searchPlayedIds.value = searchPlayed.split(",").mapNotNull { it.toLongOrNull() }
            }
        }
        if (mediaControllerFuture != null) return
        
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        mediaControllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        mediaControllerFuture?.addListener({
            val controller = mediaControllerFuture?.get()
            mediaController = controller
            controller?.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        playNext()
                    }
                }
                override fun onIsPlayingChanged(playing: Boolean) {
                    _isPlaying.value = playing
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    mediaItem?.mediaId?.toLongOrNull()?.let { songId ->
                        val matchedSong = _songs.value.find { it.id == songId }
                        if (matchedSong != null && _currentSong.value?.id != matchedSong.id) {
                            _currentSong.value = matchedSong
                            incrementLifetimePlays()
                        }
                    }
                }
            })
        }, MoreExecutors.directExecutor())
    }

    fun releaseController() {
        mediaControllerFuture?.let {
            MediaController.releaseFuture(it)
            mediaController = null
            mediaControllerFuture = null
        }
    }

    fun loadMedia() {
        viewModelScope.launch {
            val audioFiles = mediaRepository.getAudioFiles().toMutableList()
            
            // Load imported URIs from shared preferences
            val context = com.example.VragApplication.diContainer.context
            val importedUrisStr = sharedPrefs?.getString("imported_song_uris", "") ?: ""
            val importedList = mutableListOf<Song>()
            if (importedUrisStr.isNotEmpty()) {
                val uriStrings = importedUrisStr.split(",")
                uriStrings.forEach { uriStr ->
                    try {
                        val uri = android.net.Uri.parse(uriStr)
                        val song = getSongFromUri(context, uri)
                        if (song != null) {
                            importedList.add(song)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
            _importedSongs.value = importedList
            
            val fullList = audioFiles + importedList
            _songs.value = fullList
            applySortingAndQueue()
            
            val savedRecents = sharedPrefs?.getString("settings_recently_played", "") ?: ""
            if (savedRecents.isNotEmpty()) {
                val idList = savedRecents.split(",").mapNotNull { it.toLongOrNull() }
                val recentsList = idList.mapNotNull { id -> fullList.find { it.id == id } }
                _recentlyPlayed.value = recentsList
            } else {
                _recentlyPlayed.value = fullList.take(5)
            }
        }
    }

    private fun getSongFromUri(context: android.content.Context, uri: android.net.Uri): Song? {
        val projection = arrayOf(
            android.provider.MediaStore.Audio.Media._ID,
            android.provider.MediaStore.Audio.Media.TITLE,
            android.provider.MediaStore.Audio.Media.ARTIST,
            android.provider.MediaStore.Audio.Media.ALBUM,
            android.provider.MediaStore.Audio.Media.DURATION,
            android.provider.MediaStore.Audio.Media.ALBUM_ID,
            android.provider.MediaStore.Audio.Media.DATA
        )
        try {
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idCol = cursor.getColumnIndex(android.provider.MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndex(android.provider.MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndex(android.provider.MediaStore.Audio.Media.ARTIST)
                    val albumCol = cursor.getColumnIndex(android.provider.MediaStore.Audio.Media.ALBUM)
                    val durationCol = cursor.getColumnIndex(android.provider.MediaStore.Audio.Media.DURATION)
                    val albumIdCol = cursor.getColumnIndex(android.provider.MediaStore.Audio.Media.ALBUM_ID)
                    val dataCol = cursor.getColumnIndex(android.provider.MediaStore.Audio.Media.DATA)

                    val id = if (idCol != -1) cursor.getLong(idCol) else uri.hashCode().toLong()
                    val title = if (titleCol != -1) cursor.getString(titleCol) ?: "Unknown Track" else "Unknown Track"
                    val artist = if (artistCol != -1) cursor.getString(artistCol) ?: "Unknown Artist" else "Unknown Artist"
                    val album = if (albumCol != -1) cursor.getString(albumCol) ?: "Unknown Album" else "Unknown Album"
                    val duration = if (durationCol != -1) cursor.getLong(durationCol) else 0L
                    val albumId = if (albumIdCol != -1) cursor.getLong(albumIdCol) else -1L
                    val path = if (dataCol != -1) cursor.getString(dataCol) ?: "" else ""

                    return Song(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        duration = duration,
                        uri = uri,
                        albumId = albumId,
                        path = path
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        // Fallback
        val displayName = uri.lastPathSegment ?: "Imported Song"
        return Song(
            id = uri.hashCode().toLong(),
            title = displayName.removeSuffix(".mp3").removeSuffix(".wav").removeSuffix(".m4a"),
            artist = "Imported",
            album = "Local File",
            duration = 0L,
            uri = uri,
            albumId = -1L
        )
    }

    fun importLocalSongs(uris: List<android.net.Uri>, context: android.content.Context) {
        viewModelScope.launch {
            val newList = _importedSongs.value.toMutableList()
            uris.forEach { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                
                val parsedSong = getSongFromUri(context, uri)
                if (parsedSong != null && newList.none { it.id == parsedSong.id }) {
                    newList.add(parsedSong)
                }
            }
            _importedSongs.value = newList
            val uriStrings = newList.map { it.uri.toString() }.joinToString(",")
            sharedPrefs?.edit()?.putString("imported_song_uris", uriStrings)?.apply()
            
            loadMedia()
        }
    }

    fun removeImportedSongs(songsToRemove: List<Song>) {
        viewModelScope.launch {
            val newList = _importedSongs.value.toMutableList()
            newList.removeAll(songsToRemove)
            _importedSongs.value = newList
            val uriStrings = newList.map { it.uri.toString() }.joinToString(",")
            sharedPrefs?.edit()?.putString("imported_song_uris", uriStrings)?.apply()
            
            loadMedia()
        }
    }

    fun setUsername(name: String) {
        _username.value = name
        sharedPrefs?.edit()?.putString("profile_username", name)?.apply()
    }

    fun incrementLifetimePlays() {
        val next = _lifetimePlays.value + 1
        _lifetimePlays.value = next
        sharedPrefs?.edit()?.putInt("lifetime_plays", next)?.apply()
    }

    fun addPlayTime(minutes: Float) {
        val nextTotal = _totalPlayTimeMinutes.value + minutes
        _totalPlayTimeMinutes.value = nextTotal
        
        checkAndResetTodayPlayTime()
        val nextToday = _todayPlayTimeMinutes.value + minutes
        _todayPlayTimeMinutes.value = nextToday
        
        sharedPrefs?.edit()
            ?.putFloat("total_play_time_minutes", nextTotal)
            ?.putFloat("today_play_time_minutes", nextToday)
            ?.apply()
    }

    fun setShowCovers(show: Boolean) {
        _showCovers.value = show
        sharedPrefs?.edit()?.putBoolean("settings_show_covers", show)?.apply()
    }

    fun setInterfaceScale(scale: Float) {
        _interfaceScale.value = scale
        sharedPrefs?.edit()?.putFloat("settings_interface_scale", scale)?.apply()
    }

    fun setEqualizerPreset(preset: String) {
        _equalizerPreset.value = preset
        sharedPrefs?.edit()?.putString("equalizer_preset", preset)?.apply()
    }

    fun setEqualizerBands(bands: List<Float>) {
        _equalizerBands.value = bands
        sharedPrefs?.edit()?.putString("equalizer_bands", bands.joinToString(","))?.apply()
    }

    fun playRandomSong() {
        if (_songs.value.isNotEmpty()) {
            val randomSong = _songs.value.random()
            playSong(randomSong)
        }
    }

    fun createPlaylist(name: String) {
        val newList = _playlists.value.toMutableList()
        newList.add(Playlist(name = name))
        _playlists.value = newList
        savePlaylists()
    }

    fun renamePlaylist(id: String, newName: String) {
        val newList = _playlists.value.map {
            if (it.id == id) it.copy(name = newName) else it
        }
        _playlists.value = newList
        savePlaylists()
    }

    fun deletePlaylist(id: String) {
        val newList = _playlists.value.filter { it.id != id }
        _playlists.value = newList
        savePlaylists()
    }

    fun addSongToPlaylist(playlistId: String, songId: Long) {
        val newList = _playlists.value.map {
            if (it.id == playlistId) {
                if (!it.songIds.contains(songId)) {
                    it.copy(songIds = it.songIds + songId)
                } else {
                    it
                }
            } else {
                it
            }
        }
        _playlists.value = newList
        savePlaylists()
    }

    fun removeSongFromPlaylist(playlistId: String, songId: Long) {
        val newList = _playlists.value.map {
            if (it.id == playlistId) {
                it.copy(songIds = it.songIds - songId)
            } else {
                it
            }
        }
        _playlists.value = newList
        savePlaylists()
    }

    fun playPlaylistRandom(playlistId: String) {
        val playlist = _playlists.value.find { it.id == playlistId } ?: return
        val playlistSongs = _songs.value.filter { it.id in playlist.songIds }
        if (playlistSongs.isEmpty()) return
        val randomized = playlistSongs.shuffled()
        setQueue(randomized)
        playSong(randomized[0])
    }

    fun requestAddToPlaylist(song: Song?) {
        _songToAddToPlaylist.value = song
    }

    fun addRecentSearch(query: String) {
        if (query.isBlank()) return
        val currentList = _recentSearches.value.toMutableList()
        currentList.remove(query)
        currentList.add(0, query)
        val cappedList = currentList.take(5)
        _recentSearches.value = cappedList
        sharedPrefs?.edit()?.putString("recent_searches", cappedList.joinToString(","))?.apply()
    }

    fun removeRecentSearch(query: String) {
        val currentList = _recentSearches.value.toMutableList()
        currentList.remove(query)
        _recentSearches.value = currentList
        sharedPrefs?.edit()?.putString("recent_searches", currentList.joinToString(","))?.apply()
    }

    fun clearRecentSearches() {
        _recentSearches.value = emptyList()
        sharedPrefs?.edit()?.putString("recent_searches", "")?.apply()
    }

    fun registerSearchPlayedSong(songId: Long) {
        val currentList = _searchPlayedIds.value.toMutableList()
        currentList.remove(songId)
        currentList.add(0, songId)
        val cappedList = currentList.take(15)
        _searchPlayedIds.value = cappedList
        sharedPrefs?.edit()?.putString("search_played_song_ids", cappedList.joinToString(","))?.apply()
    }

    fun updateThemeColor(parameter: String, hexString: String) {
        try {
            val colorObj = Color(android.graphics.Color.parseColor(hexString))
            when (parameter) {
                "base" -> {
                    PaletteProvider.customBaseColor = colorObj
                    sharedPrefs?.edit()?.putString("color_app_base", hexString)?.apply()
                }
                "playing" -> {
                    PaletteProvider.customPlayingColor = colorObj
                    sharedPrefs?.edit()?.putString("color_music_playing", hexString)?.apply()
                }
                "pause" -> {
                    PaletteProvider.customPauseColor = colorObj
                    sharedPrefs?.edit()?.putString("color_music_pause", hexString)?.apply()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun setSorting(type: String, ascending: Boolean) {
        _sortType.value = type
        _sortAscending.value = ascending
        applySortingAndQueue()
    }

    private fun applySortingAndQueue() {
        val sortedList = if (_sortType.value == "Name") {
            if (_sortAscending.value) {
                _songs.value.sortedBy { it.title.lowercase() }
            } else {
                _songs.value.sortedByDescending { it.title.lowercase() }
            }
        } else {
            // Sorting by Date Added
            if (_sortAscending.value) {
                _songs.value.sortedBy { it.dateAdded }
            } else {
                _songs.value.sortedByDescending { it.dateAdded }
            }
        }
        _songs.value = sortedList
        _queue.value = sortedList
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        if (fromIndex < 0 || fromIndex >= _queue.value.size || toIndex < 0 || toIndex >= _queue.value.size) return
        val list = _queue.value.toMutableList()
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        _queue.value = list
    }

    fun setQueue(list: List<Song>) {
        _queue.value = list
    }

    fun playSong(song: Song) {
        val controller = mediaController ?: return
        val currentQueue = _queue.value
        
        // Build the list of media items from the current queue
        val mediaItems = currentQueue.map { qSong ->
            MediaItem.Builder()
                .setUri(qSong.uri)
                .setMediaId(qSong.id.toString())
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(qSong.title)
                        .setArtist(qSong.artist)
                        .setAlbumTitle(qSong.album)
                        .setArtworkUri(android.net.Uri.parse("content://media/external/audio/albumart/${qSong.albumId}"))
                        .build()
                )
                .build()
        }
        
        if (mediaItems.isNotEmpty()) {
            controller.setMediaItems(mediaItems)
            val index = currentQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
            controller.seekTo(index, 0L)
        } else {
            val mediaItem = MediaItem.Builder()
                .setUri(song.uri)
                .setMediaId(song.id.toString())
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artist)
                        .setAlbumTitle(song.album)
                        .setArtworkUri(android.net.Uri.parse("content://media/external/audio/albumart/${song.albumId}"))
                        .build()
                )
                .build()
            controller.setMediaItem(mediaItem)
        }

        controller.prepare()
        controller.play()
        
        _currentSong.value = song
        _isPlaying.value = true
        incrementLifetimePlays()

        // Update recently played
        val currentRecents = _recentlyPlayed.value.toMutableList()
        currentRecents.remove(song)
        currentRecents.add(0, song)
        val updatedRecents = currentRecents.take(10)
        _recentlyPlayed.value = updatedRecents
        sharedPrefs?.edit()?.putString("settings_recently_played", updatedRecents.map { it.id }.joinToString(","))?.apply()
    }

    fun stopPlayback() {
        val controller = mediaController ?: return
        controller.pause()
        controller.seekTo(0, 0L)
        _isPlaying.value = false
        _currentSong.value = null
    }

    fun togglePlayback() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
            _isPlaying.value = false
        } else {
            controller.play()
            _isPlaying.value = true
        }
    }

    fun playNext() {
        val currentQueue = _queue.value
        if (currentQueue.isNotEmpty()) {
            if (currentQueue.size == 1) {
                playSong(currentQueue[0])
            } else {
                val currentId = _currentSong.value?.id
                var randomIndex = currentQueue.indices.random()
                while (currentQueue[randomIndex].id == currentId) {
                    randomIndex = currentQueue.indices.random()
                }
                playSong(currentQueue[randomIndex])
            }
        }
    }

    fun playPrevious() {
        val current = _currentSong.value ?: return
        val currentQueue = _queue.value
        val currentIndex = currentQueue.indexOfFirst { it.id == current.id }
        if (currentIndex > 0) {
            playSong(currentQueue[currentIndex - 1])
        } else if (currentQueue.isNotEmpty()) {
            playSong(currentQueue[currentQueue.size - 1]) // loop to last
        }
    }

    fun toggleLike(songId: Long) {
        val current = _likedSongs.value.toMutableSet()
        if (current.contains(songId)) {
            current.remove(songId)
        } else {
            current.add(songId)
        }
        _likedSongs.value = current
        sharedPrefs?.edit()?.putStringSet("liked_songs", current.map { it.toString() }.toSet())?.apply()
    }
    
    fun seekTo(position: Long) {
        mediaController?.seekTo(position)
    }

    fun toggleRepeatMode() {
        val nextMode = (_repeatMode.value + 1) % 3
        _repeatMode.value = nextMode
        mediaController?.repeatMode = when (nextMode) {
            1 -> androidx.media3.common.Player.REPEAT_MODE_ALL
            2 -> androidx.media3.common.Player.REPEAT_MODE_ONE
            else -> androidx.media3.common.Player.REPEAT_MODE_OFF
        }
    }

    fun toggleShuffleMode() {
        val nextMode = !_shuffleModeEnabled.value
        _shuffleModeEnabled.value = nextMode
        mediaController?.shuffleModeEnabled = nextMode
    }

    fun setPlaybackSpeed(speed: Float) {
        val params = androidx.media3.common.PlaybackParameters(speed)
        mediaController?.playbackParameters = params
        _playbackSpeed.value = speed
    }

    class Factory(private val repository: MediaRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MusicViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return MusicViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
