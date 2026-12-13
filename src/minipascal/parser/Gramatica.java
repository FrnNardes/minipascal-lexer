package minipascal.parser;

import java.util.*;

/**
 * Definição da Gramática Livre de Contexto e cálculo de FIRST e FOLLOW.
 */
public class Gramatica {
    public static final String EPSILON = "ε";
    public static final String SINAL_FIM = "$";

    private final SimboloGramatical simboloInicial;
    private final List<Producao> producoes = new ArrayList<>();
    private final Set<SimboloGramatical> naoTerminais = new LinkedHashSet<>();
    private final Set<SimboloGramatical> terminais = new LinkedHashSet<>();
    private final Map<SimboloGramatical, Set<String>> conjuntoFirst = new HashMap<>();
    private final Map<SimboloGramatical, Set<String>> conjuntoFollow = new HashMap<>();

    public Gramatica(SimboloGramatical simboloInicial) {
        this.simboloInicial = simboloInicial;
        naoTerminais.add(simboloInicial);
        terminais.add(SimboloGramatical.terminal(SINAL_FIM));
    }

    public Producao adicionarProducao(String cabecaNome, String... corpoNomes) {
        SimboloGramatical cabeca = SimboloGramatical.naoTerminal(cabecaNome);
        naoTerminais.add(cabeca);

        List<SimboloGramatical> corpo = new ArrayList<>();
        if (corpoNomes != null && corpoNomes.length > 0 && !(corpoNomes.length == 1 && (corpoNomes[0].equals(EPSILON) || corpoNomes[0].isEmpty()))) {
            for (String nome : corpoNomes) {
                boolean ehNT = Character.isUpperCase(nome.charAt(0));
                SimboloGramatical s = ehNT ? SimboloGramatical.naoTerminal(nome) : SimboloGramatical.terminal(nome);
                corpo.add(s);
                if (ehNT) {
                    naoTerminais.add(s);
                } else {
                    terminais.add(s);
                }
            }
        }

        Producao p = new Producao(producoes.size(), cabeca, corpo);
        producoes.add(p);
        return p;
    }

    public SimboloGramatical getSimboloInicial() {
        return simboloInicial;
    }

    public List<Producao> getProducoes() {
        return Collections.unmodifiableList(producoes);
    }

    public Set<SimboloGramatical> getNaoTerminais() {
        return Collections.unmodifiableSet(naoTerminais);
    }

    public Set<SimboloGramatical> getTerminais() {
        return Collections.unmodifiableSet(terminais);
    }

    public Set<String> getFirst(SimboloGramatical s) {
        if (s.ehTerminal()) {
            return Collections.singleton(s.getNome());
        }
        return conjuntoFirst.getOrDefault(s, Collections.emptySet());
    }

    public Set<String> getFirst(List<SimboloGramatical> sequencia) {
        Set<String> resultado = new HashSet<>();
        if (sequencia == null || sequencia.isEmpty()) {
            resultado.add(EPSILON);
            return resultado;
        }

        boolean todosDerivamEpsilon = true;
        for (SimboloGramatical s : sequencia) {
            Set<String> firstS = getFirst(s);
            for (String terminal : firstS) {
                if (!terminal.equals(EPSILON)) {
                    resultado.add(terminal);
                }
            }
            if (!firstS.contains(EPSILON)) {
                todosDerivamEpsilon = false;
                break;
            }
        }

        if (todosDerivamEpsilon) {
            resultado.add(EPSILON);
        }
        return resultado;
    }

    public Set<String> getFollow(SimboloGramatical s) {
        return conjuntoFollow.getOrDefault(s, Collections.emptySet());
    }

    public void calcularFirst() {
        for (SimboloGramatical nt : naoTerminais) {
            conjuntoFirst.put(nt, new HashSet<>());
        }

        boolean mudou = true;
        while (mudou) {
            mudou = false;
            for (Producao p : producoes) {
                SimboloGramatical cabeca = p.getCabeca();
                Set<String> firstCabeca = conjuntoFirst.get(cabeca);
                int tamanhoAntes = firstCabeca.size();

                if (p.ehVazia()) {
                    firstCabeca.add(EPSILON);
                } else {
                    boolean todosDerivamEpsilon = true;
                    for (SimboloGramatical s : p.getCorpo()) {
                        Set<String> firstS = getFirst(s);
                        for (String term : firstS) {
                            if (!term.equals(EPSILON)) {
                                firstCabeca.add(term);
                            }
                        }
                        if (!firstS.contains(EPSILON)) {
                            todosDerivamEpsilon = false;
                            break;
                        }
                    }
                    if (todosDerivamEpsilon) {
                        firstCabeca.add(EPSILON);
                    }
                }

                if (firstCabeca.size() > tamanhoAntes) {
                    mudou = true;
                }
            }
        }
    }

    public void calcularFollow() {
        for (SimboloGramatical nt : naoTerminais) {
            conjuntoFollow.put(nt, new HashSet<>());
        }

        conjuntoFollow.get(simboloInicial).add(SINAL_FIM);

        boolean mudou = true;
        while (mudou) {
            mudou = false;
            for (Producao p : producoes) {
                SimboloGramatical cabeca = p.getCabeca();
                List<SimboloGramatical> corpo = p.getCorpo();

                for (int i = 0; i < corpo.size(); i++) {
                    SimboloGramatical b = corpo.get(i);
                    if (!b.ehTerminal()) {
                        Set<String> followB = conjuntoFollow.get(b);
                        int tamanhoAntes = followB.size();

                        List<SimboloGramatical> beta = corpo.subList(i + 1, corpo.size());
                        Set<String> firstBeta = getFirst(beta);

                        for (String term : firstBeta) {
                            if (!term.equals(EPSILON)) {
                                followB.add(term);
                            }
                        }

                        if (firstBeta.contains(EPSILON)) {
                            followB.addAll(conjuntoFollow.get(cabeca));
                        }

                        if (followB.size() > tamanhoAntes) {
                            mudou = true;
                        }
                    }
                }
            }
        }
    }

    /**
     * Constrói a gramática canônica da linguagem MiniPascal, cobrindo
     * a especificação formal do PDF e seus exemplos.
     */
    public static Gramatica criarGramaticaMiniPascal() {
        SimboloGramatical inicio = SimboloGramatical.naoTerminal("PROG'");
        Gramatica g = new Gramatica(inicio);

        // 0. Gramática aumentada
        g.adicionarProducao("PROG'", "PROG");

        // 1. Programa principal
        g.adicionarProducao("PROG", "program", "ident", ";", "BLOCO", ".");

        // 2. Bloco com seções de declarações (const, var, proc em qualquer ordem) e corpo
        g.adicionarProducao("BLOCO", "SECOES_DECL", "CORPO");

        g.adicionarProducao("SECOES_DECL", "DECL_CONST_BLOCO", "SECOES_DECL");
        g.adicionarProducao("SECOES_DECL", "DECL_VAR_BLOCO", "SECOES_DECL");
        g.adicionarProducao("SECOES_DECL", "DECL_PROC_BLOCO", "SECOES_DECL");
        g.adicionarProducao("SECOES_DECL", EPSILON);

        // Declarações de Constantes
        g.adicionarProducao("DECL_CONST_BLOCO", "const", "SECAO_CONSTS");
        g.adicionarProducao("SECAO_CONSTS", "ident", "=", "EXPR", ";", "SECAO_CONSTS");
        g.adicionarProducao("SECAO_CONSTS", "ident", ":=", "EXPR", ";", "SECAO_CONSTS");
        g.adicionarProducao("SECAO_CONSTS", "ident", "=", "EXPR", ";");
        g.adicionarProducao("SECAO_CONSTS", "ident", ":=", "EXPR", ";");

        // Declarações de Variáveis
        g.adicionarProducao("DECL_VAR_BLOCO", "var", "SECAO_VARS");
        g.adicionarProducao("SECAO_VARS", "DEC_VAR", ";", "SECAO_VARS");
        g.adicionarProducao("SECAO_VARS", "DEC_VAR", ";");

        g.adicionarProducao("DEC_VAR", "LISTA_ID", ":", "TIPO");

        g.adicionarProducao("LISTA_ID", "ident", ",", "LISTA_ID");
        g.adicionarProducao("LISTA_ID", "ident");

        // Tipos suportados
        g.adicionarProducao("TIPO", "integer");
        g.adicionarProducao("TIPO", "real");
        g.adicionarProducao("TIPO", "char");
        g.adicionarProducao("TIPO", "string");
        g.adicionarProducao("TIPO", "boolean");

        // Declaração de Procedimentos
        g.adicionarProducao("DECL_PROC_BLOCO", "procedure", "ident", "PALIST", ";", "BLOCO", ";");

        g.adicionarProducao("PALIST", "(", "LISTA_PARAMS", ")");
        g.adicionarProducao("PALIST", EPSILON);

        g.adicionarProducao("LISTA_PARAMS", "SECAO_PARAM", ";", "LISTA_PARAMS");
        g.adicionarProducao("LISTA_PARAMS", "SECAO_PARAM");

        g.adicionarProducao("SECAO_PARAM", "var", "LISTA_ID", ":", "TIPO");
        g.adicionarProducao("SECAO_PARAM", "LISTA_ID", ":", "TIPO");

        // Corpo e comandos
        g.adicionarProducao("CORPO", "begin", "LISTA_COMANDOS", "end");

        g.adicionarProducao("LISTA_COMANDOS", "COMANDO", ";", "LISTA_COMANDOS");
        g.adicionarProducao("LISTA_COMANDOS", "COMANDO", ";");
        g.adicionarProducao("LISTA_COMANDOS", "COMANDO");

        // Comandos suportados
        g.adicionarProducao("COMANDO", "ident", ":=", "EXPR");
        g.adicionarProducao("COMANDO", "ident", "(", "LISTA_ARGS", ")");
        g.adicionarProducao("COMANDO", "ident");
        g.adicionarProducao("COMANDO", "if", "EXPR", "then", "COMANDO", "else", "COMANDO");
        g.adicionarProducao("COMANDO", "if", "EXPR", "then", "COMANDO");
        g.adicionarProducao("COMANDO", "while", "EXPR", "do", "COMANDO");
        g.adicionarProducao("COMANDO", "repeat", "LISTA_COMANDOS", "until", "EXPR");
        g.adicionarProducao("COMANDO", "for", "ident", ":=", "EXPR", "to", "EXPR", "do", "COMANDO");
        g.adicionarProducao("COMANDO", "for", "ident", "=", "EXPR", "to", "EXPR", "do", "COMANDO");
        g.adicionarProducao("COMANDO", "for", "ident", ":=", "EXPR", "downto", "EXPR", "do", "COMANDO");
        g.adicionarProducao("COMANDO", "for", "ident", "=", "EXPR", "downto", "EXPR", "do", "COMANDO");
        g.adicionarProducao("COMANDO", "for", "ident", ":=", "EXPR", "dowto", "EXPR", "do", "COMANDO");
        g.adicionarProducao("COMANDO", "for", "ident", "=", "EXPR", "dowto", "EXPR", "do", "COMANDO");
        g.adicionarProducao("COMANDO", "begin", "LISTA_COMANDOS", "end");

        g.adicionarProducao("LISTA_ARGS", "EXPR", ",", "LISTA_ARGS");
        g.adicionarProducao("LISTA_ARGS", "EXPR");

        // Expressões e operadores relacionais
        g.adicionarProducao("EXPR", "SIEXPR", "OP_REL", "SIEXPR");
        g.adicionarProducao("EXPR", "SIEXPR");

        g.adicionarProducao("OP_REL", "=");
        g.adicionarProducao("OP_REL", "<>");
        g.adicionarProducao("OP_REL", "<");
        g.adicionarProducao("OP_REL", "<=");
        g.adicionarProducao("OP_REL", ">");
        g.adicionarProducao("OP_REL", ">=");

        // Expressões simples (+, -, or)
        g.adicionarProducao("SIEXPR", "SIEXPR", "+", "TERMO");
        g.adicionarProducao("SIEXPR", "SIEXPR", "-", "TERMO");
        g.adicionarProducao("SIEXPR", "SIEXPR", "or", "TERMO");
        g.adicionarProducao("SIEXPR", "+", "TERMO");
        g.adicionarProducao("SIEXPR", "-", "TERMO");
        g.adicionarProducao("SIEXPR", "TERMO");

        // Termos (*, /, div, mod, and)
        g.adicionarProducao("TERMO", "TERMO", "*", "FATOR");
        g.adicionarProducao("TERMO", "TERMO", "/", "FATOR");
        g.adicionarProducao("TERMO", "TERMO", "div", "FATOR");
        g.adicionarProducao("TERMO", "TERMO", "mod", "FATOR");
        g.adicionarProducao("TERMO", "TERMO", "and", "FATOR");
        g.adicionarProducao("TERMO", "FATOR");

        // Fatores
        g.adicionarProducao("FATOR", "not", "FATOR");
        g.adicionarProducao("FATOR", "numero");
        g.adicionarProducao("FATOR", "ident");
        g.adicionarProducao("FATOR", "string_literal");
        g.adicionarProducao("FATOR", "char_literal");
        g.adicionarProducao("FATOR", "(", "EXPR", ")");

        g.calcularFirst();
        g.calcularFollow();

        return g;
    }
}
