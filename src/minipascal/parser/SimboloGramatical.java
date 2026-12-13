package minipascal.parser;

import java.util.Objects;

/**
 * Representa um símbolo da gramática (terminal ou não-terminal).
 */
public class SimboloGramatical {
    private final String nome;
    private final boolean terminal;

    public SimboloGramatical(String nome, boolean terminal) {
        this.nome = nome;
        this.terminal = terminal;
    }

    public static SimboloGramatical terminal(String nome) {
        return new SimboloGramatical(nome, true);
    }

    public static SimboloGramatical naoTerminal(String nome) {
        return new SimboloGramatical(nome, false);
    }

    public String getNome() {
        return nome;
    }

    public boolean ehTerminal() {
        return terminal;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SimboloGramatical that = (SimboloGramatical) o;
        return terminal == that.terminal && Objects.equals(nome, that.nome);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nome, terminal);
    }

    @Override
    public String toString() {
        return nome;
    }
}
