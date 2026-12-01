# Puzzle Board — inoffizieller Murdoku-PDF-Editor (0.1.0)

Android-Projekt für private Rätselbearbeitung. Keine Originalrätsel werden mitgeliefert: Die App lädt die ausgewählte PDF erst bei Bedarf von https://murdoku.com/de/print bzw. deren direkten PDF-Links. Die Original-PDF bleibt unverändert. Alle Rechte an Rätseln und Illustrationen verbleiben bei den jeweiligen Rechteinhabern. Kein offizielles Produkt von Murdoku.

## APK bauen: Android Studio (Windows / Linux / macOS)

1. ZIP entpacken und den Ordner `MurdokuBoard` in Android Studio öffnen (`File > Open`).
2. Android SDK Platform 35, Build Tools 35.0.0 und JDK 17 (oder kompatibles JDK) installieren. Gradle-Synchronisierung zulassen. Das Projekt verwendet Android Gradle Plugin 8.7.3 und Gradle 8.9.
3. Falls Android Studio nach einer Gradle-Distribution fragt: Gradle 8.9 auswählen. Das Projekt enthält keinen binären Gradle-Wrapper. Alternativ Gradle 8.9 separat von https://gradle.org/releases/ installieren und `gradle :app:assembleDebug` im Projektordner ausführen.
4. In Android Studio `Build > Generate App Bundles or APKs > Generate APKs` (Bezeichnung je nach Version leicht unterschiedlich) wählen.
5. Ausgabe: `app/build/outputs/apk/debug/app-debug.apk`. Auf das Smartphone übertragen und installieren. Android kann die einmalige Erlaubnis zur Installation unbekannter Apps für den verwendeten Dateimanager verlangen. Nur eigene vertrauenswürdige APKs installieren.

## APK ohne Android Studio: GitHub Actions

1. Ein privates GitHub-Repository anlegen und den **Inhalt** von `MurdokuBoard` einschließlich `.github/workflows/apk.yml` hochladen oder per Git pushen. Die Datei muss direkt unter `.github/workflows/` im Repository liegen.
2. Unter `Actions` den Workflow `Android APK` öffnen. Er startet bei einem Push automatisch, andernfalls `Run workflow` nutzen (die Workflow-Datei muss auf dem Default-Branch liegen).
3. Nach einem erfolgreichen Build im jeweiligen Workflow-Lauf unter `Artifacts` die Datei `PuzzleBoard-APK` herunterladen und entpacken. Darin liegt `app-debug.apk`.
4. APK installieren wie oben. Bei späteren Debug-Builds in GitHub Actions können wechselnde Debug-Signaturen eine Neuinstallation erzwingen. Eine Deinstallation löscht lokale Rätsel und Markierungen. Für dauerhaft aktualisierbare APKs sollte ein eigener Signaturschlüssel verwendet werden.

## Bedienung

- Einen der zwölf Fälle auswählen, farbig oder schwarzweiß. Die erste Auswahl lädt die PDF aus dem Internet. Danach ist die jeweilige Variante offline verfügbar.
- `PDF importieren`: eigene PDF-Datei auswählen, z. B. weitere Fälle oder selbst erstellte Rätsel. Mehrseitige PDFs werden über die Seitentasten navigiert.
- Text: Initialen oder beliebige kurze Texte über `Text: A` einstellen und durch Tippen platzieren. Die Größe richtet sich nach dem Zoom zum Zeitpunkt der Platzierung. Für kleine Rasterzellen zuerst hineinzoomen.
- X, Haken, Freihand-Stift und transparenten Marker über die Werkzeugleiste wählen. Hinweise können mit dem Haken markiert oder mit dem Stift durchgestrichen werden. Die Werkzeugleiste lässt sich horizontal scrollen.
- Ein Finger markiert. Im Handmodus verschiebt ein Finger das Blatt. Mit zwei Fingern zoomen und verschieben (auch in anderen Modi).
- Radierer: auf die zu entfernende Markierung tippen. Undo/Redo für bis zu 60 Bearbeitungsschritte pro geöffneter Seite. Nach erneutem Öffnen bleiben die Markierungen erhalten, nicht die Undo-Historie.
- Notiz: freie Fallnotizen. Markierungen werden pro PDF und Seite im privaten App-Speicher gespeichert. Farb- und Schwarzweißversionen sind separate Dokumente.
- Die Lösung öffnet sich erst nach einer Sicherheitsabfrage im Browser.

## Technische Daten und Grenzen

- Native Android Activity, Java, Android PdfRenderer, Canvas. Keine externen Laufzeitbibliotheken, kein Konto, keine Werbung, keine Telemetrie im Quellcode. Internetberechtigung nur für PDF-Abruf. Android 8.0+ (API 26), targetSdk 34.
- Markierungen in normalisierten Seitenkoordinaten als JSON; PDF-Dateien im privaten App-Speicher. Notizen in SharedPreferences. Keine Änderung der Original-PDF, kein Export in dieser Version.
- Die Rastererkennung, automatische Zeilen-/Spaltenkreuze, automatischer Lösungscheck und separate maschinenlesbare Hinweisliste sind nicht implementiert. Die App ist ein PDF-Editor, kein Solver. Die ursprüngliche Sprache der PDFs bleibt erhalten.
- Importgröße begrenzt auf 80 MB. Darstellung maximal 3600 Pixel je längster Seite. Große PDF-Dateien können je nach Gerät langsam sein.
- Die Links für die 12 Fälle in beiden Farbvarianten sowie die Lösungen wurden mit der Originalseite abgeglichen. Der Java-Quellcode wurde auf Syntax geprüft. Android SDK / Gradle waren in der Erstellungsumgebung nicht verfügbar, daher kein kompilierter oder signierter APK-Build und kein Gerätetest. Der erste Build kann Anpassungen erfordern.

## Empfohlener Abnahmetest nach dem ersten Build

1. Car Repair in Farbe herunterladen, prüfen, dass die Datei im Hoch- und Querformat sichtbar ist.
2. Hineinzoomen, A / X / Haken setzen und Freihand zeichnen. Zwei-Finger-Geste darf keine Markierung hinterlassen.
3. Undo, Redo und Radierer testen. App schließen, Flugmodus aktivieren, Fall wieder öffnen und gespeicherte Markierungen prüfen.
4. Schwarzweiß-Variante und einen eigenen mehrseitigen PDF-Import prüfen. Eine ungültige PDF muss mit Fehler abgewiesen werden.
5. Bei großem 16×16-Fall die Lesbarkeit und Performance beurteilen.
