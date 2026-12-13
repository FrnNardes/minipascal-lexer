@echo off
REM Roda os 6 arquivos de teste e grava as saidas em saidas\
if not exist saidas mkdir saidas
for %%f in (tests\*.txt) do java -jar MiniPascalLexer.jar "%%f" "saidas\%%~nf_saida.txt"
pause
