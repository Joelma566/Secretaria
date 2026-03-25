# Sekrtaria - Medical AI Assistent

Dieses System unterstützt bei der Analyse von Patiententexten, der Suche nach ICD-10 Codes und GebüH-Abrechnungsziffern.

## Ausführung mit Docker (Empfohlen)

Die Ausführung über Docker ist der einfachste Weg, das System stabil und isoliert zu betreiben.

### Voraussetzungen

#### Auf Ubuntu 24.04 (Die einfachste Installation)
Führen Sie diese Befehle nacheinander aus:

```bash
# 1. Docker installieren
sudo apt update
sudo apt install -y docker.io docker-compose-v2

# 2. Docker Dienst starten
sudo systemctl start docker
sudo systemctl enable docker

# 3. Berechtigungen setzen
sudo usermod -aG docker $USER

# 4. (Optional) Sofort-Fix für Berechtigungen ohne Neustart
sudo chmod 666 /var/run/docker.sock
```
*Empfehlung: Starten Sie Ihren Computer einmal neu, damit alle Gruppenberechtigungen sauber übernommen werden.*

### Starten der Software
1. Erstelle eine Datei namens `.env` im Hauptverzeichnis.
2. Füge deinen OpenAI API Key ein: `OPENAI_API_KEY=sk-xxxx...`.
   *(Hinweis: Der Name in der .env bleibt 'OPENAI_API_KEY', das System reicht ihn automatisch an die App weiter).*
3. Starte die Software:
   ```bash
   docker compose up -d
   ```
   *(Hinweis: Nutze 'docker compose' mit Leerzeichen statt 'docker-compose' mit Bindestrich).*
5. Die Anwendung ist nun unter [http://localhost:8084](http://localhost:8084) erreichbar.

### Warum Docker? (Für Nicht-ITler)
Stellen Sie sich Docker wie einen "versiegelten Container" vor. In diesem Container befindet sich alles, was die Software zum Laufen braucht (die richtige Java-Version, alle Bibliotheken, etc.). 
- **Einfachheit**: Sie müssen nichts auf Ihrem Computer installieren außer Docker.
- **Konsistenz**: Die Software läuft in dem Container exakt so, wie sie entwickelt wurde, egal welches Betriebssystem Sie nutzen.
- **Sicherheit**: Der API-Key wird sicher über Umgebungsvariablen an den Container übergeben, statt ihn fest in den Code zu schreiben.

## Ubuntu Desktop Icon
Um die Anwendung bequem über das Ubuntu-Startmenü zu starten:
1. Führe das Installationsskript aus:
   ```bash
   ./install_icon.sh
   ```
2. Du findest die App nun unter dem Namen "Sekrtaria" in deinen Anwendungen.

## Versionierung
Die Version der Software wird im `build.gradle.kts` definiert und beim Build des Docker-Images als Tag verwendet. In der Benutzeroberfläche wird die aktuelle Version oben rechts angezeigt.

## Manueller Build (für Entwickler)
Falls Sie das Docker-Image manuell bauen möchten:
```bash
docker compose build
```
