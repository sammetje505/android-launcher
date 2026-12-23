#!/bin/bash
# Gradle wrapper script
GRADLE_DIST_DIR="${HOME}/.gradle/wrapper/dists/gradle-8.6-bin"
GRADLE_HOME="${GRADLE_DIST_DIR}/gradle-8.6"
if [ ! -d "$GRADLE_HOME" ]; then
    echo "Gradle not found. Downloading..."
    mkdir -p "$GRADLE_DIST_DIR"
    cd "$GRADLE_DIST_DIR"
    curl -L -o gradle-8.6-bin.zip https://services.gradle.org/distributions/gradle-8.6-bin.zip
    unzip -q gradle-8.6-bin.zip
fi
if [ ! -f "$GRADLE_HOME/bin/gradle" ]; then
    echo "Failed to find Gradle at $GRADLE_HOME"
    ls -la "$GRADLE_DIST_DIR"
    exit 1
fi
export GRADLE_HOME
exec "$GRADLE_HOME/bin/gradle" "$@"