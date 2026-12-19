#!/usr/bin/env sh
# Minimal wrapper bootstrapper (downloads Gradle if needed)
set -e
APP_HOME=$(dirname "$(readlink -f "$0")")
GRADLE_VERSION="8.12"
DIST_URL="https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip"
CACHE="${GRADLE_USER_HOME:-$HOME/.gradle}/wrapper/dists/gradle-${GRADLE_VERSION}-bin/manual"
GRADLE_BIN="$CACHE/gradle-${GRADLE_VERSION}/bin/gradle"
if [ ! -x "$GRADLE_BIN" ]; then
  mkdir -p "$CACHE"
  ZIP="$CACHE/gradle-${GRADLE_VERSION}.zip"
  echo "Downloading Gradle ${GRADLE_VERSION}..."
  if command -v curl >/dev/null 2>&1; then
    curl -fL "$DIST_URL" -o "$ZIP"
  else
    wget -O "$ZIP" "$DIST_URL"
  fi
  unzip -q "$ZIP" -d "$CACHE"
  rm -f "$ZIP"
fi
exec "$GRADLE_BIN" -p "$APP_HOME" "$@"
