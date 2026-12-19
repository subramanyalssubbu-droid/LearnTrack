#!/bin/sh
set -eu
cd "$(dirname "$0")"
compiler=javac
[ -z "${JAVA_HOME:-}" ] || compiler="$JAVA_HOME/bin/javac"
if ! command -v "$compiler" >/dev/null 2>&1; then
    echo "JDK 17+ required: set JAVA_HOME or add javac to PATH." >&2
    exit 1
fi
mkdir -p build/classes
find src/main/java -name '*.java' -print | sort > build/sources.txt
"$compiler" --release 17 -encoding UTF-8 -d build/classes @build/sources.txt
