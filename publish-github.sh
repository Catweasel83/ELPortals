#!/bin/bash

set -Eeuo pipefail

# ==========================================
# ELPortals - GitHub Publisher
# Author: Catweasel
# ==========================================

PROJECT_DIR="$(pwd)"

echo
echo "=========================================="
echo "       ELPortals GitHub Publisher"
echo "=========================================="
echo

# Projekt prüfen

if [[ ! -f "pom.xml" ]]; then
    echo "[ERROR] Keine pom.xml gefunden."
    exit 1
fi

if [[ ! -d "src/main/java/de/elportals" ]]; then
    echo "[ERROR] ELPortals Sourcecode nicht gefunden."
    exit 1
fi

# Voraussetzungen prüfen

for cmd in git mvn gh python3; do
    if ! command -v "$cmd" >/dev/null 2>&1; then
        echo "[ERROR] $cmd ist nicht installiert."
        exit 1
    fi
done

# GitHub Anmeldung prüfen

if ! gh auth status >/dev/null 2>&1; then
    echo "[ERROR] Keine GitHub-Anmeldung."
    echo "Bitte zuerst gh auth login ausführen."
    exit 1
fi

# Version aus pom.xml lesen

VERSION=$(python3 - <<'PY'
import xml.etree.ElementTree as ET

root = ET.parse("pom.xml").getroot()
ns = {"m": "http://maven.apache.org/POM/4.0.0"}
version = root.find("m:version", ns)

if version is None:
    raise SystemExit("Keine Projektversion gefunden.")

print(version.text)
PY
)

JAR="target/ELPortals-${VERSION}.jar"
TAG="v${VERSION}"

echo "[INFO] Projekt: ELPortals"
echo "[INFO] Version: $VERSION"
echo

# Repository-Informationen

read -rp "GitHub Repository-Name [ELPortals]: " REPO
REPO="${REPO:-ELPortals}"

read -rp "Repository-Beschreibung [Minecraft Portal Plugin]: " DESCRIPTION
DESCRIPTION="${DESCRIPTION:-Minecraft Portal Management Plugin for Paper}"

echo
echo "Repository-Sichtbarkeit:"
echo "1 = Public"
echo "2 = Private"

read -rp "Auswahl [1]: " VISIBILITY
VISIBILITY="${VISIBILITY:-1}"

if [[ "$VISIBILITY" == "1" ]]; then
    VISIBILITY_FLAG="--public"
elif [[ "$VISIBILITY" == "2" ]]; then
    VISIBILITY_FLAG="--private"
else
    echo "[ERROR] Ungültige Auswahl."
    exit 1
fi

# Maven Build

echo
echo "[INFO] Baue ELPortals..."

mvn clean package

if [[ ! -f "$JAR" ]]; then
    echo "[ERROR] JAR nicht gefunden: $JAR"
    exit 1
fi

echo "[OK] Build erfolgreich."
echo

# README erstellen, falls nicht vorhanden

if [[ ! -f README.md ]]; then

cat > README.md <<EOF
# ELPortals

Minecraft Portal Management Plugin for Paper.

**Version:** ${VERSION}

**Author:** Catweasel

## Features

- Graphical portal management.
- Enable and disable portals.
- Portal information via right-click.
- Automatic GUI refresh.
- Portal loading on server startup.
- Permission-controlled administration.

## GUI Controls

| Action | Function |
|---|---|
| Left-click | Enable/disable portal |
| Right-click | Display portal information |

## Requirements

- Java 25
- Paper 26.3
- Maven

## Build

\`\`\`bash
mvn clean package
\`\`\`

Output:

\`target/ELPortals-${VERSION}.jar\`

## Project Structure

\`\`\`text
src/main/java/de/elportals/
├── ELPortals.java
├── Portal.java
├── PortalCommand.java
├── PortalManager.java
├── PortalMenu.java
└── PortalStore.java
\`\`\`

## Developer

Catweasel
EOF

    echo "[OK] README.md erstellt."
else
    echo "[INFO] README.md bereits vorhanden."
fi

# CHANGELOG erstellen, falls nicht vorhanden

if [[ ! -f CHANGELOG.md ]]; then

cat > CHANGELOG.md <<EOF
# Changelog

## [${VERSION}] - 2026-12-31

### Added
- GUI-based portal management.
- Left-click portal status control.
- Right-click portal information.
- Automatic GUI refresh.

### Fixed
- Adventure Component GUI title comparison.

### Build
- Java 25.
- Paper 26.3.
- Maven build successful.
EOF

    echo "[OK] CHANGELOG.md erstellt."
else
    echo "[INFO] CHANGELOG.md bereits vorhanden."
fi

# Git Ignore

if [[ ! -f .gitignore ]]; then
cat > .gitignore <<'EOF'
target/
.idea/
.vscode/
*.iml
*.log
EOF
fi

# Git initialisieren

if [[ ! -d .git ]]; then
    git init
fi

git branch -M main

# Remote prüfen

if git remote get-url origin >/dev/null 2>&1; then

    echo "[INFO] Bestehendes GitHub-Remote gefunden."

else

    echo "[INFO] Erstelle GitHub Repository..."

    gh repo create "$REPO" \
        "$VISIBILITY_FLAG" \
        --description "$DESCRIPTION" \
        --source=. \
        --remote=origin

fi

# Sourcecode hinzufügen

git add -A

echo
echo "[INFO] Git-Status:"
git status --short

echo
read -rp "Sourcecode jetzt hochladen? (ja/nein): " CONFIRM

if [[ "$CONFIRM" != "ja" ]]; then
    echo "[INFO] Abgebrochen."
    exit 0
fi

# Commit

if ! git diff --cached --quiet; then
    git commit -m "Release ELPortals ${VERSION}"
else
    echo "[INFO] Keine neuen Git-Änderungen."
fi

# Upload

git push -u origin main

echo
echo "[OK] Sourcecode hochgeladen."

# Release erstellen

if gh release view "$TAG" >/dev/null 2>&1; then

    echo "[INFO] Release $TAG existiert bereits."

else

    gh release create "$TAG" "$JAR" \
        --title "ELPortals ${VERSION}" \
        --notes-file CHANGELOG.md

    echo "[OK] GitHub Release erstellt."
fi

echo
echo "=========================================="
echo "       VERÖFFENTLICHUNG ERFOLGREICH"
echo "=========================================="
echo
echo "Plugin: ELPortals"
echo "Version: $VERSION"
echo "Repository: $REPO"
echo "JAR: $JAR"
echo
echo "GitHub:"
gh repo view --web
echo