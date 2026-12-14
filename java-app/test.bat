@echo off
rem 성장 규칙과 집계 자동 검증 (화면 없이 실행)
cd /d "%~dp0"
chcp 65001 > nul
if not exist bin-test mkdir bin-test
javac --release 17 -encoding UTF-8 -d bin-test src\*.java test\*.java || goto :fail
java -Djava.awt.headless=true -Dfile.encoding=UTF-8 -cp bin-test RuleTest || goto :fail
java -Djava.awt.headless=true -Dfile.encoding=UTF-8 -cp bin-test ReviewClassifierTest || goto :fail
java -Djava.awt.headless=true -Dfile.encoding=UTF-8 -cp bin-test WalkSceneTest || goto :fail
pause
exit /b
:fail
pause
