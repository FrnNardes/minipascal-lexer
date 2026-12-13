package minipascal.parser;

import java.util.*;

/**
 * Construtor e gerenciador da Coleção Canônica LR(0) e da Tabela de Análise Sintática SLR(1).
 */
public class TabelaSLR {
    private final Gramatica gramatica;
    private final List<EstadoLR> estados = new ArrayList<>();
    private final Map<Set<ItemLR>, EstadoLR> estadosPorItens = new HashMap<>();

    // Transições do autômato LR(0): (estadoOrigem, simbolo) -> estadoDestino
    private final Map<Integer, Map<SimboloGramatical, Integer>> transicoes = new HashMap<>();

    // Tabela ACTION: estado -> (terminal -> AcaoSLR)
    private final Map<Integer, Map<String, AcaoSLR>> tabelaAcao = new HashMap<>();

    // Tabela GOTO: estado -> (naoTerminal -> estadoDestino)
    private final Map<Integer, Map<String, Integer>> tabelaDesvio = new HashMap<>();

    private int conflitosShiftReduce = 0;
    private int conflitosReduceReduce = 0;

    public TabelaSLR(Gramatica gramatica) {
        this.gramatica = gramatica;
        construirColecaoCanonica();
        construirTabelaSLR();
    }

    public Gramatica getGramatica() {
        return gramatica;
    }

    public List<EstadoLR> getEstados() {
        return Collections.unmodifiableList(estados);
    }

    public AcaoSLR obterAcao(int estado, String terminal) {
        Map<String, AcaoSLR> acoesDoEstado = tabelaAcao.get(estado);
        if (acoesDoEstado != null) {
            AcaoSLR acao = acoesDoEstado.get(terminal);
            if (acao != null) return acao;
        }
        return AcaoSLR.error();
    }

    public Integer obterDesvio(int estado, String naoTerminal) {
        Map<String, Integer> desviosDoEstado = tabelaDesvio.get(estado);
        if (desviosDoEstado != null) {
            return desviosDoEstado.get(naoTerminal);
        }
        return null;
    }

    public List<String> obterTerminaisEsperados(int estado) {
        List<String> esperados = new ArrayList<>();
        Map<String, AcaoSLR> acoesDoEstado = tabelaAcao.get(estado);
        if (acoesDoEstado != null) {
            for (Map.Entry<String, AcaoSLR> entry : acoesDoEstado.entrySet()) {
                if (!entry.getValue().ehError()) {
                    esperados.add(entry.getKey());
                }
            }
        }
        Collections.sort(esperados);
        return esperados;
    }

    public int getConflitosShiftReduce() {
        return conflitosShiftReduce;
    }

    public int getConflitosReduceReduce() {
        return conflitosReduceReduce;
    }

    /**
     * Calcula o fecho (CLOSURE) de um conjunto de itens LR(0).
     */
    public Set<ItemLR> fecho(Set<ItemLR> itensIniciais) {
        Set<ItemLR> fecho = new LinkedHashSet<>(itensIniciais);
        Queue<ItemLR> fila = new ArrayDeque<>(itensIniciais);

        while (!fila.isEmpty()) {
            ItemLR item = fila.poll();
            SimboloGramatical proximo = item.getProximoSimbolo();

            if (proximo != null && !proximo.ehTerminal()) {
                for (Producao p : gramatica.getProducoes()) {
                    if (p.getCabeca().equals(proximo)) {
                        ItemLR novoItem = new ItemLR(p, 0);
                        if (fecho.add(novoItem)) {
                            fila.add(novoItem);
                        }
                    }
                }
            }
        }
        return fecho;
    }

    /**
     * Calcula a função GOTO(I, X) para um estado e um símbolo.
     */
    public Set<ItemLR> irPara(EstadoLR estado, SimboloGramatical simbolo) {
        Set<ItemLR> nucleo = new LinkedHashSet<>();
        for (ItemLR item : estado.getItens()) {
            SimboloGramatical proximo = item.getProximoSimbolo();
            if (proximo != null && proximo.equals(simbolo)) {
                nucleo.add(item.avancar());
            }
        }
        if (nucleo.isEmpty()) {
            return Collections.emptySet();
        }
        return fecho(nucleo);
    }

    /**
     * Constrói a Coleção Canônica LR(0).
     */
    private void construirColecaoCanonica() {
        // Produção inicial: PROG' -> PROG
        Producao prodInicial = gramatica.getProducoes().get(0);
        Set<ItemLR> inicialItens = fecho(Collections.singleton(new ItemLR(prodInicial, 0)));

        EstadoLR i0 = new EstadoLR(0, inicialItens);
        estados.add(i0);
        estadosPorItens.put(inicialItens, i0);

        Queue<EstadoLR> naoProcessados = new ArrayDeque<>();
        naoProcessados.add(i0);

        // Conjunto de todos os símbolos gramaticais
        List<SimboloGramatical> todosSimbolos = new ArrayList<>();
        todosSimbolos.addAll(gramatica.getTerminais());
        todosSimbolos.addAll(gramatica.getNaoTerminais());

        while (!naoProcessados.isEmpty()) {
            EstadoLR atual = naoProcessados.poll();
            transicoes.putIfAbsent(atual.getId(), new HashMap<>());

            for (SimboloGramatical x : todosSimbolos) {
                Set<ItemLR> destinoItens = irPara(atual, x);
                if (!destinoItens.isEmpty()) {
                    EstadoLR destino = estadosPorItens.get(destinoItens);
                    if (destino == null) {
                        destino = new EstadoLR(estados.size(), destinoItens);
                        estados.add(destino);
                        estadosPorItens.put(destinoItens, destino);
                        naoProcessados.add(destino);
                    }
                    transicoes.get(atual.getId()).put(x, destino.getId());
                }
            }
        }
    }

    /**
     * Constrói as tabelas de AÇÃO e DESVIO utilizando o critério SLR(1).
     */
    private void construirTabelaSLR() {
        Producao prodInicial = gramatica.getProducoes().get(0);
        SimboloGramatical cabecaAumentada = prodInicial.getCabeca();

        for (EstadoLR estado : estados) {
            int estadoId = estado.getId();
            tabelaAcao.put(estadoId, new HashMap<>());
            tabelaDesvio.put(estadoId, new HashMap<>());

            // 1. Ações de SHIFT
            Map<SimboloGramatical, Integer> transicoesEstado = transicoes.getOrDefault(estadoId, Collections.emptyMap());
            for (Map.Entry<SimboloGramatical, Integer> entry : transicoesEstado.entrySet()) {
                SimboloGramatical s = entry.getKey();
                int destinoId = entry.getValue();

                if (s.ehTerminal()) {
                    definirAcao(estadoId, s.getNome(), AcaoSLR.shift(destinoId));
                } else {
                    tabelaDesvio.get(estadoId).put(s.getNome(), destinoId);
                }
            }

            // 2. Ações de REDUCE e ACCEPT
            for (ItemLR item : estado.getItens()) {
                if (item.ehCompleto()) {
                    Producao p = item.getProducao();

                    if (p.getCabeca().equals(cabecaAumentada)) {
                        // [PROG' -> PROG .] -> ACTION[i, $] = Accept
                        definirAcao(estadoId, Gramatica.SINAL_FIM, AcaoSLR.accept());
                    } else {
                        // [A -> α .] -> para todo a ∈ FOLLOW(A): ACTION[i, a] = Reduce(p)
                        Set<String> follow = gramatica.getFollow(p.getCabeca());
                        for (String terminal : follow) {
                            definirAcao(estadoId, terminal, AcaoSLR.reduce(p));
                        }
                    }
                }
            }
        }
    }

    private void definirAcao(int estadoId, String terminal, AcaoSLR novaAcao) {
        Map<String, AcaoSLR> acoes = tabelaAcao.get(estadoId);
        AcaoSLR acaoExistente = acoes.get(terminal);

        if (acaoExistente == null) {
            acoes.put(terminal, novaAcao);
        } else if (!acaoExistente.equals(novaAcao)) {
            // Conflito detectado!
            if (acaoExistente.ehShift() && novaAcao.ehReduce()) {
                conflitosShiftReduce++;
                // Resolução clássica de "dangling-else": favorecer o SHIFT sobre o REDUCE
                if (terminal.equals("else")) {
                    acoes.put(terminal, acaoExistente); // mantém o shift
                } else {
                    // Mantém o shift por padrão (avançar na análise)
                    acoes.put(terminal, acaoExistente);
                }
            } else if (acaoExistente.ehReduce() && novaAcao.ehShift()) {
                conflitosShiftReduce++;
                if (terminal.equals("else")) {
                    acoes.put(terminal, novaAcao); // favorece o shift
                }
            } else if (acaoExistente.ehReduce() && novaAcao.ehReduce()) {
                conflitosReduceReduce++;
                // Em caso de reduce/reduce, mantém a produção com menor ID (ordem de definição)
                if (novaAcao.getValor() < acaoExistente.getValor()) {
                    acoes.put(terminal, novaAcao);
                }
            }
        }
    }
}
