#!/usr/bin/env bash
set -eu
cd -- "$(dirname -- "$0")"
mkdir -p build/backend
#build the front end
make -C frontend/phase2
#build the back end
javac -d build/backend backend/src/main/java/*.java
