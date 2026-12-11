#!/bin/sh
# Minimal POSIX Maven Wrapper script (only-script style) for Lane Zero.
# Downloads and caches the Maven distribution configured in .mvn/wrapper/maven-wrapper.properties.

set -eu

BASE_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
PROPS_FILE="$BASE_DIR/.mvn/wrapper/maven-wrapper.properties"

if [ ! -f "$PROPS_FILE" ]; then
  echo "Missing $PROPS_FILE" >&2
  exit 1
fi

DIST_URL="$(grep '^distributionUrl=' "$PROPS_FILE" | head -n 1 | cut -d'=' -f2- | tr -d '\r')"
if [ -z "$DIST_URL" ]; then
  echo "distributionUrl not set in $PROPS_FILE" >&2
  exit 1
fi

ARCHIVE_NAME="$(basename "$DIST_URL")"
DIST_NAME="${ARCHIVE_NAME%-bin.zip}"
WRAPPER_HOME="${MAVEN_USER_HOME:-$HOME/.m2}/wrapper/dists/$DIST_NAME"
MVN_BIN="$WRAPPER_HOME/$DIST_NAME/bin/mvn"

if [ ! -x "$MVN_BIN" ]; then
  mkdir -p "$WRAPPER_HOME"
  TMP_ZIP="$WRAPPER_HOME/$ARCHIVE_NAME.part"
  echo "Downloading $DIST_URL ..."
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL "$DIST_URL" -o "$TMP_ZIP"
  elif command -v wget >/dev/null 2>&1; then
    wget -q "$DIST_URL" -O "$TMP_ZIP"
  else
    echo "Neither curl nor wget is available to download Maven." >&2
    exit 1
  fi
  unzip -q -o "$TMP_ZIP" -d "$WRAPPER_HOME"
  rm -f "$TMP_ZIP"
  chmod +x "$MVN_BIN"
fi

exec "$MVN_BIN" "$@"
