# Features

## Ziel

Die App ist eine lokale Android-App zur Selbstkontrolle. Sie soll impulsives Oeffnen und langes Scrollen in frei waehlbaren Apps erschweren oder verhindern.

Die App ist primaer fuer private Nutzung oder F-Droid gedacht. Play-Store-Kompatibilitaet ist kein Hauptziel.

## Grundprinzipien

- Alles bleibt lokal auf dem Geraet.
- Kein Account.
- Keine Cloud.
- Keine Telemetrie.
- Ziel-Apps sind frei einstellbar.
- Apps koennen einzeln oder in Gruppen geregelt werden.
- Eine App kann gleichzeitig Blockier-Regeln und Reibungs-Regeln haben.
- Blockierende Regeln haben Vorrang vor Reibungs-Regeln.
- Strenge und Manipulationsschutz sind einstellbar.

## Kernkonzepte

### Ziel-App

Eine Ziel-App ist eine installierte Android-App, auf die Regeln angewendet werden.

Beispiele:

- Instagram
- YouTube
- TikTok
- Reddit
- Browser
- Spiele
- Messenger

### App-Gruppe

Eine App-Gruppe fasst mehrere Ziel-Apps zusammen. Diese Gruppen sind vom User selbst konfiguierirbar. 

Beispiele:

- Social Media
- Video
- Browser
- Spiele
- Messenger

### Regel

Eine Regel beschreibt, was bei einer Ziel-App oder App-Gruppe passieren soll.

Eine Regel kann enthalten:

- Ziel-App oder App-Gruppe
- aktive Tage
- aktive Uhrzeiten
- Blockier-Verhalten
- Reibungs-Verhalten
- Session-Limit
- Cooldown
- Tageslimit
- maximale Session-Anzahl
- Override-Verhalten
- Manipulationsschutz

### Regelverwaltung

Regeln muessen lokal verwaltet werden koennen.

MVP-Funktionen:

- Regel fuer eine Ziel-App erstellen.
- Bestehende Regel fuer dieselbe Ziel-App beim Speichern ersetzen.
- Regel loeschen.

Beim Loeschen einer Regel gilt:

- Die Ziel-App wird danach nicht mehr kontrolliert, solange keine andere passende Gruppenregel existiert.
- Die Regel wird lokal vom Geraet entfernt.
- Vor dem Loeschen soll eine kurze Bestaetigung erscheinen, damit Regeln nicht versehentlich entfernt werden.

## Regelprioritaet

Wenn mehrere Regeln gleichzeitig gelten, entscheidet die Prioritaet:

1. Harte Sperrzeit blockiert immer zuerst.
2. Cooldown blockiert vor neuer Nutzung.
3. Tageslimit oder maximale Session-Anzahl blockieren vor neuer Nutzung.
4. Wenn nichts blockiert, greift die bewusste Unterbrechung.

Beispiel:

```text
Instagram:
- 23:00-08:00 komplett blockiert
- 08:00-23:00 mit Reibung nutzbar
- 20 Sekunden Wartezeit vor jeder Session
- Session-Auswahl: 1 bis 10 Minuten
- Nach jeder Session wieder Wartezeit
- Maximal 30 Minuten pro Tag
```

## Feature: Laufendes Monitoring

Gespeicherte Regeln sollen nicht nur konfigurierbar sein, sondern auf dem Geraet aktiv wirken.

MVP-Verhalten:

- Der Nutzer startet und stoppt das Monitoring in der App.
- Das Monitoring laeuft als Foreground-Service mit sichtbarer Notification.
- Die aktuell geoeffnete Vordergrund-App wird lokal per Accessibility Service erkannt.
- Wenn eine Ziel-App erkannt wird, wird die passende Regel ausgewertet.
- Bei einer Block-Entscheidung erscheint ein Vollbild-Overlay.
- Bei einer Reibungs-Entscheidung erscheint ein Vollbild-Interrupt mit Wartezeit und Session-Auswahl.

Voraussetzungen:

- Accessibility Service muss in den Android-Einstellungen aktiviert sein.
- Overlay-Berechtigung muss in den Android-Einstellungen aktiviert sein.
- Ohne gestartetes Monitoring werden Ziel-Apps nicht blockiert oder unterbrochen.

## Feature: Blockieren

Blockieren bedeutet: Die App soll in bestimmten Zeiten oder nach bestimmten Limits nicht nutzbar sein.

Blockieren wird verwendet fuer:

- Sperrzeiten
- Nachtmodus
- Cooldowns
- erreichte Tageslimits
- erreichte maximale Session-Anzahl

### Block-Flow

Der Block-Flow soll kurz, hart und nicht diskutierend sein.

Beispieltext:

```text
ne, jetzt nicht.
```

Optional darunter:

```text
Instagram ist bis 08:00 gesperrt.
```

Wenn Override erlaubt ist, erscheint eine bewusst unattraktive Override-Aktion.

### Block-Verhalten

Das konkrete technische Verhalten ist einstellbar, weil auf Android ausprobiert werden muss, was stabil funktioniert.

Optionen:

- Vollbild-Overlay liegt ueber der Ziel-App.
- Ziel-App wird verlassen und ein Block-Screen wird angezeigt.
- Kombination: zuerst App verlassen, bei Bedarf Overlay als Fallback.

### Block-Override

Overrides sind einstellbar.

Moegliche Stufen:

- Kein Override.
- Override mit Wartezeit.
- Override mit Wartezeit und Grund eintippen.

Beispiel fuer strengen Override:

```text
Ich entscheide mich bewusst, diese Sperre zu umgehen.
```

## Feature: Bewusste Unterbrechung

Die bewusste Unterbrechung ist der zentrale Anti-Scroll-Flow. Sie soll den Autopilot unterbrechen, bevor die Ziel-App nutzbar wird.

### Reibungs-Flow

Standardablauf:

1. Nutzer oeffnet eine Ziel-App.
2. Die App zeigt einen Vollbild-Interrupt.
3. Eine Animation laeuft.
4. Standard-Wartezeit: 20 Sekunden.
5. Danach kann eine Scroll-Zeit gewaehlt werden.
6. Die Ziel-App wird fuer die gewaehlte Zeit freigegeben.
7. Nach Ablauf der Zeit erscheint wieder der Interrupt.
8. Vor einer neuen Session muss wieder gewartet werden.

### Session-Zeit

Die Scroll-Zeit soll bewusst gewaehlt werden.

Grundbereich:

```text
1 bis 10 Minuten
```

Die konkrete Auswahl soll nicht zu einfach sein. Ziel ist Reibung, nicht Komfort.

### Schwierige Zeitwahl

Mehrere UI-Varianten sollen moeglich sein oder spaeter getestet werden.

#### Variante 1: Hold-to-Choose

Der Nutzer muss die gewuenschte Dauer gedrueckt halten.

Beispiel:

```text
1 Minute: 1 Sekunde halten
3 Minuten: 3 Sekunden halten
5 Minuten: 5 Sekunden halten
10 Minuten: 10 Sekunden halten
```

#### Variante 2: Slider mit Widerstand

Ein Slider startet bei 1 Minute. Mehr Zeit muss langsam und bewusst gezogen werden. Wenn zu schnell gezogen wird, federt der Slider zurueck.

#### Variante 3: Text bestaetigen

Laengere Sessions muessen mit einem Satz bestaetigt werden.

Beispiel:

```text
Ich will jetzt 10 Minuten Instagram nutzen.
```

#### Variante 4: Token-Auswahl

Jede Session kostet Tages-Tokens. Laengere Sessions kosten ueberproportional mehr.

Beispiel:

```text
1 Minute kostet 1 Token
5 Minuten kosten 6 Tokens
10 Minuten kosten 15 Tokens
```

#### Variante 5: Verzögertes Freischalten von Optionen

Nach der Wartezeit erscheinen zuerst nur kurze Sessions. Laengere Sessions erscheinen erst nach weiterer Wartezeit.

Beispiel:

```text
Nach 20 Sekunden: 1 Minute
Nach 25 Sekunden: 3 Minuten
Nach 35 Sekunden: 5 Minuten
Nach 50 Sekunden: 10 Minuten
```

### Empfohlene MVP-Zeitwahl

Fuer das MVP wird diese Kombination empfohlen:

- Optionen werden zeitverzoegert freigeschaltet.
- Auswahl muss per Hold-to-Choose bestaetigt werden.

Das erzeugt Reibung, bleibt aber technisch ueberschaubar.

## Feature: Anti-Scroll

Anti-Scroll bedeutet nicht nur App-Blockierung, sondern wiederkehrende bewusste Unterbrechung.

Anti-Scroll besteht aus:

- Wartezeit vor der Nutzung.
- Bewusster Wahl einer kurzen Session.
- Unterbrechung nach Ablauf der Session.
- Erneuter Wartezeit vor weiterer Nutzung.
- Optionalem Cooldown.
- Optionalem Tageslimit.
- Optionaler maximaler Session-Anzahl.

## Animationen

Animationen sollen entschleunigen. Sie duerfen gut aussehen, sollen aber nicht belohnend oder suchterzeugend wirken.

### Animation 1: Sand oder Staub

Ein Kreis oder abstraktes Glas fuellt sich langsam mit Koernern.

Wirkung:

- ruhig
- nachvollziehbar
- Wartezeit fuehlt sich konkret an

Passende Nachricht:

```text
Warte kurz, bevor du handelst.
```

### Animation 2: Atemkreis

Ein Kreis wird langsam groesser und kleiner.

Wirkung:

- meditativ
- beruhigend
- sehr einfach umzusetzen

Passende Nachricht:

```text
Einmal kurz raus aus dem Autopilot.
```

### Animation 3: Entropie zu Ordnung

Kleine Punkte bewegen sich zuerst chaotisch und ordnen sich langsam zu einer Linie, einem Kreis oder einer ruhigen Form.

Wirkung:

- Impuls wird sichtbar sortiert
- passt gut zur Idee von Selbstkontrolle
- visuell interessant, aber nicht belohnend

Passende Nachricht:

```text
Du entscheidest gleich.
```

### Animation 4: Langsame Tuer

Eine abstrakte Tuer oder Flaeche oeffnet sich langsam.

Wirkung:

- passt zum Oeffnen einer App
- macht Freigabe visuell greifbar

Passende Nachricht:

```text
Noch nicht sofort.
```

### Animation 5: Minimaler Progress

Ein sehr reduzierter Balken oder Kreis zeigt die Wartezeit.

Wirkung:

- trocken
- direkt
- wenig Ablenkung

Passende Nachricht:

```text
20 Sekunden Abstand.
```

### Empfohlene MVP-Animation

Fuer das MVP wird "Entropie zu Ordnung" empfohlen.

Gruende:

- passt semantisch zur App
- wirkt weniger generisch als ein normaler Ladebalken
- kann spaeter optisch erweitert werden
- laesst sich mit einfachen Canvas- oder Compose-Animationen bauen

## Motivierende Nachrichten

Nachrichten sollen kurz sein. Sie sollen nicht kitschig sein und keine Belohnung erzeugen.

Beispiele:

```text
Willst du das gerade wirklich?
Nur kurz warten.
Autopilot pausiert.
Du entscheidest gleich.
Nicht scrollen aus Reflex.
Noch ein paar Sekunden Abstand.
Kurz raus aus dem Reflex.
Du musst nicht sofort reagieren.
Erst Abstand, dann Entscheidung.
```

## Feature: Cooldown

Nach einer Session kann ein Cooldown aktiv sein.

Beispiel:

```text
Nach 5 Minuten Instagram: 20 Minuten Pause.
```

Wenn eine Ziel-App waehrend des Cooldowns geoeffnet wird, greift der Block-Flow.

## Feature: Tageslimit

Pro Ziel-App oder App-Gruppe kann ein Tageslimit gesetzt werden.

Beispiel:

```text
Social Media: maximal 30 Minuten pro Tag.
```

Wenn das Tageslimit erreicht ist, greift der Block-Flow bis zum naechsten Tag.

## Feature: Maximale Session-Anzahl

Pro Ziel-App oder App-Gruppe kann eine maximale Anzahl Sessions pro Tag gesetzt werden.

Beispiel:

```text
Instagram: maximal 3 Sessions pro Tag.
```

Wenn die maximale Anzahl erreicht ist, greift der Block-Flow.

## Feature: Sperrzeiten

Sperrzeiten blockieren Apps oder App-Gruppen in bestimmten Zeitraeumen.

Beispiele:

```text
Instagram: jeden Tag 23:00-08:00 blockiert.
Social Media: Montag-Freitag 09:00-17:00 blockiert.
Browser: Sonntag komplett blockiert.
```

Sperrzeiten koennen enthalten:

- Wochentage
- Uhrzeiten
- Nachtbereiche ueber Mitternacht
- optional spaeter Monats- oder Datumsregeln

## Feature: Manipulationsschutz

Manipulationsschutz soll einstellbar sein. Ziel ist nicht perfekte Sicherheit, sondern weniger impulsives Deaktivieren.

Moegliche Lock-Level:

- Level 0: Aenderungen gelten sofort.
- Level 1: Aenderungen gelten nach 10 Minuten.
- Level 2: Aenderungen gelten erst morgen.
- Level 3: Aenderungen gelten nur ausserhalb aktiver Sperrzeiten.

Weitere moegliche Schutzfunktionen:

- App-Deaktivierung erschweren.
- Regeln nicht sofort abschaltbar machen.
- Kritische Einstellungen nur nach Wartezeit aendern.
- Optionaler Bestaetigungssatz bei Deaktivierung.

## Feature: Statistiken

Statistiken sind gewuenscht, aber nicht wichtig fuer das erste MVP.

Moegliche spaetere Statistiken:

- App-Oeffnungen
- abgebrochene Starts
- gestartete Sessions
- Gesamtzeit pro App
- Gesamtzeit pro App-Gruppe
- Overrides
- erreichte Sperren

## MVP

Das erste MVP soll den Kernnutzen testen.

### Enthalten

- Lokale Android-App.
- Auswahl installierter Ziel-Apps.
- Eine einfache App-Gruppe.
- Reibungs-Regel pro App.
- Blockier-Regel pro App.
- 20 Sekunden Standard-Wartezeit.
- Session-Zeit 1 bis 10 Minuten.
- Zeitwahl mit verzögertem Freischalten und Hold-to-Choose.
- Unterbrechung nach Ablauf der Session.
- Erneute Wartezeit vor weiterer Session.
- Einfacher Block-Screen mit "ne, jetzt nicht."
- Einstellbares Block-Verhalten: Overlay, App verlassen, Kombination.
- Einfaches Override-Level.
- Lokale Speicherung.

### Nicht im ersten MVP

- Ausgefeilte Statistiken.
- Cloud-Sync.
- Account-System.
- Perfekter Manipulationsschutz.
- Play-Store-Optimierung.
- Komplexe Monatsregeln.
- Device-Owner- oder Kiosk-Modus.

## Technische Annahmen

Die technische Umsetzung muss auf einem echten Android-Geraet getestet werden.

Voraussichtlich relevante Android-Bausteine:

- Accessibility Service zur schnellen Erkennung der gerade genutzten App.
- Usage Access optional als Fallback oder Debug-Hilfe.
- Vollbild-Activity oder Overlay fuer Interrupts und Block-Screens.
- Lokale Datenbank fuer Regeln und spaetere Statistiken.

Risiko:

- Eine normale Android-App kann andere Apps nicht perfekt blockieren.
- Blockieren wird wahrscheinlich als Kombination aus Erkennung, Overlay und Zurueck-zur-Home-Logik umgesetzt.
- Stabilitaet kann je nach Android-Version und Hersteller variieren.

## Offene technische Tests

- Erkennt die App Ziel-Apps schnell genug ueber Accessibility Events?
- Ist Usage Access als Fallback hilfreich oder unnoetig?
- Funktioniert Overlay stabil ueber Instagram und anderen Ziel-Apps?
- Funktioniert Zurueck-zur-Home plus Block-Screen besser als Overlay?
- Welche Variante ist auf dem Zielgeraet am wenigsten umgehbar?
- Wie verhindert man Endlosschleifen beim Wechsel zwischen Ziel-App und Block-Screen?
