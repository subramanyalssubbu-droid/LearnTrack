#!/bin/sh
set -eu
log=$(mktemp)
trap 'rm -f "$log"' EXIT
actual=$(java -Duser.language=en -cp out library.Main 2>"$log" <<'INPUT'
add|A|Dune|Frank Herbert|1965|2
add|A|Dune|Frank Herbert|1965|2
title|UNE
author|frank
isbn|A
register|1|Ana
register|2|Ben
register|3|Cal
rename|1|Anu
checkout|4|A
checkout|1|A
checkout|1|A
checkout|2|A
checkout|3|A
remove|A
edit|A|New|Author|2000|1
return|3|A
isbn|A
return|1|A
return|1|A
isbn|A
checkout|3|A
return|3|A
return|2|A
edit|A|New|Author|2000|1
isbn|A
remove|A
isbn|A
history|1
add|B|Title|Name|PrivateNumber|1
add|B|Title|Name|2000|0
register|PrivateId|PrivateName
register|PrivateId|PrivateName
PrivateCommand
checkout|PrivateId
quit
INPUT
)
expect() {
    count=$(printf '%s\n' "$actual" | grep -Fc "$2" || true)
    if [ "$count" != "$1" ]; then
        printf '%s\nExpected %s occurrences of %s, got %s\n' "$actual" "$1" "$2" "$count"
        exit 1
    fi
}
expect 3 'available=2, borrowed=0'
expect 1 'available=0, borrowed=2'
expect 1 'available=1, borrowed=1'
expect 1 'title=New, author=Author, year=2000], available=1, borrowed=0'
expect 1 'No matches'
expect 1 'Patron[id=1, name=Anu]'
expect 1 'Returned '
expect 1 '| Book[isbn=A, title=Dune'
expect 1 'ISBN already exists'
expect 1 'Unknown patron'
expect 1 'Already borrowed'
expect 1 'No copies available'
expect 2 'Copies still on loan'
expect 2 'No matching active loan'
expect 1 'Enter whole numbers'
expect 1 'Copies must be positive'
expect 13 'Error:'
actual=$(cat "$log")
expect 12 "WARNING: Command rejected"
expect 1 "WARNING: Malformed numeric field"
expect 3 "INFO: Checkout completed"
expect 3 "INFO: Return completed"
expect 0 "Private"
expect 0 "Anu"
expect 0 "|"
echo "Console tests passed"
