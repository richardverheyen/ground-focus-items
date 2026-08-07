#!/bin/bash
# Builds and launches RuneLite with the Ground Item Order plugin.
# Usage: bash run.sh [extra RuneLite args]
#
# --developer-mode's classpath scan only auto-discovers plugins inside RuneLite's own
# net.runelite.client.plugins package, so a third-party plugin like ours never gets
# picked up by launching net.runelite.client.RuneLite directly. Instead we launch through
# GroundOrderTest, which calls ExternalPluginManager.loadBuiltin(GroundOrderPlugin.class)
# before starting RuneLite -- that's the supported way to register an out-of-package
# plugin for local dev testing.

set -e

REPO_ROOT="$(cd "$(dirname "$0")" && pwd)"
JAVA_HOME_18="/Library/Java/JavaVirtualMachines/jdk-18.0.2.jdk/Contents/Home"
JAVA="$JAVA_HOME_18/bin/java"
MVN="/opt/homebrew/bin/mvn"
RUNELITE_DIR="$HOME/.runelite/repository2"
PLUGIN_JAR="$REPO_ROOT/target/ground-item-order-1.0-SNAPSHOT.jar"

# ── Build ──────────────────────────────────────────────────────────────────────
echo "==> Building Ground Item Order..."
JAVA_HOME="$JAVA_HOME_18" "$MVN" package -q -DskipTests -f "$REPO_ROOT/pom.xml"
echo "    Built: $PLUGIN_JAR ($(du -sh "$PLUGIN_JAR" | cut -f1))"

# ── Classpath ──────────────────────────────────────────────────────────────────
if [ ! -d "$RUNELITE_DIR" ] || [ -z "$(find "$RUNELITE_DIR" -maxdepth 1 -name 'client-*.jar' -print -quit)" ]; then
    echo "ERROR: RuneLite client jar not found in $RUNELITE_DIR. Launch RuneLite.app once first."
    exit 1
fi

# The repository2 cache can accumulate jars from multiple RuneLite versions (e.g. after
# an app update). Loading two versions of client-*.jar / runelite-api-*.jar on the same
# classpath at once causes class conflicts and crashes the client on startup, so we pin
# to the single newest version of each and only glob the rest.
LATEST_CLIENT_JAR=$(find "$RUNELITE_DIR" -maxdepth 1 -name 'client-*.jar' | sort -V | tail -1)
CLIENT_VERSION=$(basename "$LATEST_CLIENT_JAR" | sed -E 's/^client-(.*)\.jar$/\1/')
API_JAR="$RUNELITE_DIR/runelite-api-${CLIENT_VERSION}-runtime.jar"

if [ ! -f "$API_JAR" ]; then
    echo "ERROR: $API_JAR not found (client version $CLIENT_VERSION has no matching runelite-api jar)."
    exit 1
fi

OTHER_JARS=$(find "$RUNELITE_DIR" -name "*.jar" \
    ! -name "client-*.jar" \
    ! -name "runelite-api-*-runtime.jar" \
    | sort | tr '\n' ':')
CLASSPATH="${PLUGIN_JAR}:${REPO_ROOT}/target/test-classes:${LATEST_CLIENT_JAR}:${API_JAR}:${OTHER_JARS}"

echo "    Using client version: $CLIENT_VERSION"

# ── Launch ─────────────────────────────────────────────────────────────────────
echo "==> Launching RuneLite with Ground Item Order plugin..."
echo "    (Log in normally — the plugin will appear in the Plugin List)"
echo ""

exec "$JAVA" \
    -cp "$CLASSPATH" \
    -ea \
    -Xss4m \
    -Xmx512m \
    -XX:+UseG1GC \
    -XX:MaxGCPauseMillis=100 \
    --add-opens=java.desktop/com.apple.eawt=ALL-UNNAMED \
    --add-opens=java.desktop/sun.awt=ALL-UNNAMED \
    --add-opens=java.desktop/sun.java2d=ALL-UNNAMED \
    -Djava.awt.headless=false \
    com.groundorder.GroundOrderTest \
    --developer-mode \
    "$@"
