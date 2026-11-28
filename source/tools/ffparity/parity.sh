#!/bin/bash
# Builds isdm-core and the Mux harness (tools/transmux-corpus/Mux.java), then runs parity.py.
#   ./parity.sh [case ...]              cases made by cases.sh (or folders of your own)
#   ./parity.sh --corpus [variant ...]  the transmux corpus made by ../transmux-corpus/gen.sh
#   ISDM_PARITY_CASES, ISDM_PARITY_OUT, ISDM_CORPUS_DIR, ISDM_JAVA (JDK 25), ISDM_FFMPEG: see parity.py
set -e
S=$(cd "$(dirname "$0")" && pwd)
ROOT=$(cd "$S/../.." && pwd)
export ISDM_PARITY_OUT=${ISDM_PARITY_OUT:-${TMPDIR:-/tmp}/xdm-parity-out}
JAVA=${ISDM_JAVA:-java}
export ISDM_JAVA=$JAVA
mkdir -p "$ISDM_PARITY_OUT/harness"
(cd "$ROOT" && mvn -q -pl isdm-core -am compile && \
  mvn -q -pl isdm-core dependency:build-classpath -Dmdep.outputFile="$ISDM_PARITY_OUT/deps.txt")
CP="$ROOT/isdm-core/target/classes:$(cat "$ISDM_PARITY_OUT/deps.txt")"
"$(dirname "$JAVA")/javac" -cp "$CP" -d "$ISDM_PARITY_OUT/harness" "$ROOT/tools/transmux-corpus/Mux.java" 2>/dev/null || \
  javac -cp "$CP" -d "$ISDM_PARITY_OUT/harness" "$ROOT/tools/transmux-corpus/Mux.java"
export ISDM_CHECK_CP="$ISDM_PARITY_OUT/harness:$CP"
# The AVFoundation checker for --native (macOS only).
if [ "$(uname)" = Darwin ] && [ "$S/native/avf_check.swift" -nt "$ISDM_PARITY_OUT/avf_check" ]; then
  swiftc -O -o "$ISDM_PARITY_OUT/avf_check" "$S/native/avf_check.swift" 2>/dev/null
fi
python3 -I "$S/parity.py" "$@"
