#!/bin/bash
set -eu
: "${CP:?Set CP to the NeoForge patched client, universal, mapped client and dependent JARs}"
mkdir -p build
classes=$(mktemp -d build/classes.XXXXXX)
extra=()
if [[ -z "${DH_API:-}" && -n "${CREATE:-}" ]]; then
    dh=("$(dirname "$CREATE")"/DistantHorizons-*.jar)
    if [[ -f "${dh[0]}" ]]; then DH_API="${dh[0]}"; fi
fi
if [[ -n "${DH_API:-}" ]]; then
    CP="$CP:$DH_API"
    extra+=(optional/horizons/OceanHorizons.java)
fi
javac -proc:none --release 21 -cp "$CP:${TERRA_API:?Set TERRA_API to the compile-only Terra Profunda 7.1.1 jar}" -d "$classes" src/bellwake/*.java src/bellwake/mixin/*.java src/bellwake/internal/terracore/*.java "${extra[@]}"
jar --create --file build/create-bellwake-1.21.1-13.16.Beta.1.jar -C "$classes" . -C res .
