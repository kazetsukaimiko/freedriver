#!/bin/bash
# Compiles each fixture tree into its own target/classes directory so a test can
# name that directory as a module output. Later trees may depend on earlier ones.
set -euo pipefail

cpfile=$1
dest=$2
root=$3
classpath=$(cat "$cpfile")

compile() {
    local name=$1
    shift
    local out="$dest/fixture-$name/target/classes"
    local src="$root/$name/java"
    local extras=""
    local extra
    for extra in "$@"; do
        extras="$extras:$extra"
    done
    mkdir -p "$out"
    local list
    list=$(mktemp)
    find "$src" -name '*.java' > "$list"
    javac --release 23 -encoding UTF-8 -cp "$classpath$extras" -d "$out" "@$list"
    rm -f "$list"
}

compile api
compile remote
compile norole
compile utility
compile mix
compile layer
compile roles
compile splita
compile splitb
compile impl "$dest/fixture-api/target/classes"
compile service "$dest/fixture-api/target/classes" "$dest/fixture-remote/target/classes" \
    "$dest/fixture-utility/target/classes"
compile apiedge "$dest/fixture-impl/target/classes"

# The jar cases judge these classes from a jar, not from their target/classes directory.
jar --create --file "$dest/fixture-api.jar" -C "$dest/fixture-api/target/classes" .
jar --create --file "$dest/fixture-utility.jar" -C "$dest/fixture-utility/target/classes" .
