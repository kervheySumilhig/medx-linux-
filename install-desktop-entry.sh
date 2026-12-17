#!/usr/bin/env bash
set -euo pipefail

APP_DIR="$(cd "$(dirname "$0")" && pwd)"
ICON_DIR="$HOME/.local/share/icons/hicolor/256x256/apps"
DESKTOP_DIR="$HOME/.local/share/applications"

mkdir -p "$ICON_DIR" "$DESKTOP_DIR"
cp "$APP_DIR/assets/medx.png" "$ICON_DIR/medx.png"

cat > "$DESKTOP_DIR/medx.desktop" <<EOF
[Desktop Entry]
Type=Application
Name=MedX
Comment=Medical Supply Expiration Tracker
Exec="$APP_DIR/run-linux.sh"
Icon=medx
Terminal=false
Categories=Utility;Office;
StartupWMClass=SupplyTracker
EOF

chmod +x "$APP_DIR/run-linux.sh" "$DESKTOP_DIR/medx.desktop"
echo "Installed MedX to your Linux Applications menu!"
