package com.github.shaeusler15.soundboard

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.Color
import java.io.File
import java.util.Base64
import java.util.UUID

data class CustomSound(
    val id: String,
    val title: String,
    val emoji: String,
    val fileName: String
) {
    val color: Color
        get() = palette[Math.floorMod(id.hashCode(), palette.size)]

    companion object {
        val palette = listOf(
            Color(0xFFFFD166), Color(0xFF8ECAE6), Color(0xFFFFAFCC),
            Color(0xFFF4A261), Color(0xFFB8B8FF), Color(0xFF95D5B2),
            Color(0xFFFFE29A), Color(0xFFFF8FA3), Color(0xFFA2D2FF)
        )
        val emojiChoices = listOf(
            "🎵", "🎤", "📯", "👏", "🥁", "🎺", "🔔", "🚨",
            "😂", "🎉", "⚽", "🐶", "🚗", "💥", "⭐", "❤️"
        )
    }
}

/** Speichert eigene Sounds lokal im internen App-Speicher. Kein Konto, kein Upload. */
class CustomSoundStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("custom_sounds", Context.MODE_PRIVATE)
    private val dir: File
        get() = File(context.filesDir, "custom_sounds").apply { mkdirs() }

    fun load(): List<CustomSound> =
        decode(prefs.getString(KEY, "") ?: "")
            .filter { File(dir, it.fileName).exists() }

    fun fileFor(sound: CustomSound): File = File(dir, sound.fileName)

    fun addFromFile(source: File, title: String, emoji: String): CustomSound {
        val id = UUID.randomUUID().toString()
        val extension = source.extension.ifBlank { "m4a" }
        val fileName = "$id.$extension"
        source.copyTo(File(dir, fileName), overwrite = true)
        val sound = CustomSound(id, title.trim().ifBlank { "Eigener Sound" }, emoji, fileName)
        save(load() + sound)
        return sound
    }

    fun addFromUri(uri: Uri, title: String, emoji: String): CustomSound {
        val id = UUID.randomUUID().toString()
        val extension = extensionFor(uri)
        val fileName = "$id.$extension"
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Datei konnte nicht geöffnet werden")
        input.use { stream ->
            File(dir, fileName).outputStream().use { stream.copyTo(it) }
        }
        val sound = CustomSound(id, title.trim().ifBlank { "Eigener Sound" }, emoji, fileName)
        save(load() + sound)
        return sound
    }

    fun update(sound: CustomSound) {
        save(load().map { if (it.id == sound.id) sound else it })
    }

    fun delete(sound: CustomSound) {
        File(dir, sound.fileName).delete()
        save(load().filterNot { it.id == sound.id })
    }

    fun displayName(uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) {
                val name = cursor.getString(index) ?: return "Eigener Sound"
                return name.substringBeforeLast('.').ifBlank { "Eigener Sound" }
            }
        }
        return "Eigener Sound"
    }

    private fun extensionFor(uri: Uri): String {
        val type = context.contentResolver.getType(uri) ?: ""
        return when {
            type.contains("mpeg") || type.contains("mp3") -> "mp3"
            type.contains("wav") -> "wav"
            type.contains("ogg") -> "ogg"
            type.contains("aac") -> "aac"
            type.contains("flac") -> "flac"
            else -> "m4a"
        }
    }

    private fun save(sounds: List<CustomSound>) {
        prefs.edit().putString(KEY, encode(sounds)).apply()
    }

    companion object {
        private const val KEY = "sounds"

        fun encode(sounds: List<CustomSound>): String =
            sounds.joinToString("\n") { sound ->
                listOf(sound.id, sound.title, sound.emoji, sound.fileName)
                    .joinToString(".") { field ->
                        Base64.getUrlEncoder().withoutPadding()
                            .encodeToString(field.toByteArray(Charsets.UTF_8))
                    }
            }

        fun decode(raw: String): List<CustomSound> =
            raw.lineSequence()
                .filter { it.isNotBlank() }
                .mapNotNull { line ->
                    val parts = line.split(".")
                    if (parts.size != 4) return@mapNotNull null
                    try {
                        val fields = parts.map { part ->
                            String(Base64.getUrlDecoder().decode(part), Charsets.UTF_8)
                        }
                        CustomSound(fields[0], fields[1], fields[2], fields[3])
                    } catch (_: IllegalArgumentException) {
                        null
                    }
                }
                .toList()
    }
}
