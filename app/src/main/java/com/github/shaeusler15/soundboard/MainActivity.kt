package com.github.shaeusler15.soundboard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var soundEngine: SoundEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        soundEngine = SoundEngine()
        setContent {
            SoundboardApp(soundEngine)
        }
    }

    override fun onDestroy() {
        if (::soundEngine.isInitialized) {
            soundEngine.release()
        }
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SoundboardApp(soundEngine: SoundEngine) {
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var playingId by remember { mutableStateOf<String?>(null) }
    var volume by remember { mutableFloatStateOf(0.85f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    val visibleSounds = remember(selectedCategory) {
        if (selectedCategory == null) {
            SoundCatalog.sounds
        } else {
            SoundCatalog.sounds.filter { it.category == selectedCategory }
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFFFD166),
            secondary = Color(0xFFEF476F),
            background = Color(0xFF100D18),
            surface = Color(0xFF1C1729),
            surfaceVariant = Color(0xFF292136),
            onBackground = Color(0xFFF7F2FF),
            onSurface = Color(0xFFF7F2FF)
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Soundboard",
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Tippen. Laut. Fertig.",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            soundEngine.stop()
                            playingId = null
                        },
                        enabled = playingId != null
                    ) {
                        Text("■ Stop")
                    }
                }

                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("🔈", fontSize = 20.sp)
                    Slider(
                        value = volume,
                        onValueChange = { volume = it },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("🔊", fontSize = 22.sp)
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("Alle") }
                        )
                    }
                    items(Category.entries) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.label) }
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(visibleSounds, key = { it.id }) { sound ->
                        SoundCard(
                            sound = sound,
                            isPlaying = playingId == sound.id,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                playingId = sound.id
                                soundEngine.play(sound, volume) {
                                    scope.launch {
                                        if (playingId == sound.id) {
                                            playingId = null
                                        }
                                    }
                                }
                            }
                        )
                    }
                }

                Text(
                    text = "Alle Sounds werden direkt in der App erzeugt – keine Audiodateien nötig.",
                    color = Color(0xFFB9AECB),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun SoundCard(
    sound: SoundItem,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.height(138.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPlaying) {
                sound.color
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            contentColor = if (isPlaying) Color(0xFF171321) else Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isPlaying) 10.dp else 2.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(sound.emoji, fontSize = 40.sp)
                if (isPlaying) {
                    Text("▶", fontSize = 22.sp, fontWeight = FontWeight.Black)
                }
            }
            Column {
                Text(
                    text = sound.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 23.sp
                )
                Text(
                    text = if (isPlaying) "Läuft …" else sound.category.label,
                    fontSize = 13.sp,
                    color = if (isPlaying) Color(0xFF3A304D) else Color(0xFFCFC4E3)
                )
            }
        }
    }
}
