package minipascal.parser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Representa uma produção A -> α da gramática.
 */
public class Producao {
    private final int id;
    private final SimboloGramatical cabeca;
    private final List<SimboloGramatical> corpo;

    public Producao(int id, SimboloGramatical cabeca, List<SimboloGramatical> corpo) {
        this.id = id;
        this.cabeca = cabeca;
        this.corpo = Collections.unmodifiableList(new ArrayList<>(corpo));
    }

    public int getId() {
        return id;
    }

    public SimboloGramatical getCabeca() {
        return cabeca;
    }

    public List<SimboloGramatical> getCorpo() {
        return corpo;
    }

    public int getTamanho() {
        return corpo.size();
    }

    public boolean ehVazia() {
        return corpo.isEmpty();
    }

    public SimboloGramatical getSimboloCorpo(int indice) {
        if (indice >= 0 && indice < corpo.size()) {
            return corpo.get(indice);
        }
        return null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Producao producao = (Producao) o;
        return id == producao.id && Objects.equals(cabeca, producao.cabeca) && Objects.equals(corpo, producao.corpo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, cabeca, corpo);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(cabeca.getNome()).append(" -> ");
        if (corpo.isEmpty()) {
            sb.append("ε");
        } else {
            for (int i = 0; i < corpo.size(); i++) {
                if (i > 0) sb.append(" ");
                sb.append(corpo.get(i).getNome());
            }
        }
        return sb.toString();
    }
}
