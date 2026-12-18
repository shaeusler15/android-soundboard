# Soundboard

Eine kleine native Android-App mit zwölf Sounds – von Airhorn und Applaus bis Laser und Fail.

## Features

- 12 eingebaute Sounds
- Kategorien: Party, Effekte und Klassiker
- Lautstärkeregler
- Stop-Button
- Haptisches Feedback
- Sounds werden per Synthese direkt in der App erzeugt; es werden keine Audiodateien benötigt

## Technik

- Kotlin
- Jetpack Compose
- Material 3
- Android `AudioTrack` für die Sound-Synthese
- GitHub Actions baut bei jedem Push auf `main` eine Debug-APK als Artefakt

## Lokal bauen

Projekt in Android Studio öffnen oder mit installiertem Gradle ausführen:

```bash
gradle :app:assembleDebug
```

Die Debug-APK liegt danach unter:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Ideen für die nächste Version

- Eigene Sounds aufnehmen oder importieren
- Favoriten
- Eigene Bilder und Namen für Buttons
- Teilen von Sounds
