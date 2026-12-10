# Notfall-Recorder (Android-Prototyp)

Offener Notfall-/Beweis-Recorder: Ein Tipp startet eine Aufnahme von **Kamera + Mikrofon**,
der Bildschirm wird dunkel (Akku/Blickschutz), und **jeder kurze Clip wird sofort per
Telegram-Bot** weggesichert — damit das Material erhalten bleibt, falls das Gerät weggenommen wird.

Dies ist **kein getarnter** Recorder: Während der Aufnahme sind eine dauerhafte
Benachrichtigung und (ab Android 12) der grüne Kamera-/Mikrofon-Punkt sichtbar.
Das ist Systemverhalten von Android und lässt sich nicht abschalten.

## Funktionsumfang (Stand Prototyp 0.1)

- Start über die App (Hauptbildschirm → „AUFNAHME STARTEN").
- Foreground-Service mit Typ `camera|microphone` (Android 14 / API 34 konform).
- Aufnahme in Segmenten (Standard 15 s, einstellbar 5–120 s) via CameraX.
- Jedes fertige Segment wird sofort per Telegram `sendVideo` hochgeladen; bei Erfolg
  lokal gelöscht, sonst zum späteren Versuch behalten.
- Dunkler Aufnahmebildschirm mit kleinem `● REC`-Timer; Tippen hellt kurz auf,
  „STOPP" beendet Aufnahme und Service.
- Rückkamera. (Frontkamera / Kamerawechsel: noch offen.)

## Telegram einrichten (2 Minuten)

1. In Telegram **@BotFather** öffnen → `/newbot` → Namen vergeben → du bekommst den **Bot-Token**
   (`123456:ABC-...`).
2. Dem neuen Bot eine Nachricht schreiben (damit er dir schreiben darf), oder ihn in eine
   Gruppe einladen.
3. **Chat-ID** herausfinden: `https://api.telegram.org/bot<DEIN_TOKEN>/getUpdates` im Browser
   öffnen, eine Nachricht an den Bot senden, Seite neu laden → `chat.id` ablesen.
4. Token und Chat-ID in der App unter „Speichern" eintragen.

## Bauen

**Variante A – Android Studio (am einfachsten):**
Ordner öffnen, Gradle-Sync abwarten (lädt den Wrapper selbst), dann „Run" auf ein Gerät/Emulator.

**Variante B – Kommandozeile:** Android SDK nötig (`ANDROID_HOME`/`local.properties`), dann:
```
./gradlew assembleDebug      # erzeugt app/build/outputs/apk/debug/app-debug.apk
```
Der Gradle-Wrapper-JAR ist hier nicht enthalten; Android Studio ergänzt ihn automatisch,
oder einmalig `gradle wrapper` ausführen.

## Bekannte Grenzen / nächste Schritte

- Zwischen zwei Segmenten entsteht eine minimale Lücke (Stop/Start der Aufnahme).
- Kein automatischer Neustart nach App-Kill durch das System (nur `START_STICKY`).
- Token liegt unverschlüsselt in `SharedPreferences` — für den Prototyp ok, später absichern.
- Noch kein Auto-Start übers Launcher-Icon ohne Zwischenscreen; aktuell Start per Button.
