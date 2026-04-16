# App zur Kontrolle (Android)




## Features 


- Kontrolliert mein Verhalten, damit ich nicht zuviel am Handy sitze
- Gegen Instragramm etc, die mich möglichst am Ende haben wollen
- Kombination AppBlock und one sec
- Features: 
    * einstelllungen für apps oder gruppen von apps
    * Ich möchte zeiten festlegen können, wo ich das Handy nicht benutzen (Wochentag, Monat, Ausserdem übernacht)
    * ausserdem feature, dass App verzögert gestartet wird
    * ausserdem anti scroll feature. Ich wähle nach Verzögerung Zeit aus, wo Verzögerung gestartet 



## Vorgehen
1. Features festlegen (unklarheiten, genau die Features festlegen)
2. Technische Spezifikation
3. programmierung

## Programmierung 
tests schreiben, viele Kommentare, git commits öfter machen 

## Fragen beantworten

Was heißt “blockieren” konkret?

     Option B: Vollbild-Overlay liegt über der App.
     Option C: Beides versuchen: erst Home/Block-Screen, falls nötig Overlay. (müssen wir ausprobieren, lass eine einstellung sein)
  2. Soll es Overrides geben?
     Zum Beispiel: “Trotz Sperrzeit öffnen” nach 60 Sekunden Wartezeit + Grund eintippen. Oder sollen manche
     Sperren wirklich gar keinen Override haben?
klingt gut!
  3. Wie streng soll Manipulationsschutz sein?
     Beispiele: App-Deinstallation erschweren, Einstellungen nur nach Wartezeit änderbar, Regeln nicht sofort
     deaktivierbar, “Änderungen gelten erst morgen”.
(das soll eine einstellung seisn)
  4. Was genau meinst du mit Anti-Scroll?
     Möglich wären mehrere Varianten:
      - Session-Limit: Nach X Minuten wird unterbrochen.
      - Scroll-Bremse: Nach bestimmter Nutzungszeit kommt ein Interrupt.
		(beides )
      - “Weiter nur nach bewusster Entscheidung”: alle paar Minuten erscheint ein Screen. (ja)
  5. Welche Apps sind Ziel Nummer 1?
     Instagram ist klar. Geht es auch um YouTube, Browser, Reddit, TikTok, WhatsApp, Spiele? (definitv frei einstellbar)
  6. Soll die App Nutzungsstatistiken speichern?
     Minimal: Öffnungen, abgebrochene Starts, Sessions, Gesamtzeit pro App.
     Oder bewusst datensparsam: nur aktuelle Limits, keine Historie. (ja, aber unwichtig erstelmmal)
  7. Soll alles lokal bleiben?
     Für privat/F-Droid würde ich sagen: keine Cloud, kein Account, keine Telemetrie, lokale Datenbank. (ja!)
  8. Wie sollen Regeln konfiguriert werden?
     Einfacher MVP:
      - App auswählen
      - Modus wählen: Blockieren, Unterbrechen, beides
      - (beides sollten seperate Einstellungen sein)
      - Sperrzeiten setzen
      - Delay setzen
      - Session-Limit setzen
      - Cooldown setzen
      - Regeln wieder löschen können, mit kurzer Bestätigung
      - Monitoring starten/stoppen, damit gespeicherte Regeln wirklich auf geöffnete Apps angewendet werden


flow ist eher für Reibung:
ich öffne Insta, dann Animation (welche?) , Zeit varibale, standard  20 sec, dann wähle ich eine Scroll Zeit aus (1 min - 10 min), dann halt Insta und dann nach z.B. 1 min selbe Animation mit neuer Erbingus zeit (Denke dir dabei gerne motivierende Nachrichten aus!s)

flow für block:
ne, jetzt nicht. 



  1. Soll die Scroll-Zeit frei eingegeben werden oder nur feste Buttons haben?
     Mein Vorschlag: feste Buttons 1, 3, 5, 10 Minuten. Optional später frei konfigurierbar.
(kannst du eine etwas schwierigere ui machen?
  2. Was passiert nach Ablauf der Scroll-Zeit?
     Option A: Sofort Overlay über Instagram.
     Option B: App wird verlassen und Block-Screen erscheint.
     Option C: Einstellung pro App, wie du schon bei Blockieren vorgeschlagen hast. 
option c
  3. Darf man nach Ablauf direkt nochmal Zeit wählen?
     Oder soll es nach jeder Session wieder eine Wartezeit geben? Warte zeit natürlich
     Beispiel: 20s warten, 3min scrollen, dann wieder 20s warten.
  4. Soll es eine maximale Anzahl Sessions geben?
     Beispiel: Instagram maximal 3 Sessions pro Tag, unabhängig von Minuten.
einstellung
  5. Wie streng sollen Overrides sein?
     Ich würde drei Override-Level definieren:

     Kein Override
     Override mit Wartezeit
     Override mit Wartezeit + Grund eintippen
einstellung
  6. Wie soll “Änderungen gelten erst später” funktionieren?
     Beispiel:

     Lock-Level 0: Änderungen sofort
     Lock-Level 1: Änderungen nach 10 Minuten
     Lock-Level 2: Änderungen erst morgen
     Lock-Level 3: Änderungen nur außerhalb Sperrzeit
jo einstellung
  7. Welche Animation meinst du ungefähr?
     Eher ruhig/meditativ, nervig/reibend, spielerisch, absurd? Für die Wirkung ist das nicht egal. Eine gute
     Anti-Impulse-Animation sollte nicht belohnend sein, sondern entschleunigen.
schlag mal vor, ich bin gespannt
