# 📯 Soundboard

**Tippen. Laut. Fertig.** Zwölf Party- und Effekt-Sounds für Android – Airhorn, Applaus, Trommelwirbel, Fanfare und mehr. Kein Konto, keine Werbung, funktioniert offline.

[![Neueste Version](https://img.shields.io/github/v/release/shaeusler15/android-soundboard?style=for-the-badge&label=Version)](https://github.com/shaeusler15/android-soundboard/releases/latest)
![Android 8 oder neuer](https://img.shields.io/badge/Android-8%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
[![MIT-Lizenz](https://img.shields.io/badge/Lizenz-MIT-blue?style=for-the-badge)](LICENSE)

<p align="center">
  <img src="docs/screenshot.svg" alt="Die Soundboard-App mit zwölf großen Sound-Karten" width="320">
</p>

## 📲 App installieren

<p align="center">
  <a href="https://github.com/shaeusler15/android-soundboard/releases/latest/download/soundboard.apk">
    <img src="https://img.shields.io/badge/APK_herunterladen-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="APK herunterladen">
  </a>
</p>

**Auf dem Handy:** Einfach auf den grünen Button tippen.

**Am Computer:** QR-Code mit der Handy-Kamera scannen, dann startet der Download direkt auf dem Handy.

<p align="center">
  <img src="docs/download-qr.svg" alt="QR-Code zum direkten APK-Download" width="180">
</p>

Danach sind es nur drei Schritte:

1. **Herunterladen** – Die Datei heißt `soundboard.apk`.
2. **Öffnen** – Auf die heruntergeladene Datei tippen.
3. **Installieren** – Android fragt eventuell, ob dein Browser Apps installieren darf. Das einmal erlauben und dann auf **Installieren** tippen.

> **Warum fragt Android nach einer Erlaubnis?**
> Die App kommt nicht aus dem Play Store, sondern direkt von dieser Seite. Android möchte deshalb einmal deine Bestätigung. Das ist normal und bedeutet nicht, dass mit der App etwas nicht stimmt. Der komplette Quellcode ist hier öffentlich einsehbar.

Fertig – die App **Soundboard** erscheint danach wie jede andere App auf deinem Handy.

### Voraussetzungen

- Android **8.0 oder neuer**
- Etwa **10 MB** freier Speicher
- Kein Konto und keine Anmeldung

### Aktualisieren

Einfach die neueste APK über den Button oben herunterladen und installieren. Die alte Version wird automatisch ersetzt, du musst nichts deinstallieren.

Wer Updates lieber automatisch bekommen möchte, kann die App zusätzlich über [Obtainium](https://github.com/ImranR98/Obtainium) einrichten – für die normale Installation ist das nicht nötig.

> **Hinweis für frühe Tester:** Wer noch eine Debug-Version (0.1.x) installiert hat, muss diese einmal deinstallieren, bevor sich die Release-Version installieren lässt.

## 🔊 Was kann die App?

- **12 Sounds:** Airhorn, Applaus, Trommelwirbel, Fanfare, Fail, Boing, Laser, Glocke, Sirene, Münze, Buzzer und Pfeife
- **3 Kategorien:** Party, Effekte und Klassiker
- **Lautstärkeregler** direkt auf dem Startbildschirm
- **Stop-Button**, falls es doch zu laut wird
- Alle eingebauten Sounds werden direkt in der App erzeugt – keine Audiodateien nötig
- **Eigene Sounds:** aufnehmen (max. 30 Sekunden) oder Audiodateien importieren, mit eigenem Namen und Symbol; lange drücken zum Bearbeiten oder Löschen

## 🔒 Datenschutz

- Kein Konto, keine Anmeldung
- Keine Werbung und kein Tracking
- Die App hat **keinen Internetzugriff**; die Mikrofon-Berechtigung wird nur für eigene Aufnahmen abgefragt
- Eigene Sounds werden nur lokal auf dem Handy gespeichert und nirgendwo hochgeladen
- Funktioniert komplett offline

## ❓ Häufige Fragen

**Gibt es die App im Play Store?**
Noch nicht. Bis dahin ist der Download oben der einfachste Weg.

**Funktioniert die App auf dem iPhone?**
Nein, sie ist nur für Android.

**Android warnt mich vor der Installation. Was tun?**
Das ist die oben beschriebene Standard-Abfrage für Apps außerhalb des Play Stores. Erlaube die Installation für deinen Browser und tippe dann auf **Installieren**.

**Wie deinstalliere ich die App?**
Wie jede andere App: Symbol lange drücken und **Deinstallieren** wählen.

## 🛠️ Für Entwickler

Native Android-App mit Kotlin, Jetpack Compose und Material 3. Die Sounds werden per `AudioTrack` synthetisiert.

```bash
gradle :app:testDebugUnitTest :app:assembleDebug
```

Die Debug-APK liegt danach unter `app/build/outputs/apk/debug/app-debug.apk`.

Wie ein signiertes Release veröffentlicht wird, steht in [docs/RELEASING.md](docs/RELEASING.md).

## 📄 Lizenz

[MIT](LICENSE) – du darfst die App und den Code frei nutzen, verändern und weitergeben.
