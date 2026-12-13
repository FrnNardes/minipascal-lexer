package minipascal.semantic;

import java.util.*;

/**
 * Representa um escopo léxico na tabela de símbolos hierárquica.
 */
public class Escopo {
    private final String nome;
    private final int nivel;
    private final Escopo pai;
    private final Map<String, SimboloSemantico> tabelaLocal = new LinkedHashMap<>();
    private final List<Escopo> filhos = new ArrayList<>();

    public Escopo(String nome, int nivel, Escopo pai) {
        this.nome = nome;
        this.nivel = nivel;
        this.pai = pai;
        if (pai != null) {
            pai.filhos.add(this);
        }
    }

    public String getNome() {
        return nome;
    }

    public int getNivel() {
        return nivel;
    }

    public Escopo getPai() {
        return pai;
    }

    public List<Escopo> getFilhos() {
        return Collections.unmodifiableList(filhos);
    }

    public Collection<SimboloSemantico> getSimbolos() {
        return Collections.unmodifiableCollection(tabelaLocal.values());
    }

    /**
     * Define um símbolo no escopo atual.
     * Retorna false se já existir um símbolo com o mesmo nome neste mesmo escopo (case-insensitive).
     */
    public boolean definir(SimboloSemantico simbolo) {
        String chave = simbolo.getNome().toLowerCase();
        if (tabelaLocal.containsKey(chave)) {
            return false;
        }
        tabelaLocal.put(chave, simbolo);
        return true;
    }

    /**
     * Busca um símbolo apenas no escopo atual (sem consultar escopos pais).
     */
    public SimboloSemantico buscarLocal(String nome) {
        if (nome == null) return null;
        return tabelaLocal.get(nome.toLowerCase());
    }

    /**
     * Busca um símbolo no escopo atual e recursivamente nos escopos superiores (pais).
     */
    public SimboloSemantico buscar(String nome) {
        if (nome == null) return null;
        String chave = nome.toLowerCase();
        SimboloSemantico s = tabelaLocal.get(chave);
        if (s != null) return s;
        if (pai != null) return pai.buscar(nome);
        return null;
    }

    public Escopo criarFilho(String nomeFilho) {
        return new Escopo(nomeFilho, this.nivel + 1, this);
    }
}
