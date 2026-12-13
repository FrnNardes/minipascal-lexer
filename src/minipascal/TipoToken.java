package minipascal;

/**
 * Categorias (tokens) reconhecidas pelo analisador léxico.
 * Conforme o enunciado, NÃO são usados códigos numéricos: cada token é um nome simbólico.
 */
public enum TipoToken {
    PALAVRA_RESERVADA("Palavra reservada"),
    IDENTIFICADOR("Identificador"),
    NUMERO_INTEIRO("Número inteiro"),
    NUMERO_REAL("Número real"),
    OPERADOR_ARITMETICO("Operador aritmético"),
    OPERADOR_RELACIONAL("Operador relacional"),
    OPERADOR_LOGICO("Operador lógico"),
    SIMBOLO_ESPECIAL("Símbolo especial"),
    ATRIBUICAO("Atribuição"),
    FIM("Fim"),
    CONSTANTE_CHAR("Constante char"),
    CONSTANTE_STRING("Constante string"),
    ERRO_LEXICO("Erro léxico"),
    EOF("Fim de arquivo");

    private final String descricao;

    TipoToken(String descricao) { this.descricao = descricao; }

    /** Nome legível (usado na interface gráfica). */
    public String getDescricao() { return descricao; }
}
