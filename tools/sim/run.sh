#!/usr/bin/env bash
# Compiles the game's engine with the simulator and plays <games> runs. Needs Gradle's Kotlin jars.
set -e
root=$(cd "$(dirname "$0")/../.." && pwd)
main=$root/app/src/main/java/com/dicedraft/flick
work=${SIM_WORK:-/tmp/ddf-sim}
rm -rf "$work/src" "$work/out"
mkdir -p "$work/src"
cp -r "$main/model" "$main/config" "$main/engine" "$root/tools/sim/Sim.kt" "$work/src/"
# A million seeds would fill the map cache, and its lock would stall the threads.
sed -i 's/synchronized(cache) { cache.getOrPut("$seed\/$zone") { build(seed, zone) } }/cache.get().getOrPut("$seed\/$zone") { if (cache.get().size > 8) cache.get().clear(); build(seed, zone) }/' "$work/src/engine/MapGen.kt"
sed -i 's/private val cache = .*/private val cache = ThreadLocal.withInitial { HashMap<String, List<List<MapNode>>>() }/' "$work/src/engine/MapGen.kt"
lib=${KOTLIN_LIB:-/opt/gradle/lib}
cp=$(ls "$lib"/*.jar | tr '\n' ':')
std=$(ls "$lib"/kotlin-stdlib-[0-9]*.jar | head -1)
java -cp "$cp" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -cp "$std" -d "$work/out" "$work/src"
java -XX:+UseParallelGC -Xmx3g -cp "$work/out:$std" SimKt "$@"
