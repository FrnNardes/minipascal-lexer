package minipascal.parser;

import java.util.List;

/**
 * Representa um erro sintático detectado durante a análise SLR(1).
 */
public class ErroSintatico {
    private final int linha;
    private final int coluna;
    private final String tokenRecebido;
    private final List<String> tokensEsperados;
    private final String mensagem;

    public ErroSintatico(int linha, int coluna, String tokenRecebido, List<String> tokensEsperados, String mensagem) {
        this.linha = linha;
        this.coluna = coluna;
        this.tokenRecebido = tokenRecebido;
        this.tokensEsperados = tokensEsperados;
        this.mensagem = mensagem;
    }

    public int getLinha() {
        return linha;
    }

    public int getColuna() {
        return coluna;
    }

    public String getTokenRecebido() {
        return tokenRecebido;
    }

    public List<String> getTokensEsperados() {
        return tokensEsperados;
    }

    public String getMensagem() {
        return mensagem;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[ERRO SINTÁTICO] Linha ").append(linha);
        if (coluna > 0) {
            sb.append(", Coluna ").append(coluna);
        }
        sb.append(": ").append(mensagem);
        if (tokensEsperados != null && !tokensEsperados.isEmpty()) {
            sb.append(". Esperado: ").append(String.join(", ", tokensEsperados));
        }
        return sb.toString();
    }
}
