#!/usr/bin/env bash
# Builds the CRAP metric tool (crap4java) at a pinned commit into tools/crap4java.
# Requires git, a JDK and Maven (`mvn`) on the PATH. Safe to run again.
# crap4java itself runs `mvn` from the PATH when it measures a project.
set -euo pipefail

REPO_URL="https://github.com/unclebob/crap4java"
COMMIT="69b561209f130ece728f19b0001e90df5a117c3a"

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEST="$ROOT/tools/crap4java"
# Must match quality.crap.jar in migration/config.json
JAR="$DEST/target/crap4java-0.1.0-SNAPSHOT.jar"

for tool in git java mvn; do
  command -v "$tool" >/dev/null 2>&1 || {
    echo "error: $tool is required on the PATH" >&2
    exit 1
  }
done

if [ ! -d "$DEST/.git" ]; then
  mkdir -p "$ROOT/tools"
  git clone --quiet "$REPO_URL" "$DEST"
fi

current="$(git -C "$DEST" rev-parse HEAD)"
if [ "$current" != "$COMMIT" ]; then
  git -C "$DEST" fetch --quiet origin
  git -C "$DEST" checkout --quiet --detach "$COMMIT"
fi

if [ ! -f "$JAR" ] || [ "$current" != "$COMMIT" ]; then
  (cd "$DEST" && mvn -q -B -DskipTests package)
fi

if [ ! -f "$JAR" ]; then
  echo "error: $JAR was not produced" >&2
  exit 1
fi

echo "crap4java ready: $JAR (commit $COMMIT)"
