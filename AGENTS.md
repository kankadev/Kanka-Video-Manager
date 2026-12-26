# Kanka Video Manager

## Automatischer Abschluss jeder Änderung

Führe nach jeder abgeschlossenen Änderung in diesem Repository selbstständig
die folgenden Schritte aus. Der Nutzer hat Build, Tests, Commit und Push
dauerhaft beauftragt. Frage dafür nicht erneut nach, sofern der Nutzer für
die konkrete Aufgabe nichts anderes vorgibt.

1. Prüfe den aktuellen Branch, den Arbeitsbaum und den Diff. Bewahre fremde
   Änderungen und bereits vorgemerkte Dateien.
2. Baue das Projekt mit `mvn verify` und führe die Tests ohne Überspringen aus.
   Unter Windows kann `start.local.cmd` die lokale Java- und Maven-Umgebung
   einrichten. Prüfe die geänderte Funktion zusätzlich gezielt, insbesondere
   wenn automatisierte Tests fehlen. Verwende für Dateiaktionen Testdaten.
3. Behebe Fehler und wiederhole die Prüfungen. Committe nach erfolgreicher
   Prüfung nur die zur Aufgabe gehörenden Änderungen mit einer aussagekräftigen
   Commit-Nachricht. Lasse unbeabsichtigte Build-Artefakte außen vor.
4. Pushe den Commit auf den zugehörigen Branch von `origin` im GitHub-Repository
   `kankadev/Kanka-Video-Manager` (standardmäßig `main`). Nutze bei Bedarf
   das angemeldete GitHub Desktop. Verwende keinen Force-Push.
5. Vergleiche den lokalen Commit mit dem Branch auf GitHub und prüfe den
   Arbeitsbaum. Berichte kurz über Build, tatsächlich ausgeführte Tests,
   Commit und Push. Benenne bei einer Blockade den Grund und offene Schritte.
