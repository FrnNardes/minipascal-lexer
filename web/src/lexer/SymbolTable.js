/**
 * Tabela de Símbolos do MiniPascalLexer em JavaScript.
 * Mantém 100% de paridade com a implementação SymbolTable.java
 */
export class SymbolTable {
  constructor() {
    this.tabela = new Map();
    this.PALAVRAS_RESERVADAS = new Set([
      "ABSOLUTE", "ARRAY", "BEGIN", "BOOLEAN", "CASE", "CHAR", "CONST", "DIV", "DO", "DOWTO", "DOWNTO", "ELSE",
      "END", "EXTERNAL", "FILE", "FOR", "FORWARD", "FUNC", "FUNCTION", "GOTO", "IF",
      "IMPLEMENTATION", "INTEGER", "INTERFACE", "INTERRUPT", "LABEL", "MAIN", "NIL", "NIT",
      "OF", "PACKED", "PROC", "PROCEDURE", "PROGRAM", "REAL", "RECORD", "REPEAT", "SET", "SHL", "SHR",
      "STRING", "THEN", "TO", "TYPE", "UNIT", "UNTIL", "USES", "VAR", "WHILE", "WITH", "XOR"
    ]);

    this.inicializar();
  }

  inicializar() {
    for (const p of this.PALAVRAS_RESERVADAS) {
      this.tabela.set(p.toLowerCase(), {
        chave: p.toLowerCase(),
        tipo: 'PALAVRA_RESERVADA',
        reservada: true,
        primeiraLinha: 0,
        ocorrencias: 0
      });
    }

    this.tabela.set('mod', { chave: 'mod', tipo: 'OPERADOR_ARITMETICO', reservada: true, primeiraLinha: 0, ocorrencias: 0 });
    this.tabela.set('and', { chave: 'and', tipo: 'OPERADOR_LOGICO', reservada: true, primeiraLinha: 0, ocorrencias: 0 });
    this.tabela.set('or', { chave: 'or', tipo: 'OPERADOR_LOGICO', reservada: true, primeiraLinha: 0, ocorrencias: 0 });
    this.tabela.set('not', { chave: 'not', tipo: 'OPERADOR_LOGICO', reservada: true, primeiraLinha: 0, ocorrencias: 0 });
  }

  buscar(lexema) {
    const chave = lexema.toLowerCase();
    return this.tabela.get(chave) || null;
  }

  registrarIdentificador(lexema, linha) {
    const chave = lexema.toLowerCase();
    const existente = this.tabela.get(chave);
    if (existente) {
      existente.ocorrencias++;
      return existente;
    }

    const novo = {
      chave,
      tipo: 'IDENTIFICADOR',
      reservada: false,
      primeiraLinha: linha,
      ocorrencias: 1
    };
    this.tabela.set(chave, novo);
    return novo;
  }

  listarIdentificadores() {
    const lista = [];
    for (const entrada of this.tabela.values()) {
      if (!entrada.reservada) {
        lista.push(entrada);
      }
    }
    return lista.sort((a, b) => a.chave.localeCompare(b.chave));
  }
}
