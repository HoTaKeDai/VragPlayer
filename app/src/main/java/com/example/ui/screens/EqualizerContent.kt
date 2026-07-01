package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.MusicViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerContent(viewModel: MusicViewModel, onBack: () -> Unit) {
    val presets = listOf("Flat", "Bass Boost", "Treble Boost", "Vocal", "Acoustic", "Electronic")
    val selectedPreset by viewModel.equalizerPreset.collectAsState()
    val bandLevelsList by viewModel.equalizerBands.collectAsState()

    val bandLevels = remember(bandLevelsList) {
        val list = androidx.compose.runtime.mutableStateListOf<Float>()
        list.addAll(bandLevelsList)
        list
    }

    val bands = listOf("60Hz", "230Hz", "910Hz", "3kHz", "14kHz")

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CenterAlignedTopAppBar(
            title = { Text("Equalizer", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
        )
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .padding(16.dp)
                .clip(RoundedCornerShape(24.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.equalizer_banner),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f))
            )
            Text(
                text = "DSP ACTIVE",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                letterSpacing = 2.sp,
                modifier = Modifier.align(Alignment.BottomStart).padding(24.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "5-BAND EQUALIZER",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))

        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            bands.forEachIndexed { index, bandName ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(text = bandName, modifier = Modifier.width(60.dp), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Slider(
                        value = bandLevels[index],
                        onValueChange = { 
                            bandLevels[index] = it
                        },
                        onValueChangeFinished = {
                            viewModel.setEqualizerPreset("Custom")
                            viewModel.setEqualizerBands(bandLevels.toList())
                        },
                        valueRange = -15f..15f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                    Text(
                        text = "${if(bandLevels[index] > 0) "+" else ""}${bandLevels[index].toInt()}dB",
                        modifier = Modifier.width(48.dp),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "AUDIO PROFILES",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))

        Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { preset ->
                val changePreset = {
                    val targetBands = when (preset) {
                        "Flat" -> listOf(0f, 0f, 0f, 0f, 0f)
                        "Bass Boost" -> listOf(12f, 8f, 2f, 0f, -1f)
                        "Treble Boost" -> listOf(-2f, 0f, 3f, 9f, 13f)
                        "Vocal" -> listOf(-5f, 1f, 11f, 7f, 2f)
                        "Acoustic" -> listOf(5f, 3f, 6f, 5f, 4f)
                        "Electronic" -> listOf(9f, 5f, -1f, 6f, 11f)
                        else -> listOf(0f, 0f, 0f, 0f, 0f)
                    }
                    viewModel.setEqualizerPreset(preset)
                    viewModel.setEqualizerBands(targetBands)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selectedPreset == preset) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface)
                        .clickable { changePreset() }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = preset, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    RadioButton(
                        selected = selectedPreset == preset,
                        onClick = { changePreset() }
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}
