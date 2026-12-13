package minipascal.parser;

import java.util.Objects;

/**
 * Representa um item LR(0): [A -> α . β]
 */
public class ItemLR {
    private final Producao producao;
    private final int ponto;

    public ItemLR(Producao producao, int ponto) {
        if (ponto < 0 || ponto > producao.getTamanho()) {
            throw new IllegalArgumentException("Posição do ponto inválida: " + ponto);
        }
        this.producao = producao;
        this.ponto = ponto;
    }

    public Producao getProducao() {
        return producao;
    }

    public int getPonto() {
        return ponto;
    }

    public boolean ehCompleto() {
        return ponto == producao.getTamanho();
    }

    public SimboloGramatical getProximoSimbolo() {
        if (ehCompleto()) {
            return null;
        }
        return producao.getSimboloCorpo(ponto);
    }

    public ItemLR avancar() {
        if (ehCompleto()) {
            throw new IllegalStateException("Não é possível avançar além do fim da produção");
        }
        return new ItemLR(producao, ponto + 1);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ItemLR itemLR = (ItemLR) o;
        return ponto == itemLR.ponto && Objects.equals(producao, itemLR.producao);
    }

    @Override
    public int hashCode() {
        return Objects.hash(producao, ponto);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(producao.getCabeca().getNome()).append(" -> ");
        if (producao.ehVazia()) {
            sb.append(".");
        } else {
            for (int i = 0; i < producao.getTamanho(); i++) {
                if (i == ponto) sb.append(". ");
                sb.append(producao.getSimboloCorpo(i).getNome());
                if (i < producao.getTamanho() - 1) sb.append(" ");
            }
            if (ponto == producao.getTamanho()) {
                sb.append(" .");
            }
        }
        return sb.toString();
    }
}
