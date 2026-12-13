package minipascal.parser;

import java.util.*;

/**
 * Representa um estado do autômato LR(0) (conjunto de itens LR).
 */
public class EstadoLR {
    private final int id;
    private final Set<ItemLR> itens;

    public EstadoLR(int id, Set<ItemLR> itens) {
        this.id = id;
        this.itens = Collections.unmodifiableSet(new LinkedHashSet<>(itens));
    }

    public int getId() {
        return id;
    }

    public Set<ItemLR> getItens() {
        return itens;
    }

    public boolean contemItem(ItemLR item) {
        return itens.contains(item);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EstadoLR estadoLR = (EstadoLR) o;
        return Objects.equals(itens, estadoLR.itens);
    }

    @Override
    public int hashCode() {
        return Objects.hash(itens);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Estado ").append(id).append(":\n");
        for (ItemLR item : itens) {
            sb.append("  ").append(item).append("\n");
        }
        return sb.toString();
    }
}
