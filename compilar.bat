@echo off
REM Compila o projeto (requer JDK 11+ no PATH) e gera MiniPascalLexer.jar
if not exist bin mkdir bin
javac -encoding UTF-8 -d bin src\minipascal\*.java src\minipascal\parser\*.java src\minipascal\semantic\*.java
if errorlevel 1 exit /b 1
jar cfe MiniPascalLexer.jar minipascal.Main -C bin .
echo Pronto: MiniPascalLexer.jar
