#!/bin/bash
# Uses an isolated server. Set OCEAN_TEST_PRESET and OCEAN_DESCENT_JAR to test a deep world.
set -eu
out=$(mktemp -d "${OCEAN_TEST_DIR:-check}/ocean.XXXXXXXX")
echo "Ocean probe directory $out"
mkdir -p "$out"/{mods,config,probe,launch}
cp -r check/launch/META-INF "$out/launch/"
cp -r check/probe/META-INF "$out/probe/"
ln -s "$S" "$out/libraries"
cp "$CREATE" "${1:-build/bellwake-1.21.1-1.5.4.jar}" "$out/mods/"
if [ -n "${OCEAN_DESCENT_JAR:-}" ]; then cp "$OCEAN_DESCENT_JAR" "$out/mods/"; fi
echo 'versionCheck = false' > "$out/config/fml.toml"
sed -e 's/--launchTarget forgeserver/--launchTarget belltest/' -e 's/-DlegacyClassPath=/-DlegacyClassPath=launch.jar:/' "$S/$(dirname "$N")/unix_args.txt" > "$out/runargs"
javac --release 21 -proc:none -cp "$CP" -d "$out/launch" check/Launch.java
javac --release 21 -proc:none -cp "$CP:$out/mods/*" -d "$out/probe" check/Check.java check/OceanCheck.java
cd "$out"
jar --create --file launch.jar -C launch .
jar --create --file mods/check.jar -C probe .
"${JAVA21:-java}" -XX:ActiveProcessorCount=5 -Xmx${OCEAN_TEST_HEAP:-2G} -Dbelltest.ocean=true -Dbelltest.preset="${OCEAN_TEST_PRESET:-minecraft:normal}" -Dbelltest.seed="${OCEAN_TEST_SEED:-0}" @runargs > registration.log 2>&1 || { tail -n 50 registration.log; exit 1; }
grep '^PASS\|^OCEAN TESTS PASSED' registration.log
grep -q '^OCEAN TESTS PASSED' registration.log
