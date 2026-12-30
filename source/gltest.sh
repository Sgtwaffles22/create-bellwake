set -eu
mkdir -p check/client
MCP="build/bellwake-1.21.1-1.5.5.jar:$(find "$L"/com/google/guava/guava -name 'guava-32*.jar' | head -1):$CP:$(find "$L" -name '*.jar' | paste -sd: -)"
inc=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")/include
gcc -fPIC -shared -I"$inc" -I"$inc/linux" egl.c -lEGL -o check/libpreview.so
javac --release 21 -proc:none -cp "$MCP:check/client" -d check/client ProjectorTest.java
EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1 "${JAVA21:-java}" -Djava.awt.headless=true -cp "check/client:$MCP" bellwake.ProjectorTest "$@"
