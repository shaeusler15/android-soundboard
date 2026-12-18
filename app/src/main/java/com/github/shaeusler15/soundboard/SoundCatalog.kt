package com.github.shaeusler15.soundboard

import androidx.compose.ui.graphics.Color

enum class Category(val label: String) {
    PARTY("Party"),
    EFFECTS("Effekte"),
    CLASSICS("Klassiker")
}

enum class SoundKind {
    AIRHORN,
    APPLAUSE,
    DRUMROLL,
    FANFARE,
    FAIL,
    BOING,
    LASER,
    BELL,
    SIREN,
    COIN,
    BUZZER,
    WHISTLE
}

data class SoundItem(
    val id: String,
    val title: String,
    val emoji: String,
    val category: Category,
    val kind: SoundKind,
    val color: Color
)

object SoundCatalog {
    val sounds: List<SoundItem> = listOf(
        SoundItem("airhorn", "Airhorn", "📯", Category.PARTY, SoundKind.AIRHORN, Color(0xFFFFD166)),
        SoundItem("applause", "Applaus", "👏", Category.PARTY, SoundKind.APPLAUSE, Color(0xFF8ECAE6)),
        SoundItem("drumroll", "Trommelwirbel", "🥁", Category.PARTY, SoundKind.DRUMROLL, Color(0xFFFFAFCC)),
        SoundItem("fanfare", "Fanfare", "🎺", Category.PARTY, SoundKind.FANFARE, Color(0xFFF4A261)),
        SoundItem("fail", "Fail", "📉", Category.CLASSICS, SoundKind.FAIL, Color(0xFFB8B8FF)),
        SoundItem("boing", "Boing", "🌀", Category.EFFECTS, SoundKind.BOING, Color(0xFF95D5B2)),
        SoundItem("laser", "Laser", "🔫", Category.EFFECTS, SoundKind.LASER, Color(0xFF90E0A8)),
        SoundItem("bell", "Glocke", "🔔", Category.CLASSICS, SoundKind.BELL, Color(0xFFFFE29A)),
        SoundItem("siren", "Sirene", "🚨", Category.EFFECTS, SoundKind.SIREN, Color(0xFFFF8FA3)),
        SoundItem("coin", "Münze", "🪙", Category.CLASSICS, SoundKind.COIN, Color(0xFFFFD60A)),
        SoundItem("buzzer", "Buzzer", "❌", Category.CLASSICS, SoundKind.BUZZER, Color(0xFFFF9770)),
        SoundItem("whistle", "Pfeife", "🏁", Category.PARTY, SoundKind.WHISTLE, Color(0xFFA2D2FF))
    )
}
