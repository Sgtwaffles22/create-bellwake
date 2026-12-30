set -eu
mkdir -p check/mods check/config
if [ ! -e check/libraries ]; then ln -s "$S" check/libraries; fi
cp "$CREATE" check/mods/
echo 'versionCheck = false' > check/config/fml.toml
sed -e 's/--launchTarget forgeserver/--launchTarget belltest/' -e 's/-DlegacyClassPath=/-DlegacyClassPath=launch.jar:/' "$S/$(dirname "$N")/unix_args.txt" > check/runargs
cp build/*.jar check/mods
cd check
javac --release 21 -proc:none -cp "$CP" -d launch Launch.java
javac --release 21 -proc:none -cp "$CP:mods/*" -d probe Check.java
jar --create --file launch.jar -C launch .
jar --create --file mods/check.jar -C probe .
"${JAVA21:-java}" -Xmx1400m @runargs > registration.log 2>&1

grep 'SUIT TESTS PASSED' registration.log
