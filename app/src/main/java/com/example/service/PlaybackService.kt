package com.example.service

import android.app.PendingIntent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private var equalizer: android.media.audiofx.Equalizer? = null

    private val prefListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "equalizer_bands") {
            applyEqualizerSettings()
        }
    }

    override fun onCreate() {
        super.onCreate()
        
        player = ExoPlayer.Builder(this).build().apply {
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(C.USAGE_MEDIA)
                .build()
            setAudioAttributes(audioAttributes, true)
            setHandleAudioBecomingNoisy(true)
        }

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                    try {
                        equalizer?.release()
                        equalizer = android.media.audiofx.Equalizer(0, audioSessionId).apply {
                            enabled = true
                        }
                        applyEqualizerSettings()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        })

        val sharedPrefs = getSharedPreferences("vrag_prefs", android.content.Context.MODE_PRIVATE)
        sharedPrefs.registerOnSharedPreferenceChangeListener(prefListener)
        
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(pendingIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    private fun applyEqualizerSettings() {
        val eq = equalizer ?: return
        try {
            val sharedPrefs = getSharedPreferences("vrag_prefs", android.content.Context.MODE_PRIVATE)
            val bandsStr = sharedPrefs.getString("equalizer_bands", "0,0,0,0,0") ?: "0,0,0,0,0"
            val bandLevels = bandsStr.split(",").map { it.toFloatOrNull() ?: 0f }
            
            val numBands = eq.numberOfBands.toInt()
            for (i in 0 until minOf(numBands, bandLevels.size)) {
                val levelRange = eq.getBandLevelRange()
                val minLevel = levelRange[0]
                val maxLevel = levelRange[1]
                
                val chosenDb = bandLevels[i]
                val millibels = (chosenDb * 100).toInt().coerceIn(minLevel.toInt(), maxLevel.toInt())
                eq.setBandLevel(i.toShort(), millibels.toShort())
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        val sharedPrefs = getSharedPreferences("vrag_prefs", android.content.Context.MODE_PRIVATE)
        sharedPrefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        equalizer?.release()
        equalizer = null

        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
