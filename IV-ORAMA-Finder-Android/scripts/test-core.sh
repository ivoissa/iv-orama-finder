#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
build="$(mktemp -d)"
trap 'rm -rf "$build"' EXIT
javac --release 17 -encoding UTF-8 -d "$build" app/src/main/java/fr/ivorama/finder/core/*.java app/src/test/java/fr/ivorama/finder/core/CoreChecks.java
java -cp "$build" fr.ivorama.finder.core.CoreChecks
