#!/bin/bash
# Builds xdm-core and the Mux harness, then runs check.py over the corpus made by gen.sh.
#   ./check.sh [variant ...]
#   ISDM_CORPUS_DIR  corpus (default: $TMPDIR/xdm-transmux-corpus)
#   ISDM_CHECK_OUT   results (default: $TMPDIR/xdm-transmux-check)
#   ISDM_JAVA        java from JDK 25 (default: java on PATH)
set -e
S=$(cd "$(dirname "$0")" && pwd)
ROOT=$(cd "$S/../.." && pwd)
export ISDM_CORPUS_DIR=${ISDM_CORPUS_DIR:-${TMPDIR:-/tmp}/xdm-transmux-corpus}
export ISDM_CHECK_OUT=${ISDM_CHECK_OUT:-${TMPDIR:-/tmp}/xdm-transmux-check}
JAVA=${ISDM_JAVA:-java}
export ISDM_JAVA=$JAVA
[ -d "$ISDM_CORPUS_DIR" ] || { echo "no corpus in $ISDM_CORPUS_DIR: run gen.sh first" >&2; exit 2; }

mkdir -p "$ISDM_CHECK_OUT/harness"
(cd "$ROOT" && mvn -q -pl xdm-core -am compile && \
  mvn -q -pl xdm-core dependency:build-classpath -Dmdep.outputFile="$ISDM_CHECK_OUT/deps.txt")
CP="$ROOT/xdm-core/target/classes:$(cat "$ISDM_CHECK_OUT/deps.txt")"
"$(dirname "$JAVA")/javac" -cp "$CP" -d "$ISDM_CHECK_OUT/harness" "$S/Mux.java" 2>/dev/null || \
  javac -cp "$CP" -d "$ISDM_CHECK_OUT/harness" "$S/Mux.java"
export ISDM_CHECK_CP="$ISDM_CHECK_OUT/harness:$CP"
python3 -I "$S/check.py" "$@"
