#!/bin/sh
set -eu
cd "$(dirname "$0")"
./build.sh
runtime=java
[ -z "${JAVA_HOME:-}" ] || runtime="$JAVA_HOME/bin/java"
exec "$runtime" -cp build/classes com.airtribe.meditrack.Main "$@"
