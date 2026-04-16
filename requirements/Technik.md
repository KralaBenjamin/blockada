# Technik

## Ziel der technischen Spezifikation

Diese Datei beschreibt die technische Umsetzung der Android-App aus `docs/Features.md`.

Die App soll lokal funktionieren, Ziel-Apps erkennen, Regeln auswerten und bei Bedarf einen Block- oder Reibungs-Flow anzeigen.

## Plattformentscheidung

Empfohlener Stack:

- Kotlin
- Android Studio / Gradle
- Jetpack Compose fuer UI
- Room fuer lokale Datenbank
- Kotlin Coroutines und Flow fuer Status-Updates
- Hilt optional spaeter, im MVP nicht zwingend

Begruendung:

- Kotlin ist der Standard fuer moderne Android-Entwicklung.
- Compose passt gut zu animierten Vollbild-Flows.
- Room reicht fuer lokale Regeln, Sessions und Statistiken.
- Kein Backend, keine Cloud, keine externe Infrastruktur.

## Zentrale Android-Bausteine

### Accessibility Service

Accessibility wird im MVP als primaere Methode verwendet, um zu erkennen, welche App gerade im Vordergrund ist.

Android-Komponente:

- `AccessibilityService`
- `AccessibilityEvent`
- `TYPE_WINDOW_STATE_CHANGED`
- optional `performGlobalAction`
- optional Accessibility Overlay

Vorteile:

- Schnelle Ereignisse beim App-Wechsel.
- Reagiert auch beim Zurueckwechseln ueber den App-Switcher.
- Moeglich, globale Aktionen wie Back/Home-aehnliche Aktionen anzustossen.
- Kann eigene Accessibility-Overlays anzeigen.
- Passt besser zum gewuenschten one-sec-aehnlichen Verhalten.

Nachteile:

- Der Nutzer muss die Berechtigung manuell aktivieren.
- Hohe Sensibilitaet, weil Accessibility viel sehen kann.
- Nicht ideal fuer Play Store, fuer privat/F-Droid aber technisch realistisch.
- Sollte transparent und minimal genutzt werden.

### Usage Access

Usage Access bleibt als Fallback, Debug-Hilfe oder spaetere alternative Erkennung erhalten. Es ist nicht mehr die primaere MVP-Strategie.

Android-Komponente:

- `UsageStatsManager`
- `UsageEvents`
- Berechtigung ueber Android-Einstellungen: Usage Access

Vorteile:

- Weniger sensibel als Accessibility.
- Gut fuer Diagnose, Vergleich und Fallback.
- Kann helfen, Nutzungsdaten oder Latenzen zu pruefen.

Nachteile:

- Erkennung kann je nach Hersteller und Android-Version verzoegert sein.
- Fuer schnelle Interrupts eventuell nicht stabil genug.
- Der Nutzer muss die Berechtigung manuell aktivieren, falls diese Strategie genutzt wird.

### Overlay

Overlay wird verwendet, um Block- oder Reibungs-Screens ueber anderen Apps anzuzeigen.

Android-Komponente:

- `SYSTEM_ALERT_WINDOW`
- `Settings.canDrawOverlays`
- `ACTION_MANAGE_OVERLAY_PERMISSION`
- `WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY`

Vorteile:

- Direkter Vollbild-Interrupt ueber der Ziel-App.
- Gute Umsetzung fuer "ne, jetzt nicht." und Warteanimation.

Nachteile:

- Nutzer muss Overlay-Berechtigung manuell aktivieren.
- Hersteller koennen Overlays einschränken.
- Overlays liegen nicht ueber allen Systemfenstern.
- Muss sauber gegen Touch-Durchleitung und Endlosschleifen abgesichert werden.

### Foreground Service

Ein Foreground Service kann verwendet werden, um die App-Erkennung dauerhaft laufen zu lassen.

Android-Komponente:

- `ForegroundService`
- permanente Notification

Vorteile:

- Hoehere Chance, dass Monitoring aktiv bleibt.
- Nutzer sieht transparent, dass die App aktiv kontrolliert.

Nachteile:

- Permanente Notification ist sichtbar.
- Android schraenkt Hintergrundarbeit stark ein.
- Muss batteriefreundlich implementiert werden.

### Lokale Datenbank

Alle Regeln und spaeter Statistiken werden lokal gespeichert.

Android-Komponente:

- Room
- SQLite

Keine Cloud, kein Account, keine Telemetrie.

## Berechtigungen

### MVP-Berechtigungen

Minimal fuer ersten Prototyp:

- Accessibility Service
- Overlay-Berechtigung
- Notification Permission ab Android 13, falls Foreground Service genutzt wird

### Optionale Berechtigungen

Spaeter moeglich:

- Usage Access
- Query All Packages oder gezieltes Package Visibility Setup

### Package Visibility

Ab Android 11 sind installierte Apps nicht mehr automatisch voll sichtbar. Die App muss daher technisch klaeren, wie Ziel-Apps ausgewaehlt werden.

Optionen:

- Launcher-Apps ueber Intent-Abfrage finden.
- `<queries>` im Manifest fuer relevante Intent-Queries definieren.
- `QUERY_ALL_PACKAGES` nur wenn noetig und fuer F-Droid/private Nutzung akzeptabel.

Fuer das MVP sollte zuerst die Launcher-App-Liste genutzt werden. Das ist datensparsamer als pauschal alle Packages abzufragen.

## Architektur

### Module im MVP

```text
app
├── ui
│   ├── setup
│   ├── rules
│   ├── interrupt
│   └── block
├── monitoring
│   ├── AppForegroundDetector
│   ├── AccessibilityForegroundDetector
│   ├── UsageStatsForegroundDetector
│   ├── AppAccessibilityService
│   └── MonitoringService
├── overlay
│   ├── OverlayController
│   └── OverlayState
├── rules
│   ├── RuleEngine
│   ├── RuleDecision
│   └── RulePriority
├── sessions
│   ├── SessionManager
│   └── SessionTimer
├── data
│   ├── AppDatabase
│   ├── RuleDao
│   ├── SessionDao
│   └── SettingsDao
└── permissions
    ├── PermissionChecker
    └── PermissionSetupNavigator
```

### Datenfluss

```text
MonitoringService
-> AppForegroundDetector erkennt aktive App
-> RuleEngine bewertet aktive App und Uhrzeit
-> RuleDecision wird erzeugt
-> OverlayController oder Activity zeigt passenden Screen
-> SessionManager verwaltet Freigabe, Timer und Cooldown
-> Room speichert Regeln und Session-Ereignisse
```

## Rule Engine

Die Rule Engine ist der wichtigste fachliche Kern.

Input:

- aktuelle Package-ID
- aktueller Zeitpunkt
- aktive Sessions
- Cooldowns
- Tagesnutzung
- konfigurierte Regeln

Output:

```kotlin
sealed interface RuleDecision {
    data object Allow : RuleDecision
    data class Interrupt(val config: InterruptConfig) : RuleDecision
    data class Block(val reason: BlockReason, val config: BlockConfig) : RuleDecision
}
```

Prioritaet:

1. Harte Sperrzeit
2. Cooldown
3. Tageslimit
4. maximale Session-Anzahl
5. Reibungsregel
6. Allow

## Session-Logik

### Status

Eine Ziel-App kann diese Status haben:

```text
Idle
Waiting
AllowedSession
Cooldown
Blocked
OverrideWaiting
OverrideAllowed
```

### Ablauf Reibungs-Flow

```text
Target app detected
-> no active session found
-> RuleDecision.Interrupt
-> show interrupt overlay
-> wait 20s
-> unlock time options gradually
-> user holds selected duration
-> start AllowedSession
-> hide overlay
-> timer expires
-> show interrupt or block depending on settings
```

### Ablauf Block-Flow

```text
Target app detected
-> blocking rule applies
-> RuleDecision.Block
-> show block screen
-> if configured: leave target app
-> if configured: keep overlay active
-> if override allowed: start override flow
```

## Overlay-Strategien

Die App soll mehrere Strategien unterstuetzen, weil Android-Verhalten je nach Geraet variiert.

### Strategie A: Overlay Only

Ein Vollbild-Overlay wird ueber der Ziel-App angezeigt.

Gut fuer:

- Reibungs-Flow
- kurze Blockierung

Risiken:

- Overlay-Berechtigung notwendig
- kann durch System/Hersteller eingeschraenkt sein

### Strategie B: Leave App + Block Activity

Die App versucht, die Ziel-App zu verlassen und eine eigene Block-Activity zu zeigen.

Gut fuer:

- harte Sperren
- "ne, jetzt nicht."

Risiken:

- Zurueck zur Ziel-App kann Endlosschleifen erzeugen
- ohne Accessibility eventuell weniger direkt

### Strategie C: Kombination

Zuerst Ziel-App verlassen, dann eigenen Block-Screen zeigen, bei Rueckkehr zur Ziel-App Overlay anzeigen.

Das ist die empfohlene robuste Strategie fuer harte Sperren.

## UI

### Setup

Erster Start:

1. Kurze Erklaerung der App.
2. Accessibility Service aktivieren.
3. Overlay-Berechtigung aktivieren.
4. Optional Usage Access fuer Fallback/Debug aktivieren.
5. Optional Foreground-Service-Notification erklaeren.
6. Erste Ziel-App auswaehlen.
7. Erste Regel erstellen.

### Hauptscreen

MVP-Hauptscreen:

- Liste geregelter Apps
- Status pro App
- Regeln bearbeiten
- Berechtigungsstatus
- Monitoring starten/stoppen

### Interrupt-Screen

Bestandteile:

- Animation
- kurze Nachricht
- Countdown oder abstrakter Fortschritt
- nach Wartezeit: Zeitwahl
- Hold-to-Choose

### Block-Screen

Bestandteile:

- grosser Text: `ne, jetzt nicht.`
- optional Grund: `Instagram ist bis 08:00 gesperrt.`
- optional Override-Aktion

## Animationstechnik

Empfohlen fuer MVP:

- Jetpack Compose Canvas
- `LaunchedEffect` fuer Animationszeit
- einfache Partikel fuer "Entropie zu Ordnung"
- keine externe Animations-Library noetig

Spaetere Optionen:

- Lottie nur wenn wirklich noetig
- mehrere Animationsprofile
- reduzierte Animation fuer Batteriesparen

## Datenmodell

### TargetAppEntity

```kotlin
data class TargetAppEntity(
    val packageName: String,
    val label: String,
    val enabled: Boolean
)
```

### AppGroupEntity

```kotlin
data class AppGroupEntity(
    val id: Long,
    val name: String,
    val enabled: Boolean
)
```

### RuleEntity

```kotlin
data class RuleEntity(
    val id: Long,
    val targetType: TargetType,
    val targetId: String,
    val blockEnabled: Boolean,
    val interruptEnabled: Boolean,
    val scheduleJson: String,
    val blockConfigJson: String,
    val interruptConfigJson: String,
    val overrideConfigJson: String,
    val lockConfigJson: String,
    val enabled: Boolean
)
```

Fuer das MVP duerfen komplexe Configs als JSON gespeichert werden. Wenn das Modell stabiler ist, koennen sie in normalisierte Tabellen aufgeteilt werden.

### SessionEntity

```kotlin
data class SessionEntity(
    val id: Long,
    val packageName: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
    val allowedDurationMillis: Long,
    val endReason: SessionEndReason?
)
```

### OverrideEntity

```kotlin
data class OverrideEntity(
    val id: Long,
    val packageName: String,
    val createdAtMillis: Long,
    val reason: String?,
    val durationMillis: Long
)
```

## Scheduling

Session-Enden sollten im MVP nicht mit exakten Alarmen geloest werden, solange der Monitoring-Service aktiv ist.

MVP:

- SessionManager haelt aktive Session im Speicher.
- Foreground Service prueft regelmaessig aktive App und Session-Ende.
- Overlay wird angezeigt, sobald Session abgelaufen ist.

Spaeter:

- AlarmManager nur fuer wirklich notwendige exakte Ereignisse.
- WorkManager fuer nicht zeitkritische Statistik- oder Cleanup-Jobs.

Grund: Exakte Alarme sind auf modernen Android-Versionen sensibel und sollten sparsam verwendet werden.

## MVP-Implementierungsplan

### Phase 1: Android-Projekt

- Gradle-Projekt anlegen.
- Kotlin und Compose konfigurieren.
- Minimalen MainScreen bauen.
- Lokale Room-Datenbank vorbereiten.

### Phase 2: Berechtigungen

- Accessibility-Status anzeigen.
- Button zu Accessibility-Einstellungen.
- Overlay-Status anzeigen.
- Button zu Overlay-Einstellungen.
- Optional Usage-Access-Status fuer Fallback/Debug anzeigen.
- Foreground-Service-Notification vorbereiten.

### Phase 3: App-Auswahl

- Launcher-Apps laden.
- Ziel-App speichern.
- Aktivierte Ziel-Apps anzeigen.

### Phase 4: Monitoring-Prototyp

- Foreground Service starten.
- Aktive App ueber Accessibility-Events erkennen.
- Paketname im Debug-Screen anzeigen.
- Erkennungs-Latenz messen.
- Optional gegen UsageStats/UsageEvents vergleichen.

### Phase 5: Rule Engine

- Einfache Regel speichern.
- Aktive App gegen Regel pruefen.
- `Allow`, `Interrupt`, `Block` entscheiden.
- Unit-Tests fuer Prioritaeten schreiben.

### Phase 6: Interrupt-Flow

- Vollbild-Overlay anzeigen.
- Entropie-zu-Ordnung-Animation bauen.
- 20 Sekunden Wartezeit.
- Zeitoptionen verzoegert freischalten.
- Hold-to-Choose implementieren.
- Session starten und Overlay entfernen.

### Phase 7: Session-Ende

- Session-Timer auswerten.
- Nach Ablauf wieder Interrupt anzeigen.
- App-spezifisches Ende-Verhalten vorbereiten.

### Phase 8: Block-Flow

- Block-Screen mit `ne, jetzt nicht.`
- Overlay-only Strategie.
- Leave-App Strategie testen.
- Kombi-Strategie testen.

### Phase 9: Overrides und Lock-Level

- einfache Override-Stufe implementieren.
- Lock-Level als Datenmodell vorbereiten.
- Strikte Lock-Level spaeter ausbauen.

## Tests

### Unit-Tests

Wichtig fuer:

- Rule Engine
- Zeitfenster ueber Mitternacht
- Prioritaeten
- Tageslimit
- Session-Anzahl
- Cooldown
- Override-Logik
- Lock-Level-Logik

### Integrationstests

Wichtig fuer:

- Room DAOs
- SessionManager
- Monitoring-Service-Zustand

### Manuelle Geraetetests

Unvermeidlich fuer:

- Accessibility-Erkennungs-Latenz
- Overlay-Verhalten
- Hersteller-spezifische Hintergrundbeschraenkungen
- Instagram/YouTube/TikTok-Verhalten
- Endlosschleifen beim App-Wechsel

## Technische Risiken

### Andere Apps perfekt blockieren

Eine normale Android-App kann andere Apps nicht perfekt blockieren. Die App wird daher praktisch als Kontrollschicht gebaut:

- Ziel-App erkennen
- Regel bewerten
- Overlay oder Block-Screen anzeigen
- optional Ziel-App verlassen

Das ist fuer Selbstkontrolle ausreichend, aber nicht manipulationssicher wie ein Device-Owner/Kiosk-System.

### Battery Optimization

Android kann Hintergrunddienste stoppen oder einschraenken.

Gegenmassnahmen:

- Foreground Service mit klarer Notification.
- keine aggressiven Polling-Intervalle.
- spaeter Hinweis auf Akku-Optimierungs-Ausnahme, falls noetig.

### Accessibility-Abhaengigkeit

Accessibility ist eine bewusste MVP-Entscheidung, weil der gewuenschte Flow schnell und zuverlaessig auf App-Wechsel reagieren soll.

Entscheidung:

- MVP zuerst mit Accessibility + Overlay testen.
- Usage Access nur als Fallback, Vergleich oder Debug-Werkzeug einplanen.
- Accessibility transparent erklaeren und nur fuer Ziel-App-Erkennung und optionale Navigationsaktionen verwenden.

## Quellen

- Android Developers: UsageStatsManager API Reference: https://developer.android.com/reference/android/app/usage/UsageStatsManager
- Android Developers: AccessibilityService API Reference: https://developer.android.com/reference/android/accessibilityservice/AccessibilityService
- Android Developers: Settings.canDrawOverlays und ACTION_MANAGE_OVERLAY_PERMISSION: https://developer.android.com/reference/android/provider/Settings
- Android Developers: WindowManager.LayoutParams und TYPE_APPLICATION_OVERLAY: https://developer.android.com/reference/android/view/WindowManager.LayoutParams
- Android Developers: Foreground services overview: https://developer.android.com/develop/background-work/services/foreground-services
- Android Developers: Package visibility filtering: https://developer.android.com/training/package-visibility
- Android Developers: AlarmManager API Reference: https://developer.android.com/reference/android/app/AlarmManager
