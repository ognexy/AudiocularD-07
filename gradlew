#!/usr/bin/env sh
# Minimal Gradle bootstrap for environments where the Gradle Wrapper JAR is absent.
set -eu
GRADLE_VERSION="8.9"
GRADLE_USER_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}"
GRADLE_DIR="$GRADLE_USER_HOME/d07-bootstrap/gradle-$GRADLE_VERSION"
if [ ! -x "$GRADLE_DIR/bin/gradle" ]; then
  mkdir -p "$GRADLE_USER_HOME/d07-bootstrap"
  ZIP="$GRADLE_USER_HOME/d07-bootstrap/gradle-$GRADLE_VERSION-bin.zip"
  if ! command -v curl >/dev/null 2>&1; then
    echo "curl is required to download Gradle $GRADLE_VERSION." >&2
    exit 1
  fi
  curl -fL "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" -o "$ZIP"
  if ! command -v unzip >/dev/null 2>&1; then
    echo "unzip is required to extract Gradle." >&2
    exit 1
  fi
  unzip -q -o "$ZIP" -d "$GRADLE_USER_HOME/d07-bootstrap"
fi
exec "$GRADLE_DIR/bin/gradle" "$@"
