package minipascal.semantic;

/**
 * Tipos de dados suportados pelo sistema de tipos do MiniPascal.
 */
public enum TipoDado {
    INTEGER("integer"),
    REAL("real"),
    CHAR("char"),
    STRING("string"),
    BOOLEAN("boolean"),
    VOID("void"),
    DESCONHECIDO("desconhecido"),
    ERRO("erro");

    private final String nome;

    TipoDado(String nome) {
        this.nome = nome;
    }

    public String getNome() {
        return nome;
    }

    public static TipoDado aPartirDeTexto(String texto) {
        if (texto == null) return DESCONHECIDO;
        switch (texto.toLowerCase().trim()) {
            case "integer": return INTEGER;
            case "real": return REAL;
            case "char": return CHAR;
            case "string": return STRING;
            case "boolean": return BOOLEAN;
            default: return DESCONHECIDO;
        }
    }

    public boolean ehNumerico() {
        return this == INTEGER || this == REAL;
    }

    /**
     * Verifica se um valor de tipo {@code valor} pode ser atribuído a uma variável deste tipo.
     */
    public boolean ehCompativelAtribuicao(TipoDado valor) {
        if (this == ERRO || valor == ERRO) return true; // Evita cascata de erros
        if (this == valor) return true;
        // Permite atribuição de inteiro para real com promoção automática
        if (this == REAL && valor == INTEGER) return true;
        // Permite atribuição de char para string
        if (this == STRING && valor == CHAR) return true;
        return false;
    }

    @Override
    public String toString() {
        return nome;
    }
}
