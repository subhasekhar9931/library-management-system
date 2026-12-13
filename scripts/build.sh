#!/usr/bin/env bash
# Compiles main + test sources into ./out using only a JDK (17+).
set -euo pipefail
cd "$(dirname "$0")/.."
rm -rf out && mkdir -p out
javac -Xlint:all -d out $(find src/main src/test -name '*.java')
cp -r src/main/resources/* out/
echo "Build OK -> out/"
