#!/bin/bash
# Run the pure-logic unit tests on the desktop JVM.
# Only classes free of Android/org.json dependencies are compiled, so this
# needs no emulator and finishes in about a second.
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
cd "$HERE"
rm -rf build/test-classes
mkdir -p build/test-classes
javac -nowarn -d build/test-classes \
      src/com/nightclub/offline/Taxonomy.java \
      src/com/nightclub/offline/BoardFormat.java \
      src/com/nightclub/offline/ChangeRow.java \
      src/com/nightclub/offline/Names.java \
      src/com/nightclub/offline/Layout.java \
      src/com/nightclub/offline/DriveStarData.java \
      tests/com/nightclub/offline/Tests.java
java -cp build/test-classes com.nightclub.offline.Tests
