package minipascal.semantic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Informações semânticas completas sobre um identificador.
 */
public class SimboloSemantico {
    private final String nome;
    private final TipoDado tipo;
    private final CategoriaSimbolo categoria;
    private final int nivelEscopo;
    private final String nomeEscopo;
    private final int linhaDeclaracao;
    private final int colunaDeclaracao;
    private final List<SimboloSemantico> parametros; // para procedimentos

    public SimboloSemantico(String nome, TipoDado tipo, CategoriaSimbolo categoria,
                            int nivelEscopo, String nomeEscopo, int linhaDeclaracao, int colunaDeclaracao) {
        this(nome, tipo, categoria, nivelEscopo, nomeEscopo, linhaDeclaracao, colunaDeclaracao, Collections.emptyList());
    }

    public SimboloSemantico(String nome, TipoDado tipo, CategoriaSimbolo categoria,
                            int nivelEscopo, String nomeEscopo, int linhaDeclaracao, int colunaDeclaracao,
                            List<SimboloSemantico> parametros) {
        this.nome = nome;
        this.tipo = tipo;
        this.categoria = categoria;
        this.nivelEscopo = nivelEscopo;
        this.nomeEscopo = nomeEscopo;
        this.linhaDeclaracao = linhaDeclaracao;
        this.colunaDeclaracao = colunaDeclaracao;
        this.parametros = Collections.unmodifiableList(new ArrayList<>(parametros));
    }

    public String getNome() {
        return nome;
    }

    public TipoDado getTipo() {
        return tipo;
    }

    public CategoriaSimbolo getCategoria() {
        return categoria;
    }

    public int getNivelEscopo() {
        return nivelEscopo;
    }

    public String getNomeEscopo() {
        return nomeEscopo;
    }

    public int getLinhaDeclaracao() {
        return linhaDeclaracao;
    }

    public int getColunaDeclaracao() {
        return colunaDeclaracao;
    }

    public List<SimboloSemantico> getParametros() {
        return parametros;
    }

    public boolean ehVariavelOuParametro() {
        return categoria == CategoriaSimbolo.VARIAVEL ||
               categoria == CategoriaSimbolo.PARAMETRO_VALOR ||
               categoria == CategoriaSimbolo.PARAMETRO_REFERENCIA ||
               categoria == CategoriaSimbolo.CONSTANTE;
    }

    public boolean ehProcedimento() {
        return categoria == CategoriaSimbolo.PROCEDIMENTO;
    }

    @Override
    public String toString() {
        if (categoria == CategoriaSimbolo.PROCEDIMENTO) {
            return String.format("%s [proc, escopo %s(lvl %d), linha %d, %d params]",
                    nome, nomeEscopo, nivelEscopo, linhaDeclaracao, parametros.size());
        }
        return String.format("%s [%s: %s, escopo %s(lvl %d), linha %d]",
                nome, categoria.getDescricao(), tipo.getNome(), nomeEscopo, nivelEscopo, linhaDeclaracao);
    }
}
