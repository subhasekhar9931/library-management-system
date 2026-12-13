#!/usr/bin/env bash
# Builds and runs the test suite. Exit code is non-zero if any test fails.
set -euo pipefail
cd "$(dirname "$0")/.."
./scripts/build.sh >/dev/null
# Use the quiet logging config for tests (WARNING and above only) to keep output readable.
java -Djava.util.logging.config.file=/dev/null -cp out com.library.LibraryTests 2>/dev/null
