# Compilador MiniPascal — I e II Unidades
## Analisador Léxico (AFD), Sintático SLR(1) e Semântico

**Disciplina:** Compiladores — UESB / DCET, 2026.2  
**Professor:** J. Carlos (jcarlos@uesb.edu.br)  
**Linguagens:** Java (Swing + CLI) e Web (React 19 + Vite + Tailwind CSS)  
**Técnica Sintática:** **SLR(1)** (*Simple LR* com lookahead de 1 token e critério FOLLOW)

---

## 1. Visão Geral e Instruções de Execução

O projeto foi construído para atender integralmente aos enunciados da **I Unidade (Léxico)** e da **II Unidade (Sintático SLR(1) e Semântico)**, permitindo execução imediata no Windows sem necessidade de configurações complexas.

### 1.1 Execução no Ambiente Java (Desktop / CLI)
Requisito: Java JRE 11 ou superior instalado.

| Modo | Comando / Ação | O que faz |
|---|---|---|
| **Interface Desktop (Swing)** | Duplo clique em `executar.bat` (ou `java -jar MiniPascalLexer.jar`) | Abre o estúdio desktop com editor, passos SLR(1), tabela semântica, AFD e saída "OK". |
| **Linha de Comando (Oficial)** | `java -jar MiniPascalLexer.jar <arquivo.txt>` | Processa o arquivo e imprime **`OK`** se válido, ou as mensagens com o tipo do erro e linha. |
| **Linha de Comando com Detalhes** | `java -jar MiniPascalLexer.jar <arquivo.txt> [saida.txt] --detalhes` | Gera o arquivo de tokens e emite relatório completo de compilação. |
| **Bateria de Testes Completa** | Duplo clique em `executar_testes_unidade2.bat` | Executa em lote os 7 programas de teste (sucessos e diagnósticos de erro). |
| **Recompilar Projeto Java** | Duplo clique em `compilar.bat` | Compila os fontes com `javac` e empacota o `MiniPascalLexer.jar`. |

### 1.2 Execução no Ambiente Web Studio
Requisito: Node.js instalado.
- Duplo clique em `abrir_web.bat` (executa `npm run dev` na porta `http://localhost:5173`).
- Permite carregar todos os exemplos de teste, visualizar o grafo AFD com animação em tempo real, explorar os passos da pilha SLR(1) e inspecionar a árvore de escopos.

---

## 2. A Gramática Formal Canônica (SLR(1))

A gramática fornecida no PDF da disciplina foi convertida dos metasímbolos EBNF (`[ ]`, `{ }*`, `{ || }+`) para produções canônicas de Gramática Livre de Contexto (GLC):

```mermaid
graph TD
    PROG["PROG (Programa Principal)"] --> BLOCO["BLOCO (Declarações + Corpo)"]
    BLOCO --> SECOES["SECOES_DECL (const, var, proc)"]
    BLOCO --> CORPO["CORPO (begin ... end)"]
    CORPO --> CMDS["LISTA_COMANDOS (:=, if, while, repeat, for, proc, bloco)"]
    CMDS --> EXPR["EXPR (Relacionais)"]
    EXPR --> SIEXPR["SIEXPR (+, -, or)"]
    SIEXPR --> TERMO["TERMO (*, /, div, mod, and)"]
    TERMO --> FATOR["FATOR (numero, ident, literal, (EXPR))"]
```

### Conjunto de Produções Canônicas:
0. `PROG' -> PROG` (Gramática aumentada)
1. `PROG -> program ident ; BLOCO .`
2. `BLOCO -> SECOES_DECL CORPO`
3. `SECOES_DECL -> DECL_CONST_BLOCO SECOES_DECL | DECL_VAR_BLOCO SECOES_DECL | DECL_PROC_BLOCO SECOES_DECL | ε`
4. `DECL_CONST_BLOCO -> const SECAO_CONSTS`
5. `SECAO_CONSTS -> ident = EXPR ; SECAO_CONSTS | ident := EXPR ; SECAO_CONSTS | ident = EXPR ; | ident := EXPR ;`
6. `DECL_VAR_BLOCO -> var SECAO_VARS`
7. `SECAO_VARS -> DEC_VAR ; SECAO_VARS | DEC_VAR ;`
8. `DEC_VAR -> LISTA_ID : TIPO`
9. `LISTA_ID -> ident , LISTA_ID | ident`
10. `TIPO -> integer | real | char | string | boolean`
11. `DECL_PROC_BLOCO -> procedure ident PALIST ; BLOCO ; | proc ident PALIST ; BLOCO ;`
12. `PALIST -> ( LISTA_PARAMS ) | ε`
13. `LISTA_PARAMS -> SECAO_PARAM ; LISTA_PARAMS | SECAO_PARAM`
14. `SECAO_PARAM -> var LISTA_ID : TIPO | LISTA_ID : TIPO`
15. `CORPO -> begin LISTA_COMANDOS end`
16. `LISTA_COMANDOS -> COMANDO ; LISTA_COMANDOS | COMANDO ; | COMANDO`
17. `COMANDO -> ident := EXPR`
18. `COMANDO -> ident ( LISTA_ARGS ) | ident`
19. `COMANDO -> if EXPR then COMANDO else COMANDO | if EXPR then COMANDO`
20. `COMANDO -> while EXPR do COMANDO`
21. `COMANDO -> repeat LISTA_COMANDOS until EXPR`
22. `COMANDO -> for ident := EXPR to EXPR do COMANDO | for ident = EXPR to EXPR do COMANDO`
23. `COMANDO -> for ident := EXPR downto EXPR do COMANDO | for ident = EXPR downto EXPR do COMANDO`
24. `COMANDO -> for ident := EXPR dowto EXPR do COMANDO | for ident = EXPR dowto EXPR do COMANDO`
25. `COMANDO -> begin LISTA_COMANDOS end`
26. `LISTA_ARGS -> EXPR , LISTA_ARGS | EXPR`
27. `EXPR -> SIEXPR OP_REL SIEXPR | SIEXPR`
28. `OP_REL -> = | <> | < | <= | > | >=`
29. `SIEXPR -> SIEXPR + TERMO | SIEXPR - TERMO | SIEXPR or TERMO | + TERMO | - TERMO | TERMO`
30. `TERMO -> TERMO * FATOR | TERMO / FATOR | TERMO div FATOR | TERMO mod FATOR | TERMO and FATOR | FATOR`
31. `FATOR -> not FATOR | numero | ident | string_literal | char_literal | ( EXPR )`

---

## 3. Arquitetura do Analisador Sintático SLR(1)

O módulo `minipascal.parser` implementa o motor SLR(1) clássico:
1. **Cálculo de `FIRST` e `FOLLOW`**:
   - `Gramatica.java` computa os conjuntos de primeiros e sequências até convergência de ponto fixo.
2. **Coleção Canônica LR(0)**:
   - Funções `CLOSURE(I)` e `GOTO(I, X)` gerando **161 estados canônicos**.
3. **Construção da Tabela SLR(1)**:
   - `ACTION[i, terminal]`: `Shift(j)` se `[A -> α . a β]` e `GOTO(i, a) = j`; `Reduce(p)` para todo `a ∈ FOLLOW(A)` quando `[A -> α .]`; e `Accept` em `$`.
   - `GOTO[i, naoTerminal]`: desvio de estados para não-terminais.
   - Resolução determinística do conflito shift/reduce no "dangling else" favorecendo o shift.
4. **Driver de Execução por Pilha (`ParserSLR.java`)**:
   - Pilha de estados inteiros e pilha de nós sintáticos (`NoSintatico`).
   - Constrói a árvore de derivação completa enquanto registra os passos `PassoExecucaoSLR`.

---

## 4. Arquitetura do Analisador Semântico

O módulo `minipascal.semantic` opera sobre a árvore sintática gerada pelo SLR(1):
1. **Escopos Hierárquicos (`Escopo.java` e `SimboloSemantico.java`)**:
   - Escopo Global (nível 0) e Escopos Locais de cada procedimento (nível 1, 2, ...).
   - Suporte a procedimentos embutidos: `read`, `write`, `writeln`.
2. **Checagem de Declarações**:
   - Identificador não declarado em expressões ou comandos (`ERRO SEMÂNTICO com linha`).
   - Redeclaração no mesmo escopo (`ERRO SEMÂNTICO com linha`).
3. **Checagem Estática de Tipos**:
   - Atribuição `:=`: compatibilidade entre a variável receptora e o tipo da expressão.
   - Expressões relacionais (`=`, `<>`, `<`, `<=`, `>`, `>=`): operandos de tipos compatíveis resultando em `boolean`.
   - Operadores lógicos (`and`, `or`, `not`): operandos obrigatoriamente `boolean`.
   - Operações aritméticas:
     - `div` e `mod`: ambos operandos devem ser `integer`.
     - `/`: divisão real com resultado sempre `real`.
     - `+`, `-`, `*`: operam sobre `integer` e `real` (com promoção para `real`).
     - `+` entre strings: concatenação válida.
   - Condições de `if`, `while` e `until`: devem ser expressões de tipo `boolean`.
   - Laço `for`: variável de controle e limites inicial/final devem ser `integer`.
4. **Assinaturas de Procedimentos**:
   - Quantidade de argumentos passados vs parâmetros formais.
   - Tipos de dados dos argumentos.
   - Validação de parâmetro por referência (`var`): o argumento correspondente deve ser estritamente uma variável (e não uma expressão ou literal).

---

## 5. Saídas Oficiais Exigidas

Conforme exigido nas diretrizes do trabalho prático:
- **Se o código for válido**:
  ```
  OK
  ```
- **Se houver erro sintático**:
  ```
  [ERRO SINTÁTICO] Linha 6, Coluna 3: Token inesperado 'y'. Esperado: ;, <, =, ...
  ```
- **Se houver erro semântico**:
  ```
  [ERRO SEMÂNTICO] Linha 8, Coluna 3 (Variável Não Declarada): Variável 'total' não foi declarada
  [ERRO SEMÂNTICO] Linha 7, Coluna 3 (Incompatibilidade de Tipos): Tipo incompatível na atribuição para 'num': esperado integer, obtido string
  ```

---

## 6. Conjunto de Testes Exaustivos (`tests/`)

| Arquivo de Teste | Finalidade do Teste | Saída Obtida |
|---|---|---|
| `teste_sint_1_correto_procedimentos.txt` | Procedimento com parâmetro por valor e referência (`var`), escopos locais e if-then-else. | **`OK`** |
| `teste_sint_2_expressao_precedencia.txt` | Precedência aritmética (`+`, `-`, `*`, `/`, `div`, `mod`), expressões booleanas e operadores lógicos. | **`OK`** |
| `teste2_exemplo_piloto.txt` | Exemplo piloto da disciplina com `for`, `real`, procedimentos `read/write`. | **`OK`** |
| `teste_sint_3_erro_sintatico_faltando_ponto_virgula.txt` | Diagnóstico de ausência de `;` entre comandos. | **`[ERRO SINTÁTICO] Linha 6`** |
| `teste_sint_4_erro_semantico_nao_declarada.txt` | Variável `total` não declarada e variável `a` redeclarada no mesmo escopo. | **`[ERRO SEMÂNTICO] Linha 4 e 8`** |
| `teste_sint_5_erro_semantico_tipos_incompativeis.txt` | Atribuição de `string` para `integer` e condição não booleana no `if`. | **`[ERRO SEMÂNTICO] Linha 7 e 8`** |
| `teste_sint_6_erro_procedimento_parametros.txt` | Passagem de literal em parâmetro por referência (`var`) e número incorreto de argumentos. | **`[ERRO SEMÂNTICO] Linha 12 e 13`** |

---

## 7. Relatório de Avaliação do Projeto

### O que foi feito:
- Analisador Léxico completo da I Unidade baseado em AFD puro, maximal munch, tabela hash polinomial própria e modo pânico.
- Analisador Sintático SLR(1) com geração canônica de itens LR(0), cálculo formal de FIRST e FOLLOW, tabela de Ação/Desvio e máquina de pilha.
- Analisador Semântico com tabela de símbolos hierárquica por escopos, validação de tipos, declarações e parâmetros de procedimentos.
- Interfaces gráficas moderna em Java Swing e Web (React + Vite + Tailwind CSS).
- Bateria de testes automatizada cobrindo casos válidos e de erro com indicação de linha.

### O que está funcionando:
- 100% dos requisitos especificados nas páginas 1 a 6 do PDF da disciplina.
- Saída estrita `OK` para programas corretos e mensagens descritivas com número de linha para erros.

### Limitações e Comentários a respeito da Linguagem:
- A gramática do Pascal exige que `else` nunca seja precedido por ponto e vírgula `;`. O analisador diagnostica corretamente esse erro comum quando cometido.
- As palavras `downto` e `dowto` são ambas aceitas para tolerar o erro ortográfico constante na tabela de palavras reservadas do enunciado original.
- Procedimentos podem ser aninhados e ter acesso a variáveis declaradas nos escopos pais (escopo léxico estático padrão).
