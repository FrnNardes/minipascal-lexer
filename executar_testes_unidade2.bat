@echo off
chcp 65001 > nul
echo ========================================================
echo   BATERIA DE TESTES - II UNIDADE (SINTATICO E SEMANTICO)
echo ========================================================
echo.

echo [TESTE 1] Programa Completo com Procedimentos e Escopo (Esperado: OK)
java -Dfile.encoding=UTF-8 -jar MiniPascalLexer.jar "tests\teste_sint_1_correto_procedimentos.txt"
echo.

echo [TESTE 2] Precedencia de Operadores Aritmeticos e Logicos (Esperado: OK)
java -Dfile.encoding=UTF-8 -jar MiniPascalLexer.jar "tests\teste_sint_2_expressao_precedencia.txt"
echo.

echo [TESTE 3] Exemplo Piloto da Disciplina (Esperado: OK)
java -Dfile.encoding=UTF-8 -jar MiniPascalLexer.jar "tests\teste2_exemplo_piloto.txt"
echo.

echo [TESTE 4] Diagnostico de Erro Sintatico - Ponto e Virgula Faltando (Esperado: Erro Sintatico)
java -Dfile.encoding=UTF-8 -jar MiniPascalLexer.jar "tests\teste_sint_3_erro_sintatico_faltando_ponto_virgula.txt"
echo.

echo [TESTE 5] Diagnostico de Erro Semantico - Variavel Nao Declarada e Duplicada (Esperado: Erro Semantico)
java -Dfile.encoding=UTF-8 -jar MiniPascalLexer.jar "tests\teste_sint_4_erro_semantico_nao_declarada.txt"
echo.

echo [TESTE 6] Diagnostico de Erro Semantico - Tipos Incompativeis (Esperado: Erro Semantico)
java -Dfile.encoding=UTF-8 -jar MiniPascalLexer.jar "tests\teste_sint_5_erro_semantico_tipos_incompativeis.txt"
echo.

echo [TESTE 7] Diagnostico de Erro Semantico - Parametros e Passagem por Referencia (Esperado: Erro Semantico)
java -Dfile.encoding=UTF-8 -jar MiniPascalLexer.jar "tests\teste_sint_6_erro_procedimento_parametros.txt"
echo.

echo ========================================================
echo   FIM DOS TESTES
echo ========================================================
if /I not "%1"=="--no-pause" pause