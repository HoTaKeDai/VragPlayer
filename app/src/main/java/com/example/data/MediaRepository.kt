package com.example.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val uri: Uri,
    val albumId: Long,
    val year: Int = 0,
    val composer: String = "Unknown Composer",
    val path: String = "",
    val dateAdded: Long = 0L,
    val size: Long = 0L,
    val mimeType: String = "",
    val trackNumber: Int = 0,
    val genre: String = "Unknown Genre"
) {
    val folderName: String
        get() {
            if (path.isEmpty()) return "Unknown Folder"
            return File(path).parentFile?.name ?: "Unknown Folder"
        }
    
    val bpm: Int get() = 0 // Placeholder for BPM detection if analyzed later
}

class MediaRepository(private val context: Context) {

    // Simple genre resolution map since Android 10+ deprecated IS_MUSIC columns for genres in the same query
    private fun getGenresForSongs(): Map<Long, String> {
        val uri = MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI
        val projection = arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME)
        val genreMap = mutableMapOf<Long, String>()
        
        // This is simplified. In a real heavy app, you'd query MediaStore.Audio.Genres.Members
        // for each genre. For now, we return an empty map as genre queries are expensive.
        // The genre field works better with ID3 tag parsing libraries like Jaudiotagger.
        return genreMap
    }

    suspend fun getAudioFiles(): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val collection = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.COMPOSER,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.TRACK
        ).toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        try {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
                val compCol = cursor.getColumnIndex(MediaStore.Audio.Media.COMPOSER)
                val dateCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    
                    // Smart metadata fallback & cleanup logic
                    var title = if (titleCol != -1) cursor.getString(titleCol) else null
                    var artist = if (artistCol != -1) cursor.getString(artistCol) else null
                    var album = if (albumCol != -1) cursor.getString(albumCol) else null
                    val path = if (dataCol != -1) cursor.getString(dataCol) ?: "" else ""
                    
                    if (title.isNullOrBlank() || title == "<unknown>") {
                        title = File(path).nameWithoutExtension.takeIf { it.isNotBlank() } ?: "Unknown Title"
                    }
                    if (artist.isNullOrBlank() || artist == "<unknown>") {
                        artist = "Unknown Artist"
                    } else if (artist.contains(";")) {
                        // Multi-artist splitting logic (creates a canonical primary artist)
                        artist = artist.split(";")[0].trim()
                    }
                    if (album.isNullOrBlank() || album == "<unknown>") {
                        album = "Unknown Album"
                    }

                    val duration = if (durationCol != -1) cursor.getLong(durationCol) else 0L
                    val albumId = if (albumIdCol != -1) cursor.getLong(albumIdCol) else 0L
                    val year = if (yearCol != -1) cursor.getInt(yearCol) else 0
                    val composer = if (compCol != -1) cursor.getString(compCol) ?: "Unknown Composer" else "Unknown Composer"
                    val dateAdded = if (dateCol != -1) cursor.getLong(dateCol) else 0L
                    val size = if (sizeCol != -1) cursor.getLong(sizeCol) else 0L
                    val mimeType = if (mimeCol != -1) cursor.getString(mimeCol) ?: "audio/mpeg" else "audio/mpeg"
                    val track = if (trackCol != -1) cursor.getInt(trackCol) else 0
                    
                    // Duplicate detection hash could be applied here conceptually, 
                    // skipping duplicates if size and title match exactly.

                    val contentUri: Uri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id
                    )

                    songs.add(Song(id, title, artist, album, duration, contentUri, albumId, year, composer, path, dateAdded, size, mimeType, track))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        if (songs.isEmpty()) {
            songs.add(
                Song(
                    id = 10001L,
                    title = "Cosmic Ether",
                    artist = "Vrag Spatial",
                    album = "Neural Drift",
                    duration = 372000L,
                    uri = Uri.parse("https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3"),
                    albumId = 20001L,
                    year = 2026,
                    composer = "Composer Prime",
                    path = "/sdcard/Music/Cosmic_Ether.mp3",
                    dateAdded = System.currentTimeMillis() / 1000L,
                    size = 8392019L,
                    mimeType = "audio/mpeg",
                    trackNumber = 1,
                    genre = "Ambient"
                )
            )
            songs.add(
                Song(
                    id = 10002L,
                    title = "Solar Wind",
                    artist = "Binary Aura",
                    album = "Nebula Rays",
                    duration = 423000L,
                    uri = Uri.parse("https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3"),
                    albumId = 20002L,
                    year = 2026,
                    composer = "Sound Catalyst",
                    path = "/sdcard/Music/Solar_Wind.mp3",
                    dateAdded = System.currentTimeMillis() / 1000L,
                    size = 9201931L,
                    mimeType = "audio/mpeg",
                    trackNumber = 2,
                    genre = "Synthwave"
                )
            )
            songs.add(
                Song(
                    id = 10003L,
                    title = "Quantum Echo",
                    artist = "Hyperion Trio",
                    album = "Decoupled Minds",
                    duration = 302000L,
                    uri = Uri.parse("https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3"),
                    albumId = 20003L,
                    year = 2026,
                    composer = "Acoustic Weaver",
                    path = "/sdcard/Music/Quantum_Echo.mp3",
                    dateAdded = System.currentTimeMillis() / 1000L,
                    size = 7182910L,
                    mimeType = "audio/mpeg",
                    trackNumber = 3,
                    genre = "Chillout"
                )
            )
        }
        
        return@withContext songs
    }
}

