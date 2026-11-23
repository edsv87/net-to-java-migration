#!/usr/bin/env bash
# Runs crap4java on the Java project (java/).
#   scripts/crap.sh                 all production files under java/src/main/java
#   scripts/crap.sh --changed       uncommitted and untracked production files under java/src/main/java
#   scripts/crap.sh <path> ...      the given files or directories (relative to java/)
# Only production code is analysed: JaCoCo does not measure test classes, so their methods would
# always show N/A.
# Build the tool first with scripts/setup-crap4java.sh. Exit code 2 means a method is above the threshold.
#
# Why this wrapper exists:
# - crap4java's own --changed reads `git status --porcelain`, whose paths are relative to the git
#   root, so with the project in java/ it finds nothing and silently passes. This script builds the
#   file list itself and passes it as arguments.
# - crap4java starts `mvn` through Java's process API. On Windows the Maven launcher is mvn.cmd,
#   which that API cannot start, so on Windows the tool runs in a Linux container with Maven and
#   JDK 21. Elsewhere it runs natively and needs `mvn` on the PATH.
# - crap4java adds its own JaCoCo agent (0.8.12) to the test run. The project's pom already binds a
#   JaCoCo agent, and two agents crash the test JVM, so the project agent is switched off for this
#   run with -Dcrap.run=true (passed through MAVEN_ARGS, because the tool builds its own mvn command).
# - Methods without coverage data are reported as N/A and do not fail the tool. N/A is not a pass,
#   so this script prints a warning when it sees any (the exit code is unchanged).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROJECT="java"
JAR_REL="tools/crap4java/target/crap4java-0.1.0-SNAPSHOT.jar"
IMAGE="maven:3.9.16-eclipse-temurin-21"
CACHE_VOLUME="aitoolkit-crap4java-m2"

if [ ! -f "$ROOT/$JAR_REL" ]; then
  echo "error: crap4java is not built; run scripts/setup-crap4java.sh first" >&2
  exit 1
fi

args=("$@")
if [ "${1:-}" = "--changed" ]; then
  args=()
  while IFS= read -r line; do
    status="${line:0:2}"
    path="${line:3}"
    path="${path##* -> }"
    case "$status" in *D*) continue ;; esac
    case "$path" in
      "$PROJECT"/src/main/java/*.java) args+=("${path#"$PROJECT"/}") ;;
    esac
  done < <(git -C "$ROOT" status --porcelain --untracked-files=all -- "$PROJECT/src/main/java")
  if [ "${#args[@]}" -eq 0 ]; then
    echo "No changed production Java files under $PROJECT/src/main/java."
    exit 0
  fi
  echo "Changed Java files: ${args[*]}"
elif [ "$#" -eq 0 ]; then
  while IFS= read -r file; do
    args+=("${file#"$ROOT/$PROJECT/"}")
  done < <(find "$ROOT/$PROJECT/src/main/java" -name '*.java' 2>/dev/null | sort)
  if [ "${#args[@]}" -eq 0 ]; then
    echo "No production Java files under $PROJECT/src/main/java."
    exit 0
  fi
fi

run_tool() {
  case "$(uname -s)" in
    MINGW* | MSYS* | CYGWIN*)
      if ! command -v docker >/dev/null 2>&1; then
        echo "error: Docker is required to run crap4java on Windows" >&2
        return 1
      fi
      local root_win
      root_win="$(cd "$ROOT" && pwd -W)"
      MSYS_NO_PATHCONV=1 docker run --rm \
        -e "MAVEN_ARGS=-Dcrap.run=true" \
        -v "$root_win:/repo" -v "$CACHE_VOLUME:/root/.m2" -w "/repo/$PROJECT" \
        "$IMAGE" java -jar "/repo/$JAR_REL" ${args[@]+"${args[@]}"}
      ;;
    *)
      cd "$ROOT/$PROJECT"
      MAVEN_ARGS="${MAVEN_ARGS:+$MAVEN_ARGS }-Dcrap.run=true" java -jar "$ROOT/$JAR_REL" ${args[@]+"${args[@]}"}
      ;;
  esac
}

out="$(mktemp)"
trap 'rm -f "$out"' EXIT

set +e
run_tool 2>&1 | tee "$out"
status="${PIPESTATUS[0]}"
set -e

no_data="$(grep -cE '[[:space:]]N/A[[:space:]]+N/A[[:space:]]*$' "$out" || true)"
if [ "${no_data:-0}" -gt 0 ] || grep -q "Coverage will be N/A" "$out"; then
  echo "WARNING: some methods have no coverage data (N/A). N/A is not a pass: write unit tests (*Test) that run this code." >&2
fi
exit "$status"
