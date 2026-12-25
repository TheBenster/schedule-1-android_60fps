# Schedule I für Android

[English](README.md) · [Lokaler Build](PROGRESS.md#local-build) · [GitHub Actions](PROGRESS.md#github-actions)

Dieser inoffizielle Launcher lädt die Windows-Spieldateien für Besitzer von **Schedule I** direkt von Steam und konvertiert sie auf dem Gerät für Vulkan. Die APK enthält keine Spieldateien.

**Experimenteller Stand.** Die ARM64-APK wurde erfolgreich gebaut. Signatur, Paketinhalt und 16-KB-Ausrichtung wurden geprüft. App-Start, Steam-Anmeldung, Konvertierung und Spielbetrieb auf Android sind noch ungetestet. Es liegen keine bestätigten FPS-Messungen vor.

## Installation über Steam

Erforderlich sind Android 10 oder neuer, ARM64, Vulkan und ausreichend Speicher für Download, temporäre Dateien und Installation.

1. Installiere die signierte APK aus einer vertrauenswürdigen Quelle. Exportiere vorhandene Spielstände vor einem Wechsel der APK.
2. Wähle **Von Steam laden**. Scanne den QR-Code mit Steam Guard auf einem zweiten Gerät oder wähle **Mit Steam Guard anmelden**, um nur ein Smartphone zu verwenden.
3. Bestätige die Anmeldung und lasse den Launcher geöffnet. Er prüft die Lizenz, lädt die Dateien herunter und prüft sie vor der automatischen Konvertierung.
4. Starte anschließend das Spiel.

Über dieselbe Schaltfläche kannst du Downloads fortsetzen oder nach Updates suchen. Eine Pause behält die Dateien. Beim Abbrechen werden die heruntergeladenen Installationsdateien gelöscht. Die Abmeldung entfernt die lokal gespeicherten Steam-Zugangsdaten.

Der Launcher verwendet den öffentlichen Windows-IL2CPP-Zweig. Bei inkompatibler Unity-Version stoppt die Konvertierung. Der alternative Mono-Zweig wird nicht unterstützt.

Alternativ kannst du den Steam-Spielordner, ein ZIP-Archiv dieses Ordners oder eine kompatible OBB-Datei importieren.

## Steuerung und Grafik

Bewege dich mit dem linken Stick und steuere die Kamera durch Wischen auf der rechten Seite. Über das Zahnrad kannst du Tasten verschieben, Größe, Deckkraft und Empfindlichkeit einstellen und die Gyrosteuerung bei gedrückter LT-Taste aktivieren. Bei Controller-Eingaben verschwindet die Touch-Steuerung. Das Controller-Symbol blendet sie wieder ein.

Beginne mit dem automatischen Grafikprofil. Bildratenlimit, Auflösung, Texturen, Schatten und Sichtweite lassen sich anpassen. Bei Startproblemen kannst du den abgesicherten Modus mit dem Systemtreiber ausprobieren.

## Spielstände

Vor dem Ersetzen der Spieldateien sichert der Launcher die Spielstände. Exportiere aktuelle oder gesicherte Spielstände als ZIP. Entpacke das Archiv und importiere einen Ordner von `SaveGame_1` bis `SaveGame_5` über den Ordnerimport. Dafür brauchst du genau ein vorhandenes Profil und einen freien Zielplatz.

APK-Updates benötigen dasselbe Signaturzertifikat. Sichere Spielstände vor der Deinstallation außerhalb der App.

## Multiplayer (LAN & eigener Relay-Server)

- **Gleiches WLAN / LAN (Zero-Config):**
  1. **Verbindungsmodus** auf **LAN (Gleiches WLAN)** lassen und pro Gerät einen Spielernamen wählen.
  2. **Host:** Spiel starten und wie gewohnt eine Multiplayer-Lobby öffnen — das Gerät startet automatisch einen lokalen Hub (`:27060`) und sendet LAN-Beacons (`:27061`).
  3. **Mitspieler:** Im Launcher **LAN- / Server-Lobbies suchen** tippen und direkt auf die gefundene Lobby tippen (oder die angezeigte LAN-IP des Hosts eingeben und **Direkt per IP:Port beitreten & starten** wählen).
- **Internet / eigene Server-Instanz (wie Skyrim-Server):**
  1. Den abhängigkeitsfreien Relay-Server auf deinem Server/VPS/NAS starten (siehe [server/README.md](server/README.md)):
     ```bash
     python3 server/s1_relay_server.py --host 0.0.0.0 --port 27060
     ```
  2. Im Launcher **Eigener Relay-Server** auswählen, `dein-server:27060` eintragen — Host startet die Lobby, Freunde treten per **LAN- / Server-Lobbies suchen** bei.

---

## Selbst bauen

Die [Build-Anleitung](PROGRESS.md#local-build) und die [Anleitung für GitHub Actions](PROGRESS.md#github-actions) beschreiben die Einrichtung. Der Workflow lädt das offizielle Unity-Android-Modul herunter, prüft die SHA-256-Prüfsumme und extrahiert die Laufzeitdateien. Für den automatischen Download bleiben `UNITY_URL` und `UNITY_SHA256` ungesetzt. Verwende einen dauerhaften Signaturschlüssel und beachte die Unity-Lizenzbedingungen.

## Lizenz

MIT-Lizenz — siehe [LICENSE](LICENSE) und [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
Schedule I ist eine Marke von TVGS; dieses Projekt ist ein inoffizielles, unabhängiges Kompatibilitätswerkzeug.

Die Steam-Integration verwendet angepassten Code aus [Winter](https://github.com/TheBenster/winter/tree/touch-controls) unter der [MIT-Lizenz](steam/LICENSE-Winter).
