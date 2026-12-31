#!/usr/bin/env bash
# Runs a Gradle task while holding this laptop's one-build-at-a-time turn: tools/app.sh :app:testDebugUnitTest [more arguments]
set -uo pipefail
cd "$(dirname "$0")/.."; export JAVA_HOME=${JAVA_HOME:-/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home}
lock=build/one-at-a-time; mkdir -p build
until mkdir "$lock" 2>/dev/null; do p=$(cat "$lock/pid" 2>/dev/null || true); if [ -n "$p" ] && ! kill -0 "$p" 2>/dev/null; then rm -f "$lock/pid"; rmdir "$lock" 2>/dev/null; fi; sleep 1; done
echo $$ > "$lock/pid"; trap 'rm -f "$lock/pid"; rmdir "$lock" 2>/dev/null' EXIT
./gradlew "$@" > build/app.log 2>&1; ok=$?
grep -E "^e: |FAILED|AssertionError|went wrong|Caused by|SIM |SAY |tests completed|^\s+at org\.navgurukul" build/app.log | awk '!s[$0]++' | head -40
[ $ok = 0 ] && echo PASSED || echo "FAILED (full log: build/app.log)"; exit $ok
