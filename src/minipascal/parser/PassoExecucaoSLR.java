package minipascal.parser;

/**
 * Representa um passo de execução do analisador SLR(1) para visualização na interface gráfica.
 */
public class PassoExecucaoSLR {
    private final int numeroPasso;
    private final String pilhaEstados;
    private final String pilhaSimbolos;
    private final String tokenAtual;
    private final String acao;

    public PassoExecucaoSLR(int numeroPasso, String pilhaEstados, String pilhaSimbolos, String tokenAtual, String acao) {
        this.numeroPasso = numeroPasso;
        this.pilhaEstados = pilhaEstados;
        this.pilhaSimbolos = pilhaSimbolos;
        this.tokenAtual = tokenAtual;
        this.acao = acao;
    }

    public int getNumeroPasso() {
        return numeroPasso;
    }

    public String getPilhaEstados() {
        return pilhaEstados;
    }

    public String getPilhaSimbolos() {
        return pilhaSimbolos;
    }

    public String getTokenAtual() {
        return tokenAtual;
    }

    public String getAcao() {
        return acao;
    }

    @Override
    public String toString() {
        return String.format("Passo %-3d | Estados: %-25s | Símbolos: %-25s | Token: %-15s | Ação: %s",
                numeroPasso, pilhaEstados, pilhaSimbolos, tokenAtual, acao);
    }
}
