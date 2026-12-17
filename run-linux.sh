#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

if [ -x "./dist/MedX/bin/MedX" ]; then
  exec "./dist/MedX/bin/MedX"
fi

if [ ! -f "build/MedX.jar" ] || [ "SupplyTracker.java" -nt "build/MedX.jar" ]; then
  mkdir -p build/classes
  javac -encoding UTF-8 -d build/classes SupplyTracker.java
  jar --create --file build/MedX.jar --main-class SupplyTracker -C build/classes .
fi

exec java -jar build/MedX.jar
