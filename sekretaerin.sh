#!/bin/bash
# In das Verzeichnis dieses Skripts wechseln
cd "$(dirname "$0")"

echo "--- Medical AI Assistent (Sekretärin) wird gestartet ---"

# Die .env Datei laden (da steht dein OpenAI Key drin)
if [ -f .env ]; then
    export $(grep -v '^#' .env | xargs)
    echo "✅ Einstellungen aus .env geladen."
else
    echo "⚠️ Warnung: .env Datei nicht gefunden!"
fi

# Das Programm mit Docker starten
echo "🚀 Anwendung wird über Docker gestartet..."
docker compose up -d

# Warten bis der Server antwortet und dann den Browser öffnen
echo "⏳ Warte auf Server-Start..."
for i in {1..30}; do
    if curl -s http://localhost:8084/api/version > /dev/null; then
        echo "✅ Server ist bereit!"
        xdg-open http://localhost:8084
        break
    fi
    sleep 2
done

echo "--- Anwendung läuft im Hintergrund ---"
echo "Zum Beenden: 'docker compose down' im Terminal eingeben."
# Optional: Logs anzeigen, falls der Benutzer das Fenster offen lässt
docker compose logs -f
