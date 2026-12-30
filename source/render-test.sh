set -eu
mkdir -p check/client
MCP="build/bellwake-1.21.1-1.5.4.jar:$(find "$L"/com/google/guava/guava -name 'guava-32*.jar' | head -1):$CP:$(find "$L" -name '*.jar' | paste -sd: -)"
javac --release 21 -proc:none -cp "$MCP" -d check/client MeshTest.java HudTest.java AudioTest.java ParticleTest.java LampMeshTest.java
"${JAVA21:-java}" -Djava.awt.headless=true -cp "check/client:$MCP" bellwake.MeshTest
"${JAVA21:-java}" -Djava.awt.headless=true -cp "check/client:$MCP" bellwake.HudTest
"${JAVA21:-java}" -Djava.awt.headless=true -cp "check/client:$MCP" bellwake.AudioTest
"${JAVA21:-java}" -Djava.awt.headless=true -cp "check/client:$MCP" bellwake.ParticleTest
"${JAVA21:-java}" -Djava.awt.headless=true -cp "check/client:$MCP" bellwake.LampMeshTest
