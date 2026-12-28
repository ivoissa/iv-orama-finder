#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build/classes build/test-classes
find src/main/java -name '*.java' > build/main-sources.txt
find src/test/java -name '*.java' > build/test-sources.txt
javac --release 17 -encoding UTF-8 -d build/classes @build/main-sources.txt
cp -R src/main/resources/. build/classes/
javac --release 17 -encoding UTF-8 -cp build/classes -d build/test-classes @build/test-sources.txt
java -cp build/classes:build/test-classes fr.ivorama.finder.core.CoreChecks
java -cp build/classes:build/test-classes fr.ivorama.finder.desktop.DesktopChecks
jar --create --file build/finder-desktop.jar --main-class fr.ivorama.finder.desktop.FinderDesktop -C build/classes .
