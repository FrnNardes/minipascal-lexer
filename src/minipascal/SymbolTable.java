package minipascal;

import java.util.ArrayList;
import java.util.List;

/**
 * Tabela de símbolos implementada como TABELA HASH com encadeamento (listas ligadas),
 * sem uso de java.util.HashMap, para que a estrutura de dados e as funções de
 * manipulação fiquem explícitas (exigência do enunciado, opção "b").
 *
 * A tabela de palavras reservadas faz parte da tabela de símbolos: ela é
 * inicializada UMA ÚNICA VEZ no construtor (método inicializarPalavrasReservadas).
 *
 * Busca/inserção em tempo médio O(1) (fator de carga mantido <= 0,75 por rehash).
 * Como Pascal não diferencia maiúsculas de minúsculas, a chave é sempre o lexema em minúsculas.
 */
public class SymbolTable {

    /** Entrada (nó da lista encadeada de um bucket). */
    public static class Entrada {
        private final String chave;        // lexema normalizado (minúsculas)
        private final TipoToken tipo;      // categoria do símbolo
        private final boolean reservada;   // true = palavra reservada / operador por extenso
        private final int primeiraLinha;   // linha da 1ª ocorrência (identificadores)
        private int ocorrencias;
        private Entrada proximo;

        Entrada(String chave, TipoToken tipo, boolean reservada, int primeiraLinha) {
            this.chave = chave;
            this.tipo = tipo;
            this.reservada = reservada;
            this.primeiraLinha = primeiraLinha;
            this.ocorrencias = reservada ? 0 : 1;
        }

        public String getChave() { return chave; }
        public TipoToken getTipo() { return tipo; }
        public boolean ehReservada() { return reservada; }
        public int getPrimeiraLinha() { return primeiraLinha; }
        public int getOcorrencias() { return ocorrencias; }
    }

    private static final int CAPACIDADE_INICIAL = 64;
    private static final double FATOR_CARGA_MAX = 0.75;

    private Entrada[] baldes;
    private int tamanho;

    // Palavras reservadas da especificação (item 10 do enunciado).
    private static final String[] PALAVRAS_RESERVADAS = {
        "ABSOLUTE", "ARRAY", "BEGIN", "BOOLEAN", "CASE", "CHAR", "CONST", "DIV", "DO", "DOWTO", "DOWNTO", "ELSE",
        "END", "EXTERNAL", "FILE", "FOR", "FORWARD", "FUNC", "FUNCTION", "GOTO", "IF",
        "IMPLEMENTATION", "INTEGER", "INTERFACE", "INTERRUPT", "LABEL", "MAIN", "NIL", "NIT",
        "OF", "PACKED", "PROC", "PROCEDURE", "PROGRAM", "REAL", "RECORD", "REPEAT", "SET", "SHL", "SHR",
        "STRING", "THEN", "TO", "TYPE", "UNIT", "UNTIL", "USES", "VAR", "WHILE", "WITH", "XOR"
    };

    public SymbolTable() {
        baldes = new Entrada[CAPACIDADE_INICIAL];
        tamanho = 0;
        inicializarPalavrasReservadas();
    }

    /** Carrega palavras reservadas e operadores por extenso. Executada uma única vez. */
    private void inicializarPalavrasReservadas() {
        for (String p : PALAVRAS_RESERVADAS) {
            inserirInterno(p.toLowerCase(), TipoToken.PALAVRA_RESERVADA, true, 0);
        }
        inserirInterno("mod", TipoToken.OPERADOR_ARITMETICO, true, 0);
        inserirInterno("and", TipoToken.OPERADOR_LOGICO, true, 0);
        inserirInterno("or", TipoToken.OPERADOR_LOGICO, true, 0);
        inserirInterno("not", TipoToken.OPERADOR_LOGICO, true, 0);
    }

    /** Função de hash polinomial (base 31) sobre a chave. */
    private int hash(String chave, int capacidade) {
        int h = 0;
        for (int i = 0; i < chave.length(); i++) {
            h = 31 * h + chave.charAt(i);
        }
        return (h & 0x7fffffff) % capacidade;
    }

    /** Busca um lexema (case-insensitive). Retorna null se não existir. */
    public Entrada buscar(String lexema) {
        String chave = lexema.toLowerCase();
        for (Entrada e = baldes[hash(chave, baldes.length)]; e != null; e = e.proximo) {
            if (e.chave.equals(chave)) return e;
        }
        return null;
    }

    /**
     * Registra uma ocorrência de identificador: insere se novo; se já existir,
     * apenas incrementa o contador de ocorrências. (Decisão de projeto: quem
     * insere identificadores é o analisador LÉXICO.)
     */
    public Entrada registrarIdentificador(String lexema, int linha) {
        Entrada e = buscar(lexema);
        if (e != null) {
            e.ocorrencias++;
            return e;
        }
        return inserirInterno(lexema.toLowerCase(), TipoToken.IDENTIFICADOR, false, linha);
    }

    private Entrada inserirInterno(String chave, TipoToken tipo, boolean reservada, int linha) {
        if ((tamanho + 1.0) / baldes.length > FATOR_CARGA_MAX) rehash();
        int i = hash(chave, baldes.length);
        Entrada novo = new Entrada(chave, tipo, reservada, linha);
        novo.proximo = baldes[i];
        baldes[i] = novo;
        tamanho++;
        return novo;
    }

    /** Dobra a capacidade e redistribui as entradas. */
    private void rehash() {
        Entrada[] antigos = baldes;
        baldes = new Entrada[antigos.length * 2];
        for (Entrada cabeca : antigos) {
            for (Entrada e = cabeca; e != null; ) {
                Entrada prox = e.proximo;
                int i = hash(e.chave, baldes.length);
                e.proximo = baldes[i];
                baldes[i] = e;
                e = prox;
            }
        }
    }

    public int tamanho() { return tamanho; }

    /** Lista todas as entradas que NÃO são reservadas (os identificadores do programa). */
    public List<Entrada> listarIdentificadores() {
        List<Entrada> lista = new ArrayList<>();
        for (Entrada cabeca : baldes) {
            for (Entrada e = cabeca; e != null; e = e.proximo) {
                if (!e.reservada) lista.add(e);
            }
        }
        lista.sort((a, b) -> a.chave.compareTo(b.chave));
        return lista;
    }
}
