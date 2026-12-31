#!/usr/bin/env bash
# Works out better starting numbers from shared learning logs: tools/train.sh <folder or files>
# Writes app/src/main/assets/params.json only when they predict unseen answers better than today's numbers.
set -euo pipefail
cd "$(dirname "$0")/.."; [ $# -gt 0 ] || { sed -n 2,3p "$0"; exit 2; }
export JAVA_HOME=${JAVA_HOME:-/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home}
files=(); for f in "$@"; do files+=("$(cd "$(dirname "$f")" && pwd)/$(basename "$f")"); done
./gradlew -q :core:jar
cp=$(find ~/.gradle/caches/modules-2 -name 'kotlin-stdlib-2.5.0.jar' | head -1)
"$JAVA_HOME/bin/java" -cp "core/build/libs/core.jar:$cp" org.navgurukul.geometry.core.fleet.TrainKt "$PWD/app/src/main/assets/params.json" "${files[@]}"
