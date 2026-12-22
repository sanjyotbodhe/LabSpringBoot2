#!/bin/sh
# Self-contained Maven Wrapper (only-script mode) for Apache Maven
set -e

BASE_DIR="$(cd "$(dirname "$0")" && pwd)"
WRAPPER_PROPS="$BASE_DIR/.mvn/wrapper/maven-wrapper.properties"

if [ ! -f "$WRAPPER_PROPS" ]; then
  echo "ERROR: Missing $WRAPPER_PROPS" >&2
  exit 1
fi

DISTRIBUTION_URL=$(grep '^distributionUrl=' "$WRAPPER_PROPS" | cut -d'=' -f2-)
MAVEN_ZIP_NAME=$(basename "$DISTRIBUTION_URL")
MAVEN_DIR_NAME=$(echo "$MAVEN_ZIP_NAME" | sed 's/-bin\.zip$//')

WRAPPER_HOME="${MAVEN_USER_HOME:-$HOME/.m2}/wrapper/dists/$MAVEN_DIR_NAME"
MVN_BIN="$WRAPPER_HOME/$MAVEN_DIR_NAME/bin/mvn"

# Auto-detect Temurin/OpenJDK on macOS if JAVA_HOME is not set and default java fails
if [ -z "$JAVA_HOME" ]; then
  if ! java -version >/dev/null 2>&1; then
    for candidate in /Library/Java/JavaVirtualMachines/*/Contents/Home; do
      if [ -x "$candidate/bin/java" ]; then
        export JAVA_HOME="$candidate"
        export PATH="$JAVA_HOME/bin:$PATH"
        break
      fi
    done
  fi
fi

if [ ! -x "$MVN_BIN" ]; then
  mkdir -p "$WRAPPER_HOME"
  TMP_ZIP="$WRAPPER_HOME/$MAVEN_ZIP_NAME"
  echo "Downloading $DISTRIBUTION_URL ..." >&2
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL "$DISTRIBUTION_URL" -o "$TMP_ZIP"
  elif command -v wget >/dev/null 2>&1; then
    wget -q "$DISTRIBUTION_URL" -O "$TMP_ZIP"
  else
    echo "ERROR: Neither curl nor wget is available to download Maven." >&2
    exit 1
  fi
  unzip -q -o "$TMP_ZIP" -d "$WRAPPER_HOME"
  rm -f "$TMP_ZIP"
  chmod +x "$MVN_BIN"
fi

exec "$MVN_BIN" "$@"
