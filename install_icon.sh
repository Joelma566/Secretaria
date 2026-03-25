#!/bin/bash
# Pfade auflösen
PROJECT_DIR=$(pwd)
DESKTOP_FILE="sekrtaria.desktop"
TARGET_DIR="$HOME/.local/share/applications"

echo "Installiere Sekrtaria Desktop Starter..."

# Sicherstellen, dass die Skripte ausführbar sind
chmod +x "$PROJECT_DIR/sekretaerin.sh"
chmod +x "$PROJECT_DIR/gradlew"

# Desktop-Datei anpassen (Pfade absolut setzen, falls noch nicht geschehen)
# Da wir sie gerade erstellt haben, passen wir sie zur Sicherheit an den aktuellen Pfad an
sed -i "s|Exec=.*|Exec=$PROJECT_DIR/sekretaerin.sh|" "$DESKTOP_FILE"
sed -i "s|Icon=.*|Icon=$PROJECT_DIR/icon.svg|" "$DESKTOP_FILE"

# In das Anwendungen-Verzeichnis kopieren
cp "$DESKTOP_FILE" "$TARGET_DIR/"
chmod +x "$TARGET_DIR/$DESKTOP_FILE"

echo "✅ Installation abgeschlossen."
echo "Das Icon sollte nun in deinem Anwendungsmenü (Ubuntu Starter) erscheinen."
echo "Suche einfach nach 'Sekrtaria'."
