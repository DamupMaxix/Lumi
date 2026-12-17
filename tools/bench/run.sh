#!/usr/bin/env bash
# Использование: tools/bench/run.sh <путь к Lumi-MOT.jar> <true|false parallel> [сущностей на мир]
set -e
JAR=$(realpath "$1"); PAR=${2:-false}; N=${3:-1500}
HERE=$(cd "$(dirname "$0")" && pwd); W=$(mktemp -d)
mkdir -p "$W/b" "$W/plugins" && javac -cp "$JAR" -d "$W/b" "$HERE"/bench/BenchPlugin.java
cp "$HERE/plugin.yml" "$W/b/" && (cd "$W/b" && jar cf "$W/plugins/LumiBench.jar" .)
cd "$W" && cp "$JAR" server.jar
java -jar server.jar < /dev/null > /dev/null 2>&1 & PID=$!; sleep 12; kill $PID 2>/dev/null; wait $PID 2>/dev/null || true
sed -i "s/parallel-level-ticking: .*/parallel-level-ticking: $PAR/" settings.yml
timeout 400 java -Dbench.entities=$N -Dbench.teleport=${TP:-false} -Dbench.mob=${MOB:-Zombie} -jar server.jar < /dev/null 2>&1 | sed 's/\x1b\[[0-9;]*m//g' | grep -E "BENCH|Exception|ERROR|at cn.nukkit" | head -40 || true
