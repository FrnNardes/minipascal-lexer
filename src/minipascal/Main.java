package minipascal;

import java.nio.file.Path;
import java.nio.file.Paths;
import javax.swing.SwingUtilities;

/**
 * Ponto de entrada do Compilador MiniPascal (I e II Unidades).
 *
 * Modos de execução:
 *   - Sem argumentos:
 *         Abre a interface gráfica integrada (Java Swing).
 *
 *   - Linha de comando:
 *         java -jar MiniPascalLexer.jar arquivo.txt [saida_tokens.txt] [--detalhes]
 *
 *   Saída exigida pelo enunciado:
 *         - "OK" se o código estiver correto sintática e semanticamente;
 *         - Mensagens com tipo do erro e linha de ocorrência se houver erro.
 */
public class Main {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            SwingUtilities.invokeLater(() -> new JanelaPrincipal().setVisible(true));
            return;
        }

        boolean modoDetalhado = false;
        String caminhoEntrada = null;
        String caminhoSaida = null;

        for (String arg : args) {
            if (arg.equals("--detalhes") || arg.equals("-v") || arg.equals("--verbose")) {
                modoDetalhado = true;
            } else if (caminhoEntrada == null) {
                caminhoEntrada = arg;
            } else if (caminhoSaida == null) {
                caminhoSaida = arg;
            }
        }

        if (caminhoEntrada == null) {
            System.err.println("Uso: java -jar MiniPascalLexer.jar <arquivo_fonte.txt> [saida_tokens.txt] [--detalhes]");
            System.exit(1);
        }

        Path entrada = Paths.get(caminhoEntrada);
        Path saidaTokens = caminhoSaida != null ? Paths.get(caminhoSaida) : Paths.get(caminhoEntrada + ".saida.txt");

        String fonte = Analisador.lerArquivo(entrada);

        // Executa a compilação completa (Léxico -> Sintático SLR(1) -> Semântico)
        Analisador.CompilacaoResultado resultado = Analisador.compilar(fonte);

        // Grava arquivo de saída léxica de acordo com a exigência da I Unidade
        if (resultado.lexico != null) {
            Analisador.gravarSaida(saidaTokens, resultado.lexico.tokens);
        }

        // Imprime a saída oficial exigida pela disciplina: "OK" ou mensagens de erro com linha
        String saidaOficial = resultado.obterSaidaOficial();
        System.out.println(saidaOficial);

        if (modoDetalhado) {
            System.out.println("\n--------------------------------------------------");
            System.out.println("Relatório Detalhado de Compilação:");
            System.out.println("Arquivo analisado: " + entrada);
            System.out.println("Tokens léxicos reconhecidos: " + (resultado.lexico != null ? resultado.lexico.tokens.size() : 0));
            System.out.println("Arquivo de tokens gravado em: " + saidaTokens);
            if (resultado.sintatico != null) {
                System.out.println("Passos SLR(1) executados: " + resultado.sintatico.getPassos().size());
                System.out.println("Status sintático: " + (resultado.sintatico.isSucesso() ? "VÁLIDO" : "ERRO"));
            }
            if (resultado.semantico != null) {
                System.out.println("Status semântico: " + (resultado.semantico.isSucesso() ? "VÁLIDO" : "ERRO"));
            }
            System.out.println("--------------------------------------------------");
        }

        // Se houver erro, retorna código de saída diferente de zero
        if (!resultado.isSucessoGeral()) {
            System.exit(1);
        }
    }
}
