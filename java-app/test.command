#!/bin/sh
# 성장 규칙과 집계 자동 검증 (화면 없이 실행)
set -eu
cd "$(dirname "$0")"
mkdir -p bin-test
javac --release 17 -encoding UTF-8 -d bin-test src/*.java test/*.java
java -Djava.awt.headless=true -cp bin-test RuleTest
java -Djava.awt.headless=true -cp bin-test ReviewClassifierTest
exec java -Djava.awt.headless=true -cp bin-test WalkSceneTest
