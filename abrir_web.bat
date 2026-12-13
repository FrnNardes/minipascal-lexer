@echo off
title MiniPascal Lexer Web Studio
echo ========================================================
echo   Iniciando MiniPascal Lexer Web Studio...
echo ========================================================
cd /d "%~dp0web"
if not exist "node_modules" (
    echo Instalando dependencias do projeto web...
    call npm install
)
echo Abrindo em http://localhost:5173 ...
npm run dev
if errorlevel 1 (
    echo.
    echo Ocorreu um erro ao iniciar o servidor web.
    pause
)
