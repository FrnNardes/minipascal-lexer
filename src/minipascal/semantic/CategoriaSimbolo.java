package minipascal.semantic;

/**
 * Categoria de um símbolo na tabela de símbolos semântica.
 */
public enum CategoriaSimbolo {
    PROGRAMA("Programa"),
    VARIAVEL("Variável"),
    CONSTANTE("Constante"),
    PARAMETRO_VALOR("Parâmetro por Valor"),
    PARAMETRO_REFERENCIA("Parâmetro por Referência (var)"),
    PROCEDIMENTO("Procedimento");

    private final String descricao;

    CategoriaSimbolo(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
