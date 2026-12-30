# Source from the extracted source folder after defining L, S and CREATE.
: "${L:?Set L to the absolute client libraries directory}"
: "${S:?Set S to the absolute NeoForge server libraries directory}"
: "${CREATE:?Set CREATE to the absolute Create 6.0.10 jar path}"
N=net/neoforged/neoforge/21.1.269/neoforge-21.1.269
C=$(find "$L" -name 'client-1.21.1*srg.jar' | head -1)
mkdir -p deps
unzip -jo "$CREATE" 'META-INF/jarjar/*.jar' -d deps
CP="$L/$N-client.jar:$L/$N-universal.jar:$S/$N-server.jar:$C:$(find "$S" -name '*.jar' |paste -sd: -):$CREATE:$PWD/deps/*:$(find "$L/org/lwjgl" -name 'lwjgl-*-3.3.3.jar' -o -name 'lwjgl-3.3.3.jar' |paste -sd: -)"
export CP CREATE L S N C
