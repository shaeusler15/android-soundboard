package com.github.shaeusler15.soundboard

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

private data class DisplaySound(
    val id: String,
    val title: String,
    val emoji: String,
    val categoryLabel: String,
    val color: Color,
    val builtin: SoundItem? = null,
    val custom: CustomSound? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SoundboardApp(soundEngine: SoundEngine) {
    val context = LocalContext.current
    val store = remember { CustomSoundStore(context) }
    var customSounds by remember { mutableStateOf(store.load()) }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var playingId by remember { mutableStateOf<String?>(null) }
    var volume by remember { mutableFloatStateOf(0.85f) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showAddChoice by remember { mutableStateOf(false) }
    var showRecord by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    var editing by remember { mutableStateOf<CustomSound?>(null) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingImport = uri
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showRecord = true
        } else {
            errorMessage = "Ohne Mikrofon-Erlaubnis kann ich nichts aufnehmen. Importieren geht trotzdem."
        }
    }

    val allSounds = remember(customSounds) {
        SoundCatalog.sounds.map {
            DisplaySound(it.id, it.title, it.emoji, it.category.label, it.color, builtin = it)
        } + customSounds.map {
            DisplaySound("custom-" + it.id, it.title, it.emoji, "Eigene", it.color, custom = it)
        }
    }
    val visibleSounds = when (selectedFilter) {
        "ALL" -> allSounds
        "CUSTOM" -> allSounds.filter { it.custom != null }
        else -> allSounds.filter { it.builtin?.category?.name == selectedFilter }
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
                            selected = selectedFilter == "ALL",
                            onClick = { selectedFilter = "ALL" },
                            label = { Text("Alle") }
                        )
                    }
                    items(Category.entries) { category ->
                        FilterChip(
                            selected = selectedFilter == category.name,
                            onClick = { selectedFilter = category.name },
                            label = { Text(category.label) }
                        )
                    }
                    if (customSounds.isNotEmpty()) {
                        item {
                            FilterChip(
                                selected = selectedFilter == "CUSTOM",
                                onClick = { selectedFilter = "CUSTOM" },
                                label = { Text("Eigene (${customSounds.size})") }
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = Color(0xFFFF8FA3),
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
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
                                errorMessage = null
                                playingId = sound.id
                                val finished: () -> Unit = {
                                    scope.launch {
                                        if (playingId == sound.id) playingId = null
                                    }
                                }
                                if (sound.builtin != null) {
                                    soundEngine.play(sound.builtin, volume, finished)
                                } else if (sound.custom != null) {
                                    soundEngine.playFile(store.fileFor(sound.custom), volume, finished)
                                }
                            },
                            onLongClick = {
                                if (sound.custom != null) editing = sound.custom
                            }
                        )
                    }
                    item(key = "add-custom") {
                        AddSoundCard(onClick = { showAddChoice = true })
                    }
                }

                Text(
                    text = "Eigene Sounds lange drücken zum Bearbeiten. Alles bleibt auf deinem Handy.",
                    color = Color(0xFFB9AECB),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        if (showAddChoice) {
            AlertDialog(
                onDismissRequest = { showAddChoice = false },
                title = { Text("Eigenen Sound hinzufügen") },
                text = { Text("Nimm etwas auf oder importiere eine Audiodatei von deinem Handy.") },
                confirmButton = {
                    Button(onClick = {
                        showAddChoice = false
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) showRecord = true
                        else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }) { Text("🎤 Aufnehmen") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showAddChoice = false
                        importLauncher.launch(arrayOf("audio/*"))
                    }) { Text("📁 Datei importieren") }
                }
            )
        }

        if (showRecord) {
            RecordDialog(
                onDismiss = { showRecord = false },
                onSave = { file, title, emoji ->
                    scope.launch {
                        try {
                            val sound = withContext(Dispatchers.IO) {
                                store.addFromFile(file, title, emoji)
                            }
                            file.delete()
                            customSounds = store.load()
                            selectedFilter = "CUSTOM"
                            showRecord = false
                            errorMessage = null
                            playingId = null
                            soundEngine.playFile(store.fileFor(sound), volume) {}
                        } catch (e: Exception) {
                            errorMessage = "Aufnahme konnte nicht gespeichert werden: ${e.message}"
                        }
                    }
                }
            )
        }

        pendingImport?.let { uri ->
            SoundDetailsDialog(
                title = "Sound importieren",
                initialName = remember(uri) { store.displayName(uri) },
                confirmLabel = "Importieren",
                onDismiss = { pendingImport = null },
                onConfirm = { name, emoji ->
                    scope.launch {
                        try {
                            val sound = withContext(Dispatchers.IO) {
                                store.addFromUri(uri, name, emoji)
                            }
                            customSounds = store.load()
                            selectedFilter = "CUSTOM"
                            pendingImport = null
                            errorMessage = null
                            soundEngine.playFile(store.fileFor(sound), volume) {}
                        } catch (e: Exception) {
                            errorMessage = "Import fehlgeschlagen: ${e.message}"
                            pendingImport = null
                        }
                    }
                }
            )
        }

        editing?.let { sound ->
            EditSoundDialog(
                sound = sound,
                onDismiss = { editing = null },
                onSave = { name, emoji ->
                    store.update(sound.copy(title = name, emoji = emoji))
                    customSounds = store.load()
                    editing = null
                },
                onDelete = {
                    soundEngine.stop()
                    playingId = null
                    store.delete(sound)
                    customSounds = store.load()
                    if (customSounds.isEmpty() && selectedFilter == "CUSTOM") {
                        selectedFilter = "ALL"
                    }
                    editing = null
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SoundCard(
    sound: DisplaySound,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .height(138.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isPlaying) sound.color
            else MaterialTheme.colorScheme.surfaceVariant,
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
                    lineHeight = 23.sp,
                    maxLines = 2
                )
                Text(
                    text = if (isPlaying) "Läuft …" else sound.categoryLabel,
                    fontSize = 13.sp,
                    color = if (isPlaying) Color(0xFF3A304D) else Color(0xFFCFC4E3)
                )
            }
        }
    }
}

@Composable
private fun AddSoundCard(onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.height(138.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF171321),
            contentColor = Color(0xFFFFD166)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("＋", fontSize = 44.sp, fontWeight = FontWeight.Black)
            Text(
                text = "Eigener Sound",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Aufnehmen oder importieren",
                fontSize = 12.sp,
                color = Color(0xFFB9AECB)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmojiPicker(selected: String, onSelect: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(CustomSound.emojiChoices) { emoji ->
            FilterChip(
                selected = selected == emoji,
                onClick = { onSelect(emoji) },
                label = { Text(emoji, fontSize = 18.sp) }
            )
        }
    }
}

@Composable
private fun SoundDetailsDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var emoji by remember { mutableStateOf("🎵") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Symbol", fontWeight = FontWeight.SemiBold)
                EmojiPicker(emoji) { emoji = it }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim().ifBlank { "Eigener Sound" }, emoji) },
                enabled = name.isNotBlank()
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        }
    )
}

@Composable
private fun EditSoundDialog(
    sound: CustomSound,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(sound.title) }
    var emoji by remember { mutableStateOf(sound.emoji) }
    var confirmDelete by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sound bearbeiten") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Symbol", fontWeight = FontWeight.SemiBold)
                EmojiPicker(emoji) { emoji = it }
                if (confirmDelete) {
                    Text(
                        "Wirklich löschen? Die Datei wird vom Handy entfernt.",
                        color = Color(0xFFFF8FA3)
                    )
                }
            }
        },
        confirmButton = {
            if (confirmDelete) {
                Button(onClick = onDelete) { Text("Endgültig löschen") }
            } else {
                Button(
                    onClick = { onSave(name.trim().ifBlank { sound.title }, emoji) },
                    enabled = name.isNotBlank()
                ) { Text("Speichern") }
            }
        },
        dismissButton = {
            Row {
                if (!confirmDelete) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text("Löschen", color = Color(0xFFFF8FA3))
                    }
                }
                TextButton(onClick = onDismiss) { Text("Abbrechen") }
            }
        }
    )
}

@Composable
private fun RecordDialog(
    onDismiss: () -> Unit,
    onSave: (File, String, String) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("Meine Aufnahme") }
    var emoji by remember { mutableStateOf("🎤") }
    var recording by remember { mutableStateOf(false) }
    var recordedFile by remember { mutableStateOf<File?>(null) }
    var seconds by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    val recorder = remember { mutableStateOf<MediaRecorder?>(null) }
    val preview = remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopRecording() {
        try {
            recorder.value?.stop()
        } catch (_: Exception) {
            error = "Aufnahme war zu kurz."
            recordedFile?.delete()
            recordedFile = null
        }
        recorder.value?.release()
        recorder.value = null
        recording = false
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                recorder.value?.stop()
            } catch (_: Exception) {
            }
            recorder.value?.release()
            preview.value?.release()
        }
    }

    LaunchedEffect(recording) {
        if (recording) {
            seconds = 0
            while (recording && seconds < 30) {
                delay(1000)
                seconds++
            }
            if (recording) stopRecording()
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!recording) onDismiss()
        },
        title = { Text("Sound aufnehmen") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    when {
                        recording -> "🔴 Aufnahme läuft … ${seconds}s / 30s"
                        recordedFile != null -> "Aufnahme fertig (${seconds}s). Anhören oder speichern."
                        else -> "Maximal 30 Sekunden. Die Aufnahme bleibt nur auf deinem Handy."
                    }
                )
                if (error != null) {
                    Text(error!!, color = Color(0xFFFF8FA3))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!recording) {
                        Button(onClick = {
                            error = null
                            preview.value?.release()
                            preview.value = null
                            try {
                                val file = File(context.cacheDir, "recording-${System.currentTimeMillis()}.m4a")
                                val rec = if (Build.VERSION.SDK_INT >= 31) {
                                    MediaRecorder(context)
                                } else {
                                    @Suppress("DEPRECATION")
                                    MediaRecorder()
                                }
                                rec.setAudioSource(MediaRecorder.AudioSource.MIC)
                                rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                                rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                                rec.setAudioEncodingBitRate(128_000)
                                rec.setAudioSamplingRate(44_100)
                                rec.setOutputFile(file.absolutePath)
                                rec.prepare()
                                rec.start()
                                recorder.value = rec
                                recordedFile = file
                                recording = true
                            } catch (e: Exception) {
                                error = "Aufnahme konnte nicht starten: ${e.message}"
                            }
                        }) {
                            Text(if (recordedFile == null) "🔴 Aufnahme starten" else "↻ Neu aufnehmen")
                        }
                    } else {
                        Button(onClick = { stopRecording() }) { Text("■ Stopp") }
                    }
                    if (!recording && recordedFile != null) {
                        OutlinedButton(onClick = {
                            try {
                                preview.value?.release()
                                val player = MediaPlayer()
                                player.setDataSource(recordedFile!!.absolutePath)
                                player.setOnCompletionListener { it.release() }
                                player.prepare()
                                player.start()
                                preview.value = player
                            } catch (e: Exception) {
                                error = "Anhören fehlgeschlagen: ${e.message}"
                            }
                        }) { Text("▶ Anhören") }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Symbol", fontWeight = FontWeight.SemiBold)
                EmojiPicker(emoji) { emoji = it }
            }
        },
        confirmButton = {
            Button(
                onClick = { recordedFile?.let { onSave(it, name, emoji) } },
                enabled = !recording && recordedFile != null && name.isNotBlank()
            ) { Text("Speichern") }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    recordedFile?.delete()
                    onDismiss()
                },
                enabled = !recording
            ) { Text("Abbrechen") }
        }
    )
}
