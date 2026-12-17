#!/bin/bash

# Run a single SBML Test Suite case using the Maven runtime classpath.
(
    set -e

    ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)
    CLASSPATH_FILE="$ROOT/target/runtime-classpath.txt"

    if [ ! -f "$CLASSPATH_FILE" ]; then
        echo "Missing runtime classpath. Build SBSCL and generate the Maven classpath first." >&2
        exit 1
    fi

    java -cp "$ROOT/target/classes:$(cat "$CLASSPATH_FILE")" \
        org.testsuite.SBMLTestSuiteRunnerWrapper "$@"
)
