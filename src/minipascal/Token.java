package minipascal;

/**
 * Resultado de uma chamada ao analisador léxico: o par <lexema, token>,
 * mais a posição (linha/coluna) e, em caso de erro, uma mensagem explicativa.
 */
public class Token {
    private final String lexema;
    private final TipoToken tipo;
    private final int linha;
    private final int coluna;
    private final String mensagemErro; // null quando não é erro

    public Token(String lexema, TipoToken tipo, int linha, int coluna, String mensagemErro) {
        this.lexema = lexema;
        this.tipo = tipo;
        this.linha = linha;
        this.coluna = coluna;
        this.mensagemErro = mensagemErro;
    }

    public String getLexema() { return lexema; }
    public TipoToken getTipo() { return tipo; }
    public int getLinha() { return linha; }
    public int getColuna() { return coluna; }
    public String getMensagemErro() { return mensagemErro; }
    public boolean ehErro() { return tipo == TipoToken.ERRO_LEXICO; }

    /** Formato da linha do arquivo de saída: {@code <lexema, TOKEN>}. */
    @Override
    public String toString() {
        String s = "<" + lexema + ", " + tipo.name() + ">";
        if (ehErro()) {
            s += "   // linha " + linha + ", coluna " + coluna + ": " + mensagemErro;
        }
        return s;
    }
}
