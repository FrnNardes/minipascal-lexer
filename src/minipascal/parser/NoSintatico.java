package minipascal.parser;

import minipascal.Token;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Nó da árvore sintática concreta / de derivação gerada pelo analisador SLR(1).
 */
public class NoSintatico {
    private final SimboloGramatical simbolo;
    private final Token token;               // não-nulo para folhas/terminais
    private final Producao producao;         // não-nulo para nós internos (reduções)
    private final List<NoSintatico> filhos = new ArrayList<>();
    private final int linha;
    private final int coluna;

    // Construtor para nós internos (não-terminais reduzidos)
    public NoSintatico(Producao producao, List<NoSintatico> filhos) {
        this.simbolo = producao.getCabeca();
        this.token = null;
        this.producao = producao;
        if (filhos != null) {
            this.filhos.addAll(filhos);
        }

        // A linha e coluna são herdadas do primeiro filho que tiver localização
        int l = 1, c = 1;
        for (NoSintatico f : this.filhos) {
            if (f.getLinha() > 0) {
                l = f.getLinha();
                c = f.getColuna();
                break;
            }
        }
        this.linha = l;
        this.coluna = c;
    }

    // Construtor para folhas (terminais com tokens reais)
    public NoSintatico(SimboloGramatical simbolo, Token token) {
        this.simbolo = simbolo;
        this.token = token;
        this.producao = null;
        this.linha = token != null ? token.getLinha() : 1;
        this.coluna = token != null ? token.getColuna() : 1;
    }

    public SimboloGramatical getSimbolo() {
        return simbolo;
    }

    public Token getToken() {
        return token;
    }

    public Producao getProducao() {
        return producao;
    }

    public List<NoSintatico> getFilhos() {
        return Collections.unmodifiableList(filhos);
    }

    public NoSintatico getFilho(int indice) {
        if (indice >= 0 && indice < filhos.size()) {
            return filhos.get(indice);
        }
        return null;
    }

    public int getLinha() {
        return linha;
    }

    public int getColuna() {
        return coluna;
    }

    public boolean ehFolha() {
        return filhos.isEmpty();
    }

    public String getTexto() {
        if (token != null) {
            return token.getLexema();
        }
        return simbolo.getNome();
    }

    @Override
    public String toString() {
        if (token != null) {
            return simbolo.getNome() + "('" + token.getLexema() + "')";
        }
        return simbolo.getNome();
    }
}
