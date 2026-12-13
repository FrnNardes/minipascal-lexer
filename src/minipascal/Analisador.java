package minipascal;

import minipascal.parser.ErroSintatico;
import minipascal.parser.ParserSLR;
import minipascal.semantic.AnalisadorSemantico;
import minipascal.semantic.ErroSemantico;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Funções utilitárias da pipeline de compilação do MiniPascal:
 * Análise Léxica (AFD), Análise Sintática (SLR(1)) e Análise Semântica.
 */
public final class Analisador {
    private Analisador() {}

    /** Resultado léxico (mantido para compatibilidade total com a I Unidade). */
    public static class Resultado {
        public final List<Token> tokens = new ArrayList<>();   // sem o EOF
        public final List<Token> erros = new ArrayList<>();
        public final SymbolTable tabela;
        Resultado(SymbolTable t) { tabela = t; }
    }

    /** Resultado completo do compilador: Léxico + Sintático + Semântico. */
    public static class CompilacaoResultado {
        public final Resultado lexico;
        public final ParserSLR.ResultadoParser sintatico;
        public final AnalisadorSemantico.ResultadoSemantico semantico;

        public CompilacaoResultado(Resultado lexico,
                                   ParserSLR.ResultadoParser sintatico,
                                   AnalisadorSemantico.ResultadoSemantico semantico) {
            this.lexico = lexico;
            this.sintatico = sintatico;
            this.semantico = semantico;
        }

        public boolean isSucessoGeral() {
            boolean semErrosLexicos = (lexico == null || lexico.erros.isEmpty());
            boolean sintaticoOk = (sintatico != null && sintatico.isSucesso());
            boolean semanticoOk = (semantico != null && semantico.isSucesso());
            return semErrosLexicos && sintaticoOk && semanticoOk;
        }

        /**
         * Retorna a saída oficial exigida pela disciplina:
         * "OK" se tudo estiver correto, ou as mensagens com tipo do erro e linha.
         */
        public String obterSaidaOficial() {
            if (isSucessoGeral()) {
                return "OK";
            }

            StringBuilder sb = new StringBuilder();

            // 1. Erros Léxicos
            if (lexico != null && !lexico.erros.isEmpty()) {
                for (Token e : lexico.erros) {
                    sb.append(String.format("[ERRO LÉXICO] Linha %d, Coluna %d: %s ['%s']%n",
                            e.getLinha(), e.getColuna(), e.getMensagemErro(), e.getLexema()));
                }
            }

            // 2. Erros Sintáticos
            if (sintatico != null && !sintatico.isSucesso()) {
                for (ErroSintatico e : sintatico.getErros()) {
                    sb.append(e.toString()).append(System.lineSeparator());
                }
            }

            // 3. Erros Semânticos
            if (semantico != null && !semantico.isSucesso()) {
                for (ErroSemantico e : semantico.getErros()) {
                    sb.append(e.toString()).append(System.lineSeparator());
                }
            }

            return sb.toString().trim();
        }
    }

    /** Executa apenas o analisador léxico da I Unidade. */
    public static Resultado analisar(String fonte) {
        Resultado r = new Resultado(new SymbolTable());
        Lexer lexer = new Lexer(fonte, r.tabela);
        Token t;
        while ((t = lexer.proximoToken()).getTipo() != TipoToken.EOF) {
            r.tokens.add(t);
            if (t.ehErro()) r.erros.add(t);
        }
        return r;
    }

    /**
     * Pipeline completa: Léxico -> Sintático SLR(1) -> Semântico.
     */
    public static CompilacaoResultado compilar(String fonte) {
        // 1. Léxico
        Resultado resLexico = analisar(fonte);

        // Se houver erros léxicos graves, ainda tentamos sintático ou paramos
        ParserSLR parser = new ParserSLR();
        ParserSLR.ResultadoParser resSintatico = parser.analisar(resLexico.tokens);

        AnalisadorSemantico.ResultadoSemantico resSemantico = null;
        if (resSintatico.isSucesso() && resSintatico.getRaiz() != null) {
            AnalisadorSemantico semantico = new AnalisadorSemantico();
            resSemantico = semantico.analisar(resSintatico.getRaiz());
        }

        return new CompilacaoResultado(resLexico, resSintatico, resSemantico);
    }

    public static String lerArquivo(Path p) throws IOException {
        return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
    }

    /** Grava a saída: um par {@code <cadeia, token>} por linha. */
    public static void gravarSaida(Path destino, List<Token> tokens) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (Token t : tokens) sb.append(t).append(System.lineSeparator());
        Files.write(destino, sb.toString().getBytes(StandardCharsets.UTF_8));
    }
}
