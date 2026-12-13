package minipascal;

/**
 * Analisador léxico da linguagem Mini_Pascal, baseado em um AUTÔMATO FINITO DETERMINÍSTICO.
 *
 * Uso:
 * <pre>
 *     Lexer lex = new Lexer(textoFonte, new SymbolTable());
 *     Token t;
 *     do { t = lex.proximoToken(); ... } while (t.getTipo() != TipoToken.EOF);
 * </pre>
 * Cada chamada a {@link #proximoToken()} devolve o par (lexema, token).
 *
 * Funcionamento:
 *  - O AFD é definido pelo enum {@link Estado} e pela função {@link #transicao(Estado, int)}.
 *  - Aplica-se a regra do "maior casamento" (maximal munch): o autômato avança o quanto
 *    puder, memorizando o último estado FINAL visitado. Ao travar, o lexema é o texto até
 *    esse último estado final (volta-se atrás, se preciso). Isso resolve, por exemplo,
 *    "1." (inteiro seguido do símbolo Fim) e "1e" (inteiro seguido do identificador e).
 *  - Espaços, tabs, quebras de linha e comentários de bloco são descartados.
 *  - Erros léxicos geram um token ERRO_LEXICO e o analisador se recupera (modo pânico local)
 *    para continuar a análise.
 */
public class Lexer {

    /** Tamanho máximo de um identificador (decisão de projeto). */
    public static final int TAMANHO_MAX_IDENTIFICADOR = 32;

    /** Estados do AFD. Os estados finais estão em {@link #ehFinal(Estado)}. */
    private enum Estado {
        Q0,                                   // estado inicial
        ID,                                   // identificador / palavra reservada
        INT,                                  // número inteiro
        REAL_PONTO, REAL_FRAC,                // "d." e "d.d"
        EXP_E, EXP_SINAL, EXP_DIG,            // parte exponencial: e, e+/-, e+/-d
        MENOR, MENOR_IGUAL, DIFERENTE,        // <  <=  <>
        MAIOR, MAIOR_IGUAL,                   // >  >=
        IGUAL,                                // =
        DOIS_PONTOS, ATRIB,                   // :  :=
        MAIS, MENOS, ASTERISCO, BARRA,        // + - * /
        COMENT, COMENT_AST, COMENT_FIM,       // dentro de /* ... */, viu '*', comentário fechado
        STR_CORPO, STR_FIM,                   // "..."
        CHR_ABRE, CHR_CORPO, CHR_FIM,         // '.'
        ABRE_PAR, FECHA_PAR, VIRGULA, PONTO_VIRGULA, PONTO
    }

    /** Estados de aceitação do AFD. */
    private static boolean ehFinal(Estado e) {
        switch (e) {
            case Q0: case REAL_PONTO: case EXP_E: case EXP_SINAL:
            case COMENT: case COMENT_AST:
            case STR_CORPO: case CHR_ABRE: case CHR_CORPO:
                return false;
            default:
                return true;
        }
    }

    /** Token associado a cada estado final (ID é refinado depois pela tabela de símbolos). */
    private static TipoToken tokenDoEstado(Estado e) {
        switch (e) {
            case ID:            return TipoToken.IDENTIFICADOR;
            case INT:           return TipoToken.NUMERO_INTEIRO;
            case REAL_FRAC: case EXP_DIG: return TipoToken.NUMERO_REAL;
            case MENOR: case MENOR_IGUAL: case DIFERENTE:
            case MAIOR: case MAIOR_IGUAL: case IGUAL:
                return TipoToken.OPERADOR_RELACIONAL;   // "=" é classificado como relacional
            case MAIS: case MENOS: case ASTERISCO: case BARRA:
                return TipoToken.OPERADOR_ARITMETICO;
            case DOIS_PONTOS: case ABRE_PAR: case FECHA_PAR: case VIRGULA: case PONTO_VIRGULA:
                return TipoToken.SIMBOLO_ESPECIAL;
            case ATRIB:         return TipoToken.ATRIBUICAO;
            case PONTO:         return TipoToken.FIM;
            case STR_FIM:       return TipoToken.CONSTANTE_STRING;
            case CHR_FIM:       return TipoToken.CONSTANTE_CHAR;
            default:            return null;
        }
    }

    // ---------------------------------------------------------------- classes de caracteres
    private static boolean ehLetra(int c) { return c == '_' || Character.isLetter(c); }
    private static boolean ehDigito(int c) { return c >= '0' && c <= '9'; }
    private static boolean ehQuebra(int c) { return c == '\n' || c == '\r'; }

    /**
     * Função de transição δ(estado, caractere) do AFD.
     * Retorna null quando não há transição (o autômato "trava").
     */
    private static Estado transicao(Estado e, int c) {
        switch (e) {
            case Q0:
                if (ehLetra(c)) return Estado.ID;
                if (ehDigito(c)) return Estado.INT;
                switch (c) {
                    case '<': return Estado.MENOR;
                    case '>': return Estado.MAIOR;
                    case '=': return Estado.IGUAL;
                    case ':': return Estado.DOIS_PONTOS;
                    case '+': return Estado.MAIS;
                    case '-': return Estado.MENOS;
                    case '*': return Estado.ASTERISCO;
                    case '/': return Estado.BARRA;
                    case '(': return Estado.ABRE_PAR;
                    case ')': return Estado.FECHA_PAR;
                    case '[': return Estado.ABRE_PAR;
                    case ']': return Estado.FECHA_PAR;
                    case ',': return Estado.VIRGULA;
                    case ';': return Estado.PONTO_VIRGULA;
                    case '.': return Estado.PONTO;
                    case '"': return Estado.STR_CORPO;
                    case '\'': return Estado.CHR_ABRE;
                    default:  return null;      // símbolo desconhecido
                }
            case ID:
                return (ehLetra(c) || ehDigito(c)) ? Estado.ID : null;
            case INT:
                if (ehDigito(c)) return Estado.INT;
                if (c == '.') return Estado.REAL_PONTO;
                if (c == 'e' || c == 'E') return Estado.EXP_E;
                return null;
            case REAL_PONTO:
                return ehDigito(c) ? Estado.REAL_FRAC : null;
            case REAL_FRAC:
                if (ehDigito(c)) return Estado.REAL_FRAC;
                if (c == 'e' || c == 'E') return Estado.EXP_E;
                return null;
            case EXP_E:
                if (c == '+' || c == '-') return Estado.EXP_SINAL;
                return ehDigito(c) ? Estado.EXP_DIG : null;
            case EXP_SINAL:
                return ehDigito(c) ? Estado.EXP_DIG : null;
            case EXP_DIG:
                return ehDigito(c) ? Estado.EXP_DIG : null;
            case MENOR:
                if (c == '=') return Estado.MENOR_IGUAL;
                if (c == '>') return Estado.DIFERENTE;
                return null;
            case MAIOR:
                return c == '=' ? Estado.MAIOR_IGUAL : null;
            case DOIS_PONTOS:
                return c == '=' ? Estado.ATRIB : null;
            case BARRA:
                return c == '*' ? Estado.COMENT : null;
            case COMENT:
                return c == '*' ? Estado.COMENT_AST : Estado.COMENT;     // qualquer coisa
            case COMENT_AST:
                if (c == '/') return Estado.COMENT_FIM;
                return c == '*' ? Estado.COMENT_AST : Estado.COMENT;
            case STR_CORPO:
                if (c == '"') return Estado.STR_FIM;
                return ehQuebra(c) ? null : Estado.STR_CORPO;            // string não cruza linhas
            case CHR_ABRE:
                return (c == '\'' || ehQuebra(c)) ? null : Estado.CHR_CORPO;
            case CHR_CORPO:
                return c == '\'' ? Estado.CHR_FIM : null;
            default:
                return null;   // demais estados finais não têm saídas
        }
    }

    // ---------------------------------------------------------------- estado do analisador
    private final String fonte;
    private final SymbolTable tabela;
    private int pos = 0;
    private int linha = 1;
    private int coluna = 1;

    public Lexer(String fonte, SymbolTable tabela) {
        this.fonte = fonte;
        this.tabela = tabela;
    }

    public SymbolTable getTabela() { return tabela; }

    /** Avança a posição atual até 'novaPos', mantendo linha/coluna corretas. */
    private void avancarAte(int novaPos) {
        while (pos < novaPos) {
            char c = fonte.charAt(pos++);
            if (c == '\n') { linha++; coluna = 1; }
            else if (c != '\r') { coluna++; }
        }
    }

    /** Descarta espaços, tabs e quebras de linha (laço em Q0 do autômato). */
    private void saltarBrancos() {
        while (pos < fonte.length() && Character.isWhitespace(fonte.charAt(pos))) {
            avancarAte(pos + 1);
        }
    }

    /** Devolve o próximo token (par lexema/token). Ao fim do texto devolve EOF. */
    public Token proximoToken() {
        while (true) {
            saltarBrancos();
            if (pos >= fonte.length()) {
                return new Token("", TipoToken.EOF, linha, coluna, null);
            }

            final int inicio = pos, linIni = linha, colIni = coluna;

            // ---- execução do AFD com memória do último estado final (maximal munch)
            Estado atual = Estado.Q0;
            Estado ultimoFinal = null;
            int posUltimoFinal = -1;
            int p = pos;
            while (p < fonte.length()) {
                Estado prox = transicao(atual, fonte.charAt(p));
                if (prox == null) break;
                atual = prox;
                p++;
                if (ehFinal(atual)) { ultimoFinal = atual; posUltimoFinal = p; }
            }

            // ---- comentário não fechado: erro (tem prioridade sobre o '/' aritmético)
            if (atual == Estado.COMENT || atual == Estado.COMENT_AST) {
                avancarAte(fonte.length());
                return erro("/*", linIni, colIni,
                        "comentário de bloco não fechado (faltou \"*/\")");
            }

            // ---- nenhum estado final alcançado: erro léxico com recuperação
            if (ultimoFinal == null) {
                return tratarErro(atual, inicio, p, linIni, colIni);
            }

            // ---- comentário completo: descartar e continuar
            if (ultimoFinal == Estado.COMENT_FIM) {
                avancarAte(posUltimoFinal);
                continue;
            }

            String lexema = fonte.substring(inicio, posUltimoFinal);
            avancarAte(posUltimoFinal);
            TipoToken tipo = tokenDoEstado(ultimoFinal);

            // ---- números: não podem ser colados a letras (ex.: 12abc)
            if ((tipo == TipoToken.NUMERO_INTEIRO || tipo == TipoToken.NUMERO_REAL)
                    && pos < fonte.length()
                    && (ehLetra(fonte.charAt(pos)) || ehDigito(fonte.charAt(pos)))) {
                int fim = pos;
                while (fim < fonte.length()
                        && (ehLetra(fonte.charAt(fim)) || ehDigito(fonte.charAt(fim)))) fim++;
                String ruim = fonte.substring(inicio, fim);
                avancarAte(fim);
                return erro(ruim, linIni, colIni, "número mal formado");
            }

            // ---- identificadores: limite de tamanho e consulta à tabela de símbolos
            if (ultimoFinal == Estado.ID) {
                if (lexema.length() > TAMANHO_MAX_IDENTIFICADOR) {
                    return erro(lexema, linIni, colIni, "identificador excede "
                            + TAMANHO_MAX_IDENTIFICADOR + " caracteres");
                }
                SymbolTable.Entrada e = tabela.buscar(lexema);
                if (e != null && e.ehReservada()) {
                    tipo = e.getTipo();                    // reservada, mod, and, or, not
                } else {
                    tabela.registrarIdentificador(lexema, linIni);
                    tipo = TipoToken.IDENTIFICADOR;
                }
            }
            return new Token(lexema, tipo, linIni, colIni, null);
        }
    }

    // ---------------------------------------------------------------- tratamento de erros
    private Token erro(String lexema, int lin, int col, String msg) {
        return new Token(lexema, TipoToken.ERRO_LEXICO, lin, col, msg);
    }

    /**
     * Recuperação de erros (estratégia de "modo pânico" local):
     * descarta somente o trecho malformado e retoma a análise logo depois.
     *  - string sem aspas de fechamento: descarta até o fim da linha;
     *  - char inválido ('' vazio, 'ab' ou sem fechamento): descarta até a próxima ' da linha;
     *  - símbolo desconhecido: descarta apenas aquele caractere.
     * @param estadoTravou estado em que o autômato travou
     * @param fimLido índice do primeiro caractere NÃO consumido pelo autômato
     */
    private Token tratarErro(Estado estadoTravou, int inicio, int fimLido, int lin, int col) {
        String msg;
        int fim;
        switch (estadoTravou) {
            case STR_CORPO:
                fim = fimLido;
                msg = "constante string não fechada (faltou o \" de fechamento na mesma linha)";
                break;
            case CHR_ABRE: case CHR_CORPO: {
                int q = fimLido;
                while (q < fonte.length() && !ehQuebra(fonte.charAt(q)) && fonte.charAt(q) != '\'') q++;
                fim = (q < fonte.length() && fonte.charAt(q) == '\'') ? q + 1 : q;
                if (fim <= inicio) fim = inicio + 1;
                msg = "constante char inválida (deve conter exatamente um caractere entre ' ')";
                break;
            }
            default:
                fim = inicio + 1;
                msg = "símbolo desconhecido '" + fonte.charAt(inicio) + "'";
        }
        String lexema = fonte.substring(inicio, fim);
        avancarAte(fim);
        return erro(lexema, lin, col, msg);
    }
}
