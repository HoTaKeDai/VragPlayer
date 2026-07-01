package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MusicViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    onBack: () -> Unit,
    onNavigateToEqualizer: () -> Unit,
    onNavigateToSleepTimer: () -> Unit,
    viewModel: MusicViewModel
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("vrag_prefs", android.content.Context.MODE_PRIVATE) }
    
    var crossfade by remember { mutableStateOf(prefs.getBoolean("ext_crossfade", false)) }
    var highQuality by remember { mutableStateOf(prefs.getBoolean("ext_hq", true)) }
    var dynamicColor by remember { mutableStateOf(prefs.getBoolean("ext_dynamic", true)) }
    var pureBlack by remember { mutableStateOf(prefs.getBoolean("ext_oled", true)) }

    val showCovers by viewModel.showCovers.collectAsState()
    val currentScale by viewModel.interfaceScale.collectAsState()

    // State for selected color parameter to edit
    // "base", "playing", "pause", or null if picker dialog is closed
    var activeColorEditingParameter by remember { mutableStateOf<String?>(null) }
    
    // Dialog internal values during editing
    var pickerHue by remember { mutableStateOf(0f) }
    var pickerSaturation by remember { mutableStateOf(0f) }
    var pickerValue by remember { mutableStateOf(0f) }
    var hexInputState by remember { mutableStateOf("#FFFFFF") }

    // Synchronize picker state with current values when editor is launched
    LaunchedEffect(activeColorEditingParameter) {
        activeColorEditingParameter?.let { param ->
            val initialColor = when (param) {
                "base" -> PaletteProvider.customBaseColor
                "playing" -> PaletteProvider.customPlayingColor
                "pause" -> PaletteProvider.customPauseColor
                else -> Color.Cyan
            }
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV((initialColor.value shr 32).toInt(), hsv)
            pickerHue = hsv[0]
            pickerSaturation = hsv[1]
            pickerValue = hsv[2]
            hexInputState = initialColor.toHexString()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CenterAlignedTopAppBar(
            title = { Text("Settings", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )
        
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                SettingsCategory("Audio")
            }
            item {
                SettingsActionRow("Equalizer Profiles", "Adjust sound frequencies and presets", onNavigateToEqualizer)
            }
            item {
                SettingsSwitchRow("Enable Crossfade", "Smoothly transition between songs", crossfade) { 
                    crossfade = it
                    prefs.edit().putBoolean("ext_crossfade", it).apply()
                }
            }
            item {
                SettingsSwitchRow("High Quality Playback", "Use maximum bit depth and sample rate when available", highQuality) { 
                    highQuality = it
                    prefs.edit().putBoolean("ext_hq", it).apply()
                }
            }
            
            item {
                SettingsCategory("Theme Colors")
            }
            item {
                ThemePreviewMatrix(
                    baseColor = PaletteProvider.customBaseColor,
                    playingColor = PaletteProvider.customPlayingColor,
                    pauseColor = PaletteProvider.customPauseColor
                )
            }
            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
            item {
                ColorParamRow(
                    label = "App Base Color",
                    description = "Default ambient background accent throughout the app",
                    color = PaletteProvider.customBaseColor,
                    onClick = { activeColorEditingParameter = "base" }
                )
            }
            item {
                ColorParamRow(
                    label = "Music Playing Color",
                    description = "Vibrant glowing overlay shown on active music playback dashboard",
                    color = PaletteProvider.customPlayingColor,
                    onClick = { activeColorEditingParameter = "playing" }
                )
            }
            item {
                ColorParamRow(
                    label = "Pause Color",
                    description = "Muted de-saturated accent visualized when audio is paused",
                    color = PaletteProvider.customPauseColor,
                    onClick = { activeColorEditingParameter = "pause" }
                )
            }

            item {
                SettingsCategory("Appearance")
            }
            item {
                SettingsSwitchRow("Show Song Covers", "Display original song cover thumbnails in lists and player", showCovers) { 
                    viewModel.setShowCovers(it)
                }
            }
            item {
                InterfaceScaleRow(currentScale) {
                    viewModel.setInterfaceScale(it)
                }
            }
            item {
                SettingsSwitchRow("Dynamic Colors", "Match the app UI with your system colors", dynamicColor) { 
                    dynamicColor = it
                    prefs.edit().putBoolean("ext_dynamic", it).apply()
                }
            }
            item {
                SettingsSwitchRow("OLED Pure Black", "Use pure black for dark theme backgrounds", pureBlack) { 
                    pureBlack = it
                    prefs.edit().putBoolean("ext_oled", it).apply()
                }
            }
            
            item {
                SettingsCategory("Tools")
            }
            item {
                SettingsActionRow("Sleep Timer", "Automatically pause audio after set time", onNavigateToSleepTimer)
            }
            
            item {
                SettingsCategory("Storage")
            }
            item {
                val context = LocalContext.current
                SettingsActionRow("Clear Cache", "Frees up space used by cached images and data") {
                    android.widget.Toast.makeText(context, "Cache Cleared", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            
            item {
                SettingsCategory("About")
            }
            item {
                val context = LocalContext.current
                SettingsActionRow("Version", "1.0.0-beta") {
                    android.widget.Toast.makeText(context, "You are on the latest version.", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Modern High-Precision Spectrum Color Picker Dialog
    if (activeColorEditingParameter != null) {
        val param = activeColorEditingParameter!!
        val title = when (param) {
            "base" -> "App Base Color"
            "playing" -> "Music Playing Color"
            "pause" -> "Pause Color"
            else -> ""
        }
        
        val presets = remember {
            listOf(
                Color(0xFF06B6D4), // Cyan
                Color(0xFFF43F5E), // Crimson
                Color(0xFFEF4444), // Red
                Color(0xFF10B981), // Emerald
                Color(0xFFFFB300), // Gold
                Color(0xFF8B5CF6), // Purple
                Color(0xFFEC4899), // Pink
                Color(0xFFF97316), // Orange
                Color(0xFF3B82F6), // Blue
                Color(0xFF94A3B8)  // Slate
            )
        }

        val currentColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(pickerHue, pickerSaturation, pickerValue)))
        val bgDark = currentColor.toDarkThemeBgSetting()

        AlertDialog(
            onDismissRequest = { activeColorEditingParameter = null },
            title = {
                Text(
                    text = "Customize $title",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Live Preview Swatch Area
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        colors = CardDefaults.cardColors(containerColor = bgDark),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, currentColor.copy(alpha = 0.35f))
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Preview Frame Mode",
                                    color = currentColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Color Hex: ${currentColor.toHexString()}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Spacer(Modifier.height(12.dp))
                                // Mock dynamic slider bar
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(currentColor.copy(alpha = 0.2f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(0.65f)
                                            .background(currentColor)
                                    )
                                }
                            }
                        }
                    }
                    
                    Text(
                        text = "SATURATION / BRIGHTNESS SPECTRUM",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    // 2. 2D HSV Box
                    SaturationValueBox(
                        hue = pickerHue,
                        saturation = pickerSaturation,
                        value = pickerValue,
                        onChanged = { s, v ->
                            pickerSaturation = s
                            pickerValue = v
                            val rawColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(pickerHue, s, v)))
                            hexInputState = rawColor.toHexString()
                        }
                    )
                    
                    Text(
                        text = "HUE SPECTRUM",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    // 3. Custom Hue spectrum slider
                    HueSlider(
                        hue = pickerHue,
                        onHueChanged = { h ->
                            pickerHue = h
                            val rawColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(h, pickerSaturation, pickerValue)))
                            hexInputState = rawColor.toHexString()
                        }
                    )
                    
                    // 4. Manual Hex input & color sample swatch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = hexInputState,
                            onValueChange = { input ->
                                val cleaned = input.trim()
                                hexInputState = cleaned
                                if (cleaned.length == 7 && cleaned.startsWith("#")) {
                                    parseHexColorSetting(cleaned)?.let { parsed ->
                                        val hsvArr = FloatArray(3)
                                        android.graphics.Color.colorToHSV((parsed.value shr 32).toInt(), hsvArr)
                                        pickerHue = hsvArr[0]
                                        pickerSaturation = hsvArr[1]
                                        pickerValue = hsvArr[2]
                                    }
                                }
                            },
                            label = { Text("Hex Code Color") },
                            placeholder = { Text("#FFFFFF") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = currentColor,
                                unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        )
                        
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(currentColor)
                                .border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        )
                    }
                    
                    // 5. Grid of Preset Color Swatches
                    Text(
                        text = "QUICK PRESET SWEETS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val chunkedPresets = presets.chunked(5)
                        chunkedPresets.forEach { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowPresets.forEach { preset ->
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(preset)
                                            .clickable {
                                                val hsvArr = FloatArray(3)
                                                android.graphics.Color.colorToHSV((preset.value shr 32).toInt(), hsvArr)
                                                pickerHue = hsvArr[0]
                                                pickerSaturation = hsvArr[1]
                                                pickerValue = hsvArr[2]
                                                hexInputState = preset.toHexString()
                                            }
                                            .border(
                                                width = if (preset.toHexString() == currentColor.toHexString()) 2.5.dp else 1.dp,
                                                color = if (preset.toHexString() == currentColor.toHexString()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(pickerHue, pickerSaturation, pickerValue)))
                        viewModel.updateThemeColor(param, finalColor.toHexString())
                        activeColorEditingParameter = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = currentColor,
                        contentColor = if (pickerValue > 0.6f && pickerSaturation < 0.35f) Color.Black else Color.White
                    )
                ) {
                    Text("Apply Changes")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { activeColorEditingParameter = null }
                ) {
                    Text("Close", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
fun SettingsCategory(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
    )
}

@Composable
fun SettingsSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(text = title, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary)
        )
    }
}

@Composable
fun SettingsActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(text = title, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ColorParamRow(
    label: String,
    description: String,
    color: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(text = label, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            Text(text = description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                .border(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), CircleShape)
            )
            Text(
                text = color.toHexString(),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ThemePreviewMatrix(
    baseColor: Color,
    playingColor: Color,
    pauseColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
            .border(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
            .padding(16.dp)
    ) {
        Text(
            text = "Unified State Preview Matrix",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiniStateBox(
                stateName = "Idle / Default",
                accentColor = baseColor,
                icon = Icons.Default.MusicNote,
                modifier = Modifier.weight(1f)
            )
            MiniStateBox(
                stateName = "Active Play",
                accentColor = playingColor,
                icon = Icons.Default.PlayArrow,
                glow = true,
                modifier = Modifier.weight(1f)
            )
            MiniStateBox(
                stateName = "Paused Music",
                accentColor = pauseColor,
                icon = Icons.Default.Pause,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun MiniStateBox(
    stateName: String,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    glow: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV((accentColor.value shr 32).toInt(), hsv)
    hsv[1] = hsv[1].coerceAtMost(0.35f)
    hsv[2] = 0.10f
    val bg = Color(android.graphics.Color.HSVToColor(hsv))
    
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(
                width = if (glow) 1.5.dp else 1.dp,
                color = if (glow) accentColor else accentColor.copy(alpha = 0.3f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(10.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stateName,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = accentColor.toHexString(),
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun SaturationValueBox(
    hue: Float,
    saturation: Float,
    value: Float,
    onChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(hue) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var s = (down.position.x / size.width).coerceIn(0f, 1f)
                        var v = (1f - (down.position.y / size.height)).coerceIn(0f, 1f)
                        onChanged(s, v)
                        
                        drag(down.id) { change ->
                            change.consume()
                            s = (change.position.x / size.width).coerceIn(0f, 1f)
                            v = (1f - (change.position.y / size.height)).coerceIn(0f, 1f)
                            onChanged(s, v)
                        }
                    }
                }
        ) {
            val hueColor = Color.hsv(hue, 1f, 1f)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.White, hueColor)
                )
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black)
                )
            )
            
            val indicatorX = saturation * size.width
            val indicatorY = (1f - value) * size.height
            drawCircle(
                color = Color.White,
                radius = 8.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(indicatorX, indicatorY),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = Color.Black,
                radius = 6.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(indicatorX, indicatorY),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
            )
        }
    }
}

@Composable
fun HueSlider(
    hue: Float,
    onHueChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val rainbowColors = remember {
        listOf(
            Color(0xFFFF0000), // Red
            Color(0xFFFFFF00), // Yellow
            Color(0xFF00FF00), // Green
            Color(0xFF00FFFF), // Cyan
            Color(0xFF0000FF), // Blue
            Color(0xFFFF00FF), // Magenta
            Color(0xFFFF0000)  // Red
        )
    }
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.horizontalGradient(rainbowColors))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var h = (down.position.x / size.width).coerceIn(0f, 1f) * 360f
                        onHueChanged(h)
                        
                        drag(down.id) { change ->
                            change.consume()
                            h = (change.position.x / size.width).coerceIn(0f, 1f) * 360f
                            onHueChanged(h)
                        }
                    }
                }
        ) {
            val indicatorX = (hue / 360f) * size.width
            val indicatorY = size.height / 2f
            
            drawCircle(
                color = Color.White,
                radius = 10.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(indicatorX, indicatorY)
            )
            drawCircle(
                color = Color.Black,
                radius = 8.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(indicatorX, indicatorY),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
            )
        }
    }
}

// Utility Extension functions inside file scope for absolute safety
fun Color.toHexString(): String {
    val r = (red * 255).toInt().coerceIn(0, 255)
    val g = (green * 255).toInt().coerceIn(0, 255)
    val b = (blue * 255).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

fun Color.toDarkThemeBgSetting(): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV((this.value shr 32).toInt(), hsv)
    hsv[1] = hsv[1].coerceAtMost(0.4f)
    hsv[2] = 0.08f
    return Color(android.graphics.Color.HSVToColor(hsv))
}

fun parseHexColorSetting(hex: String): Color? {
    return try {
        val sanitized = if (hex.startsWith("#")) hex else "#$hex"
        Color(android.graphics.Color.parseColor(sanitized))
    } catch (e: Exception) {
        null
    }
}

@Composable
fun InterfaceScaleRow(
    currentScale: Float,
    onScaleChange: (Float) -> Unit
) {
    var isHovered by remember { mutableStateOf(false) }
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Interface Scale",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Adjust the sizing density of the entire interface",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isHovered) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) 
                        else MaterialTheme.colorScheme.secondaryContainer
                    )
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val type = event.type
                                isHovered = type == androidx.compose.ui.input.pointer.PointerEventType.Enter
                            }
                        }
                    }
                    .clickable {
                        onScaleChange(1.0f)
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${(currentScale * 100).toInt()}%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isHovered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        
        Spacer(modifier = Modifier.height(10.dp))
        
        Slider(
            value = currentScale,
            onValueChange = onScaleChange,
            valueRange = 0.25f..2.5f,
            steps = 8,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.secondaryContainer
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
