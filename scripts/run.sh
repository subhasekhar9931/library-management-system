#!/usr/bin/env bash
# Builds and runs the demo (com.library.Main). Logs are also written to logs/library.log.
set -euo pipefail
cd "$(dirname "$0")/.."
./scripts/build.sh >/dev/null
java -cp out com.library.Main
