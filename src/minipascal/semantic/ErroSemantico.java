package minipascal.semantic;

/**
 * Representa um erro semântico com tipo do erro e número da linha.
 */
public class ErroSemantico {
    private final int linha;
    private final int coluna;
    private final String tipo;
    private final String mensagem;

    public ErroSemantico(int linha, int coluna, String tipo, String mensagem) {
        this.linha = linha;
        this.coluna = coluna;
        this.tipo = tipo;
        this.mensagem = mensagem;
    }

    public int getLinha() {
        return linha;
    }

    public int getColuna() {
        return coluna;
    }

    public String getTipo() {
        return tipo;
    }

    public String getMensagem() {
        return mensagem;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[ERRO SEMÂNTICO] Linha ").append(linha);
        if (coluna > 0) {
            sb.append(", Coluna ").append(coluna);
        }
        sb.append(" (").append(tipo).append("): ").append(mensagem);
        return sb.toString();
    }
}
