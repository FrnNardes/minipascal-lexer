package minipascal.parser;

import java.util.Objects;

/**
 * Representa uma ação da tabela de análise sintática SLR(1):
 * - SHIFT s (empilhar e ir para o estado s)
 * - REDUCE p (reduzir pela produção p)
 * - ACCEPT (aceitação)
 * - ERROR (erro de sintaxe)
 */
public class AcaoSLR {
    public enum Tipo {
        SHIFT,
        REDUCE,
        ACCEPT,
        ERROR
    }

    private final Tipo tipo;
    private final int valor; // estado de destino no SHIFT, ou ID da produção no REDUCE
    private final Producao producao; // referência para a produção no caso de REDUCE

    private AcaoSLR(Tipo tipo, int valor, Producao producao) {
        this.tipo = tipo;
        this.valor = valor;
        this.producao = producao;
    }

    public static AcaoSLR shift(int proximoEstado) {
        return new AcaoSLR(Tipo.SHIFT, proximoEstado, null);
    }

    public static AcaoSLR reduce(Producao producao) {
        return new AcaoSLR(Tipo.REDUCE, producao.getId(), producao);
    }

    public static AcaoSLR accept() {
        return new AcaoSLR(Tipo.ACCEPT, 0, null);
    }

    public static AcaoSLR error() {
        return new AcaoSLR(Tipo.ERROR, -1, null);
    }

    public Tipo getTipo() {
        return tipo;
    }

    public int getValor() {
        return valor;
    }

    public Producao getProducao() {
        return producao;
    }

    public boolean ehShift() {
        return tipo == Tipo.SHIFT;
    }

    public boolean ehReduce() {
        return tipo == Tipo.REDUCE;
    }

    public boolean ehAccept() {
        return tipo == Tipo.ACCEPT;
    }

    public boolean ehError() {
        return tipo == Tipo.ERROR;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AcaoSLR acaoSLR = (AcaoSLR) o;
        return valor == acaoSLR.valor && tipo == acaoSLR.tipo && Objects.equals(producao, acaoSLR.producao);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tipo, valor, producao);
    }

    @Override
    public String toString() {
        switch (tipo) {
            case SHIFT: return "s" + valor;
            case REDUCE: return "r" + valor;
            case ACCEPT: return "acc";
            default: return "";
        }
    }
}
