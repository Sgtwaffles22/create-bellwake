#!/bin/bash
set -eu
: "${CP:?Set CP to the NeoForge patched client, universal, mapped client and dependent JARs}"
mkdir -p build
classes=$(mktemp -d build/classes.XXXXXX)
javac -proc:none --release 21 -cp "$CP" -d "$classes" src/bellwake/*.java src/bellwake/mixin/*.java
jar --create --file build/create-bellwake-1.21.1-1.7.0-alpha.10.jar -C "$classes" . -C res .
