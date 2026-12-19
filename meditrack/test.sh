#!/bin/sh
set -eu
cd "$(dirname "$0")"
./build.sh
runtime=java
[ -z "${JAVA_HOME:-}" ] || runtime="$JAVA_HOME/bin/java"
"$runtime" -cp build/classes com.airtribe.meditrack.test.TestRunner
tmp=$(mktemp)
trap 'rm -f "$tmp"' 0
printf '%s\n' 1 4 3 4 4 A-001 2 5 0 | "$runtime" -cp build/classes com.airtribe.meditrack.Main --demo > "$tmp"
grep -q 'MediTrack' "$tmp"
grep -q 'Doctor' "$tmp"
grep -q 'CONFIRMED' "$tmp"
grep -q 'INR 400.00 + tax 72.00 = 472.00' "$tmp"
grep -q 'Appointments by doctor' "$tmp"
grep -q 'Goodbye' "$tmp"
echo 'CLI smoke test passed.'

# The non-demo app starts empty and exercises writes via the actual prompts.
# The fixed year 2093 is deliberately distant for this illustrative scenario.
printf '%s\n' 1 1 'Dr. Synth' NEUROLOGY 745.99 2 1 'Case Example' 26 000-555-0100 \
  3 1 P-001 D-001 '2093-03-01 12:00' 4 A-001 1 3 3 A-001 4 A-001 2 0 \
  | "$runtime" -cp build/classes com.airtribe.meditrack.Main > "$tmp"
grep -q 'Doctor D-001 | Dr. Synth' "$tmp"
grep -q 'Patient P-001 | Case Example' "$tmp"
grep -q 'INR 745.99 + tax 134.28 = 880.27' "$tmp"
grep -q 'A-001 is CANCELLED' "$tmp"
grep -q 'Only confirmed appointments can be billed' "$tmp"
echo 'CLI empty-start workflow passed.'
