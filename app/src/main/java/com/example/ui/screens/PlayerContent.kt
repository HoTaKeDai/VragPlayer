package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Song
import kotlinx.coroutines.delay
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerContent(
    song: Song?,
    isPlaying: Boolean,
    onPlayPauseToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onBack: () -> Unit,
    isLiked: Boolean,
    onLikeToggle: () -> Unit,
    currentPosition: Long,
    onSeek: (Long) -> Unit,
    repeatMode: Int,
    onRepeatToggle: () -> Unit,
    shuffleModeEnabled: Boolean,
    onShuffleToggle: () -> Unit,
    onNavigateToQueue: () -> Unit,
    playbackSpeed: Float = 1.0f,
    onSpeedChange: (Float) -> Unit = {},
    showCovers: Boolean = true
) {
    // Spatial Ambient Theme resolution
    val palette = PaletteProvider.animateColorPalette(isPlaying, song)
    
    // Immersive Mode (Minimal visual items to emphasize pure album essence)
    var isImmersiveMode by remember { mutableStateOf(false) }
    
    // Low performance overhead Spring system
    val springEaser = remember { 
        spring<Float>(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    // Gesture tracking variables for execution/anticipation animations
    var dragOffsetX by remember { mutableStateOf(0f) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    
    val animatedDragX by animateFloatAsState(targetValue = dragOffsetX, animationSpec = springEaser, label = "gest_x")
    val animatedDragY by animateFloatAsState(targetValue = dragOffsetY, animationSpec = springEaser, label = "gest_y")

    // Dynamic scale driven by audio state
    val scalePulse by animateFloatAsState(
        targetValue = if (isPlaying && !isImmersiveMode) 1.03f else if (isPlaying && isImmersiveMode) 1.10f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "art_glow_pulse"
    )

    // Decoupled wave generator (20Hz limit)
    val liveWaveform = rememberDecoupledWaveform(isPlaying)

    var showSpeedDialog by remember { mutableStateOf(false) }

    if (showSpeedDialog) {
        Dialog(onDismissRequest = { showSpeedDialog = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = palette.card,
                border = borderStroke(palette.accent.copy(alpha = 0.2f)),
                modifier = Modifier.padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        "Playback Speed", 
                        fontWeight = FontWeight.Black, 
                        fontSize = 20.sp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                    speeds.forEach { speed ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClick { 
                                    onSpeedChange(speed)
                                    showSpeedDialog = false
                                }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${speed}x", 
                                color = if(speed == playbackSpeed) palette.accent else Color.White,
                                fontWeight = if(speed == playbackSpeed) FontWeight.Black else FontWeight.Normal
                            )
                            if (speed == playbackSpeed) {
                                Icon(
                                    Icons.Default.Check, 
                                    contentDescription = "Active", 
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        // Gesture Evaluation: Drag Down to close
                        if (dragOffsetY > 180f) {
                            onBack()
                        }
                        // Swipe side-to-side to skip
                        else if (dragOffsetX > 160f) {
                            onPrevious()
                        } else if (dragOffsetX < -160f) {
                            onNext()
                        }
                        dragOffsetX = 0f
                        dragOffsetY = 0f
                    },
                    onDragCancel = {
                        dragOffsetX = 0f
                        dragOffsetY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragOffsetX += dragAmount.x
                        dragOffsetY += dragAmount.y
                    }
                )
            }
    ) {
        // Deep background spatial motion aura
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.6f)
                .graphicsLayer {
                    translationX = animatedDragX * 0.15f
                    translationY = animatedDragY * 0.15f + 20f
                }
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    )
                )
                .blur(90.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header panel (Fades out in Immersive Focus state)
            AnimatedVisibility(
                visible = !isImmersiveMode,
                enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { -it })
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(44.dp)
                            .background(palette.card.copy(alpha = 0.6f), CircleShape)
                            .clip(CircleShape)
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Collapse Screen",
                            tint = Color.White
                        )
                    }
                    
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "OFFLINE SOURCE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = "HI-FI DAC ACTIVE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = palette.accent,
                            letterSpacing = 0.5.sp
                        )
                    }

                    IconButton(
                        onClick = { isImmersiveMode = true },
                        modifier = Modifier
                            .size(44.dp)
                            .background(palette.card.copy(alpha = 0.6f), CircleShape)
                            .clip(CircleShape)
                    ) {
                        Icon(
                            Icons.Default.Fullscreen,
                            contentDescription = "Immersive Focus",
                            tint = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.4f))

            // Central Artwork Core
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 44.dp)
                    .aspectRatio(1f)
                    .graphicsLayer {
                        // Physical drag offset feedback (anticipation layer)
                        translationX = animatedDragX * 0.7f
                        translationY = animatedDragY * 0.7f
                        scaleX = scalePulse
                        scaleY = scalePulse
                    }
                    .bounceClick(enabled = isImmersiveMode) {
                        isImmersiveMode = false // Tap back to restore normal controls
                    },
                contentAlignment = Alignment.Center
            ) {
                // Dynamic backlight aura reflecting state frequency
                Box(
                    modifier = Modifier
                        .fillMaxSize(0.85f)
                        .background(palette.accent.copy(alpha = 0.35f), CircleShape)
                        .blur(50.dp)
                )
                
                // Actual Glassmorphic Album Core representation
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(40.dp))
                        .background(palette.card)
                        .border(1.5.dp, palette.accent.copy(alpha = 0.15f), RoundedCornerShape(40.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    var hasArtError by remember(song?.id) { mutableStateOf(false) }

                    if (showCovers && song != null && !hasArtError) {
                        val albumArtUri = "content://media/external/audio/albumart/${song.albumId}"
                        coil.compose.AsyncImage(
                            model = albumArtUri,
                            contentDescription = "Cover art",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            onError = { hasArtError = true }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .clip(CircleShape)
                                .background(palette.background),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(52.dp),
                                tint = palette.accent
                            )
                        }
                    }
                    
                    // Decoupled spectrum visualizer breathing on bottom of cover
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 24.dp)
                            .fillMaxWidth(0.6f)
                            .height(24.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        liveWaveform.take(12).forEach { level ->
                            val height by animateFloatAsState(
                                targetValue = level * 24.dp.value,
                                label = "cover_spect"
                            )
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(height.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent.copy(alpha = 0.7f))
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.4f))

            // Subscriptions Content section
            Column(
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .graphicsLayer {
                        translationY = animatedDragY * 0.2f
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Title Area
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song?.title ?: "Ambient Cosmos",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            letterSpacing = (-0.5).sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = song?.artist ?: "Unknown Space",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.card)
                            .bounceClick(onClick = onLikeToggle),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like Track",
                            tint = if (isLiked) Color(0xFFF43F5E) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // High Fidelity Audio spectrum node representation
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    liveWaveform.forEachIndexed { i, level ->
                        val barColor = if (currentPosition.toFloat() / (song?.duration ?: 1) > i.toFloat() / 16f) {
                            palette.accent
                        } else {
                            palette.accent.copy(alpha = 0.2f)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((level * 28f).coerceAtLeast(4f).dp)
                                .clip(CircleShape)
                                .background(barColor)
                        )
                    }
                }

                // Slider seek controls
                val duration = song?.duration ?: 0L
                var sliderValue by remember(currentPosition) { 
                    mutableStateOf(if (duration > 0) currentPosition.toFloat() / duration else 0f)
                }
                var isDragging by remember { mutableStateOf(false) }

                Slider(
                    value = if (isDragging) sliderValue else if (duration > 0) currentPosition.toFloat() / duration else 0f,
                    onValueChange = { 
                        isDragging = true
                        sliderValue = it 
                    },
                    onValueChangeFinished = {
                        isDragging = false
                        onSeek((sliderValue * duration).toLong())
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = palette.accent.copy(alpha = 0.15f)
                    )
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val displayPosition = if (isDragging) (sliderValue * duration).toLong() else currentPosition
                    Text(
                        formatDuration(displayPosition), 
                        fontSize = 11.sp, 
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        formatDuration(duration), 
                        fontSize = 11.sp, 
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Controls Block
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onShuffleToggle) {
                        Icon(
                            Icons.Default.Shuffle, 
                            contentDescription = "Shuffle Mode", 
                            tint = if (shuffleModeEnabled) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(palette.card)
                            .border(1.dp, Color(0xFF1E293B), CircleShape)
                            .bounceClick(onClick = onPrevious),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.SkipPrevious, 
                            contentDescription = "Skip Previous", 
                            tint = Color.White, 
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                            .bounceClick(onClick = onPlayPauseToggle),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Toggle Play State",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(palette.card)
                            .border(1.dp, Color(0xFF1E293B), CircleShape)
                            .bounceClick(onClick = onNext),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.SkipNext, 
                            contentDescription = "Skip Next", 
                            tint = Color.White, 
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    
                    IconButton(onClick = onRepeatToggle) {
                        Icon(
                            when (repeatMode) {
                                1 -> Icons.Default.Repeat
                                2 -> Icons.Default.RepeatOne
                                else -> Icons.Default.Repeat
                            }, 
                            contentDescription = "Repeat Mode", 
                            tint = if (repeatMode != 0) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(26.dp))
                
                // Bottom tools drawer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showSpeedDialog = true }) {
                        Icon(
                            Icons.Default.Speed, 
                            contentDescription = "Audio Pitch/Speed", 
                            tint = if(playbackSpeed != 1.0f) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { /* Immersive Trigger click */ isImmersiveMode = !isImmersiveMode }) {
                        Icon(
                            Icons.Default.Waves, 
                            contentDescription = "Aura Engine", 
                            tint = if (isImmersiveMode) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onNavigateToQueue) {
                        Icon(
                            Icons.AutoMirrored.Filled.QueueMusic, 
                            contentDescription = "Media Queue", 
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

// Micro border block helper
private fun borderStroke(color: Color) = androidx.compose.foundation.BorderStroke(1.dp, color)
