#!/usr/bin/env bash
# Builds and tests one topic. Builders on this laptop take turns (tools/turn.py).
#   tools/topic.sh t02                 compile and run all its tests, pictures go to topics/t02/build/shots
#   tools/topic.sh t02 '*MyTest*'      only matching tests (only * works: no [ab] and no lists)
#   tools/topic.sh t02 compile         only check that it compiles (fast)
export JAVA_HOME=${JAVA_HOME:-/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home}
exec python3 "$(dirname "$0")/turn.py" "$@"
