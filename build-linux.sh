#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

if ! command -v javac >/dev/null 2>&1; then
  echo "Error: JDK (javac) not found. Install OpenJDK 17 or 21 first:"
  echo "  Ubuntu/Debian: sudo apt update && sudo apt install -y openjdk-21-jdk fakeroot binutils"
  exit 1
fi

echo "[1/4] Compiling SupplyTracker.java..."
rm -rf build dist
mkdir -p build/classes build/input dist
javac -encoding UTF-8 -d build/classes SupplyTracker.java

echo "[2/4] Creating executable MedX.jar..."
jar --create --file build/input/MedX.jar --main-class SupplyTracker -C build/classes .
cp build/input/MedX.jar dist/MedX.jar

if command -v jpackage >/dev/null 2>&1; then
  echo "[3/4] Building portable Linux app bundle (bundled Java runtime)..."
  jpackage \
    --type app-image \
    --input build/input \
    --dest dist \
    --name MedX \
    --main-jar MedX.jar \
    --main-class SupplyTracker \
    --app-version 1.0.0 \
    --vendor "Team Control Alt Delete" \
    --icon assets/medx.png \
    --add-modules java.desktop
  tar -czf dist/MedX-Linux-Portable.tar.gz -C dist MedX

  if command -v dpkg-deb >/dev/null 2>&1 && command -v fakeroot >/dev/null 2>&1; then
    echo "[4/4] Building Debian/Ubuntu .deb installer..."
    jpackage \
      --type deb \
      --input build/input \
      --dest dist \
      --name medx \
      --main-jar MedX.jar \
      --main-class SupplyTracker \
      --app-version 1.0.0 \
      --vendor "Team Control Alt Delete" \
      --description "MedX - Medical Supply Expiration Tracker" \
      --icon assets/medx.png \
      --linux-shortcut \
      --linux-menu-group "Utility" \
      --add-modules java.desktop
  else
    echo "[4/4] Skipping .deb build (dpkg-deb/fakeroot not installed). Portable bundle and JAR are ready."
  fi
else
  echo "jpackage not found; built dist/MedX.jar only."
fi

echo ""
echo "Build complete! Output files in dist/:"
ls -lh dist/
