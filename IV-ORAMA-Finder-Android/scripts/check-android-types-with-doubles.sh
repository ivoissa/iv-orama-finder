#!/usr/bin/env bash
# Internal Java linkage only, NOT an Android SDK or APK build.
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
python3 scripts/qa/generate-api-doubles.py "$tmp/stubs"
find app/src/main/java "$tmp/stubs" -name '*.java' -print > "$tmp/sources.txt"
javac --release 17 -encoding UTF-8 -d "$tmp/classes" @"$tmp/sources.txt"
javac --release 17 -encoding UTF-8 -cp "$tmp/classes" -d "$tmp/classes" scripts/qa/HistoryStoreChecks.java
java -cp "$tmp/classes" fr.ivorama.finder.HistoryStoreChecks
echo "Java linkage and storage checks passed (API doubles, not an APK build)."
