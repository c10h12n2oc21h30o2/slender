#!/usr/bin/env bash
# Compila el plugin, ejecuta los tests y genera build/Slender.jar.
# Uso: ./build.sh            (compila + tests + jar)
#      ./build.sh --no-tests (compila + jar)
# Con GEYSER_JAR=<ruta de un Geyser-Standalone.jar>, también build/Slender-Geyser.jar, la extensión para los de Bedrock.
set -euo pipefail
cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS || true
JAVA_HOME="${SLENDER_JDK:-/usr/lib/jvm/java-25-openjdk-amd64}"
JAVAC="$JAVA_HOME/bin/javac"; JAR="$JAVA_HOME/bin/jar"; JAVA="$JAVA_HOME/bin/java"
JUNIT="${JUNIT:-/usr/share/java/junit-platform-console-standalone.jar}"
CP="$(ls libs/*.jar | tr '\n' ':')"
rm -rf build && mkdir -p build/classes build/test-classes
find src/main/java -name '*.java' > build/sources.txt 2>/dev/null || true
if [ -s build/sources.txt ]; then
  "$JAVAC" --release 25 -encoding UTF-8 -nowarn -d build/classes -cp "$CP" @build/sources.txt
fi
if [ -d src/main/resources ]; then cp -r src/main/resources/. build/classes/; fi
"$JAVA" tools/paquete/Empaqueta.java . build/classes build/paquete
if [ "${1:-}" != "--no-tests" ] && [ -d src/test/java ]; then
  find src/test/java -name '*.java' > build/test-sources.txt
  "$JAVAC" --release 25 -encoding UTF-8 -nowarn -d build/test-classes -cp "build/classes:$CP:$JUNIT" @build/test-sources.txt
  "$JAVA" -jar "$JUNIT" --disable-banner --details=summary --fail-if-no-tests \
    --class-path "build/test-classes:build/classes:$CP" --scan-class-path build/test-classes
fi
"$JAR" --create --file build/Slender.jar -C build/classes .
echo "OK -> build/Slender.jar"
if [ -n "${GEYSER_JAR:-}" ]; then
  mkdir -p build/geyser
  "$JAVAC" --release 25 -encoding UTF-8 -nowarn -d build/geyser -cp "$GEYSER_JAR" \
    $(find geyser/src/main/java -name '*.java') src/main/java/dev/two/slender/logic/Mark.java
  version="$(sed -n "s/^version: *['\"]\{0,1\}\([0-9.]*\).*/\1/p" src/main/resources/plugin.yml)"
  sed "s/\${version}/$version/" geyser/src/main/resources/extension.yml > build/geyser/extension.yml
  cp build/paquete/Slender.mcpack build/geyser/
  "$JAR" --create --file build/Slender-Geyser.jar -C build/geyser .
  echo "OK -> build/Slender-Geyser.jar"
else
  echo "Sin GEYSER_JAR no se hace la extensión para Bedrock (build/Slender-Geyser.jar)."
fi
