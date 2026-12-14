#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p bin
javac --release 17 -encoding UTF-8 -d bin src/*.java demo/MapPreview.java
exec java -cp bin MapPreview
