#!/usr/bin/env bash
# Использование: tools/apitest/run.sh <путь к Lumi-MOT.jar> <true|false parallel>
set -e
JAR=$(realpath "$1"); PAR=${2:-false}
HERE=$(cd "$(dirname "$0")" && pwd); W=$(mktemp -d)
mkdir -p "$W/b" "$W/plugins" && javac -proc:none -cp "$JAR" -d "$W/b" "$HERE"/apitest/ApiTestPlugin.java
cp "$HERE/plugin.yml" "$W/b/" && (cd "$W/b" && jar cf "$W/plugins/LumiApiTest.jar" .)
cd "$W" && cp "$JAR" server.jar
java -jar server.jar < /dev/null > /dev/null 2>&1 & PID=$!; sleep 12; kill $PID 2>/dev/null; wait $PID 2>/dev/null || true
sed -i "s/parallel-level-ticking: .*/parallel-level-ticking: $PAR/" settings.yml
timeout 200 java -jar server.jar < /dev/null 2>&1 | sed 's/\x1b\[[0-9;]*m//g' | grep -E "APITEST|Exception|ERROR|at (cn.nukkit|apitest)" | head -150 || true
