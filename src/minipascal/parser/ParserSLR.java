package minipascal.parser;

import minipascal.TipoToken;
import minipascal.Token;

import java.util.*;

/**
 * Driver do Analisador Sintático SLR(1) baseado em pilha.
 */
public class ParserSLR {
    private final TabelaSLR tabela;

    public static class ResultadoParser {
        private final boolean sucesso;
        private final NoSintatico raiz;
        private final List<ErroSintatico> erros;
        private final List<PassoExecucaoSLR> passos;
        private final TabelaSLR tabela;

        public ResultadoParser(boolean sucesso, NoSintatico raiz, List<ErroSintatico> erros,
                               List<PassoExecucaoSLR> passos, TabelaSLR tabela) {
            this.sucesso = sucesso;
            this.raiz = raiz;
            this.erros = Collections.unmodifiableList(new ArrayList<>(erros));
            this.passos = Collections.unmodifiableList(new ArrayList<>(passos));
            this.tabela = tabela;
        }

        public boolean isSucesso() {
            return sucesso;
        }

        public NoSintatico getRaiz() {
            return raiz;
        }

        public List<ErroSintatico> getErros() {
            return erros;
        }

        public List<PassoExecucaoSLR> getPassos() {
            return passos;
        }

        public TabelaSLR getTabela() {
            return tabela;
        }
    }

    public ParserSLR() {
        Gramatica g = Gramatica.criarGramaticaMiniPascal();
        this.tabela = new TabelaSLR(g);
    }

    public ParserSLR(TabelaSLR tabela) {
        this.tabela = tabela;
    }

    public TabelaSLR getTabela() {
        return tabela;
    }

    /**
     * Mapeia um Token do analisador léxico para o nome do terminal correspondente na gramática.
     */
    public static String mapearTokenParaTerminal(Token t) {
        if (t == null || t.getTipo() == TipoToken.EOF) {
            return Gramatica.SINAL_FIM;
        }

        TipoToken tipo = t.getTipo();
        String lexema = t.getLexema();

        switch (tipo) {
            case IDENTIFICADOR:
                return "ident";
            case NUMERO_INTEIRO:
            case NUMERO_REAL:
                return "numero";
            case CONSTANTE_STRING:
                return "string_literal";
            case CONSTANTE_CHAR:
                return "char_literal";
            default:
                return lexema.toLowerCase();
        }
    }

    /**
     * Executa a análise sintática SLR(1) sobre a sequência de tokens fornecida.
     */
    public ResultadoParser analisar(List<Token> tokensEntrada) {
        List<Token> tokens = new ArrayList<>(tokensEntrada);
        // Garante que o último token seja EOF
        if (tokens.isEmpty() || tokens.get(tokens.size() - 1).getTipo() != TipoToken.EOF) {
            int ultimaLinha = tokens.isEmpty() ? 1 : tokens.get(tokens.size() - 1).getLinha();
            int ultimaCol = tokens.isEmpty() ? 1 : tokens.get(tokens.size() - 1).getColuna() + 1;
            tokens.add(new Token("$", TipoToken.EOF, ultimaLinha, ultimaCol, null));
        }

        Deque<Integer> pilhaEstados = new ArrayDeque<>();
        Deque<NoSintatico> pilhaSimbolos = new ArrayDeque<>();
        List<PassoExecucaoSLR> passos = new ArrayList<>();
        List<ErroSintatico> erros = new ArrayList<>();

        pilhaEstados.push(0);

        int ip = 0;
        int maxPassos = 100000; // Proteção contra laços infinitos em caso de gramática anômala
        int numPasso = 1;

        while (ip < tokens.size() && numPasso <= maxPassos) {
            int estadoAtual = pilhaEstados.peek();
            Token tokenAtual = tokens.get(ip);

            // Verifica se o próprio token já é um erro léxico
            if (tokenAtual.ehErro()) {
                erros.add(new ErroSintatico(tokenAtual.getLinha(), tokenAtual.getColuna(),
                        tokenAtual.getLexema(), Collections.emptyList(),
                        "Erro léxico não resolvido: " + tokenAtual.getMensagemErro()));
                return new ResultadoParser(false, null, erros, passos, tabela);
            }

            String terminal = mapearTokenParaTerminal(tokenAtual);
            AcaoSLR acao = tabela.obterAcao(estadoAtual, terminal);

            // Monta representação visual das pilhas (ambas da base -> topo)
            StringBuilder sbEstados = new StringBuilder("[");
            Iterator<Integer> itEstados = pilhaEstados.descendingIterator();
            while (itEstados.hasNext()) {
                sbEstados.append(itEstados.next());
                if (itEstados.hasNext()) sbEstados.append(", ");
            }
            sbEstados.append("]");

            StringBuilder sbSimbolos = new StringBuilder("[");
            Iterator<NoSintatico> itSimbolos = pilhaSimbolos.descendingIterator();
            while (itSimbolos.hasNext()) {
                sbSimbolos.append(itSimbolos.next().getTexto());
                if (itSimbolos.hasNext()) sbSimbolos.append(", ");
            }
            sbSimbolos.append("]");

            String descAcao;
            if (acao.ehReduce() && acao.getProducao() != null) {
                descAcao = acao.toString() + ": " + acao.getProducao().toString();
            } else if (acao.ehAccept()) {
                descAcao = "acc (ACEITO)";
            } else {
                descAcao = acao.toString();
            }

            passos.add(new PassoExecucaoSLR(numPasso++, sbEstados.toString(), sbSimbolos.toString(),
                    tokenAtual.getLexema() + " (" + terminal + ")", descAcao));

            if (acao.ehShift()) {
                int proximoEstado = acao.getValor();
                pilhaEstados.push(proximoEstado);
                pilhaSimbolos.push(new NoSintatico(SimboloGramatical.terminal(terminal), tokenAtual));
                ip++;
            } else if (acao.ehReduce()) {
                Producao p = acao.getProducao();
                List<NoSintatico> filhos = new ArrayList<>();

                int tamanhoProducao = p.getTamanho();
                for (int i = 0; i < tamanhoProducao; i++) {
                    pilhaEstados.pop();
                    filhos.add(0, pilhaSimbolos.pop());
                }

                int estadoBase = pilhaEstados.peek();
                String naoTerminal = p.getCabeca().getNome();
                Integer proximoEstado = tabela.obterDesvio(estadoBase, naoTerminal);

                if (proximoEstado == null) {
                    erros.add(new ErroSintatico(tokenAtual.getLinha(), tokenAtual.getColuna(),
                            tokenAtual.getLexema(), Collections.emptyList(),
                            "Falha de desvio (GOTO) para não-terminal " + naoTerminal + " no estado " + estadoBase));
                    return new ResultadoParser(false, null, erros, passos, tabela);
                }

                pilhaEstados.push(proximoEstado);
                pilhaSimbolos.push(new NoSintatico(p, filhos));
            } else if (acao.ehAccept()) {
                NoSintatico raiz = pilhaSimbolos.isEmpty() ? null : pilhaSimbolos.peek();
                return new ResultadoParser(true, raiz, erros, passos, tabela);
            } else {
                // Erro Sintático
                List<String> esperados = tabela.obterTerminaisEsperados(estadoAtual);
                String msg = "Token inesperado '" + tokenAtual.getLexema() + "'";
                erros.add(new ErroSintatico(tokenAtual.getLinha(), tokenAtual.getColuna(),
                        tokenAtual.getLexema(), esperados, msg));
                return new ResultadoParser(false, null, erros, passos, tabela);
            }
        }

        if (numPasso > maxPassos) {
            erros.add(new ErroSintatico(1, 1, "", Collections.emptyList(),
                    "Limite de passos do analisador sintático excedido"));
        }

        return new ResultadoParser(false, null, erros, passos, tabela);
    }
}
