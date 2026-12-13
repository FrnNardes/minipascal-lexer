@echo off
title MiniPascal Lexer (Desktop)
echo ========================================================
echo   Iniciando MiniPascal Lexer (Java Desktop)...
echo ========================================================
cd /d "%~dp0"
if not exist "MiniPascalLexer.jar" (
    echo Compilando projeto Java...
    call compilar.bat
)
start "" javaw -jar MiniPascalLexer.jar
if errorlevel 1 (
    java -jar MiniPascalLexer.jar
    pause
)
