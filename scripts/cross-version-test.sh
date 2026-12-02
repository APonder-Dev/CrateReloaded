#!/usr/bin/env bash
# Runs the unit tests of a build family against the universal jar's classes, so the Java 8 universal build is
# tested on a newer server API than it was compiled against. Run `mvn -Puniversal install` first.
# Usage: cross-version-test.sh <family> <paper api version> [extra maven args]
#   e.g. cross-version-test.sh mc26 26.3.build.249-stable
set -euo pipefail
FAMILY=${1:?family}
API=${2:?paper api version}
shift 2
UNIVERSAL=$(ls -d bukkit/target/classes-universal-*)
# Compile the family's tests (and its classes, which are then replaced) against the newer API.
mvn -B -P"$FAMILY" -Dpaper.api.version="$API" "$@" -pl bukkit test-compile
CLASSES="bukkit/target/classes-$FAMILY-$API"
rm -rf "${CLASSES:?}"
cp -r "$UNIVERSAL" "$CLASSES"
mvn -B -P"$FAMILY" -Dpaper.api.version="$API" "$@" -pl bukkit surefire:test
