/**
 * Gramática Livre de Contexto e Gerador da Tabela SLR(1) para MiniPascal no Frontend Web.
 */

export const EPSILON = 'ε';
export const SINAL_FIM = '$';

export class Producao {
  constructor(id, cabeca, corpo) {
    this.id = id;
    this.cabeca = cabeca; // string (ex: "PROG")
    this.corpo = corpo;   // array de strings (ex: ["program", "ident", ";", "BLOCO", "."])
  }

  ehVazia() {
    return this.corpo.length === 0;
  }

  toString() {
    return `${this.cabeca} -> ${this.corpo.length === 0 ? 'ε' : this.corpo.join(' ')}`;
  }
}

export class ItemLR {
  constructor(producao, ponto) {
    this.producao = producao;
    this.ponto = ponto;
    this.key = `${producao.id}@${ponto}`;
  }

  ehCompleto() {
    return this.ponto === this.producao.corpo.length;
  }

  getProximoSimbolo() {
    if (this.ehCompleto()) return null;
    return this.producao.corpo[this.ponto];
  }

  avancar() {
    return new ItemLR(this.producao, this.ponto + 1);
  }
}

export class GramaticaSLR {
  constructor() {
    this.producoes = [];
    this.naoTerminais = new Set();
    this.terminais = new Set([SINAL_FIM]);
    this.conjuntoFirst = new Map();
    this.conjuntoFollow = new Map();

    this.construirGramatica();
    this.calcularFirst();
    this.calcularFollow();
  }

  adicionarProducao(cabeca, corpo) {
    this.naoTerminais.add(cabeca);
    const corpoArray = (!corpo || (corpo.length === 1 && corpo[0] === EPSILON)) ? [] : corpo;
    for (const s of corpoArray) {
      const ehNT = /^[A-Z]/.test(s);
      if (ehNT) {
        this.naoTerminais.add(s);
      } else {
        this.terminais.add(s);
      }
    }
    const p = new Producao(this.producoes.length, cabeca, corpoArray);
    this.producoes.push(p);
    return p;
  }

  construirGramatica() {
    // 0. Gramática aumentada
    this.adicionarProducao("PROG'", ["PROG"]);

    // 1. Programa principal
    this.adicionarProducao("PROG", ["program", "ident", ";", "BLOCO", "."]);

    // 2. Bloco com seções de declarações e corpo
    this.adicionarProducao("BLOCO", ["SECOES_DECL", "CORPO"]);

    this.adicionarProducao("SECOES_DECL", ["DECL_CONST_BLOCO", "SECOES_DECL"]);
    this.adicionarProducao("SECOES_DECL", ["DECL_VAR_BLOCO", "SECOES_DECL"]);
    this.adicionarProducao("SECOES_DECL", ["DECL_PROC_BLOCO", "SECOES_DECL"]);
    this.adicionarProducao("SECOES_DECL", [EPSILON]);

    // Constantes
    this.adicionarProducao("DECL_CONST_BLOCO", ["const", "SECAO_CONSTS"]);
    this.adicionarProducao("SECAO_CONSTS", ["ident", "=", "EXPR", ";", "SECAO_CONSTS"]);
    this.adicionarProducao("SECAO_CONSTS", ["ident", ":=", "EXPR", ";", "SECAO_CONSTS"]);
    this.adicionarProducao("SECAO_CONSTS", ["ident", "=", "EXPR", ";"]);
    this.adicionarProducao("SECAO_CONSTS", ["ident", ":=", "EXPR", ";"]);

    // Variáveis
    this.adicionarProducao("DECL_VAR_BLOCO", ["var", "SECAO_VARS"]);
    this.adicionarProducao("SECAO_VARS", ["DEC_VAR", ";", "SECAO_VARS"]);
    this.adicionarProducao("SECAO_VARS", ["DEC_VAR", ";"]);

    this.adicionarProducao("DEC_VAR", ["LISTA_ID", ":", "TIPO"]);

    this.adicionarProducao("LISTA_ID", ["ident", ",", "LISTA_ID"]);
    this.adicionarProducao("LISTA_ID", ["ident"]);

    // Tipos
    this.adicionarProducao("TIPO", ["integer"]);
    this.adicionarProducao("TIPO", ["real"]);
    this.adicionarProducao("TIPO", ["char"]);
    this.adicionarProducao("TIPO", ["string"]);
    this.adicionarProducao("TIPO", ["boolean"]);

    // Procedimentos
    this.adicionarProducao("DECL_PROC_BLOCO", ["procedure", "ident", "PALIST", ";", "BLOCO", ";"]);
    this.adicionarProducao("DECL_PROC_BLOCO", ["proc", "ident", "PALIST", ";", "BLOCO", ";"]);

    this.adicionarProducao("PALIST", ["(", "LISTA_PARAMS", ")"]);
    this.adicionarProducao("PALIST", [EPSILON]);

    this.adicionarProducao("LISTA_PARAMS", ["SECAO_PARAM", ";", "LISTA_PARAMS"]);
    this.adicionarProducao("LISTA_PARAMS", ["SECAO_PARAM"]);

    this.adicionarProducao("SECAO_PARAM", ["var", "LISTA_ID", ":", "TIPO"]);
    this.adicionarProducao("SECAO_PARAM", ["LISTA_ID", ":", "TIPO"]);

    // Corpo e comandos
    this.adicionarProducao("CORPO", ["begin", "LISTA_COMANDOS", "end"]);

    this.adicionarProducao("LISTA_COMANDOS", ["COMANDO", ";", "LISTA_COMANDOS"]);
    this.adicionarProducao("LISTA_COMANDOS", ["COMANDO", ";"]);
    this.adicionarProducao("LISTA_COMANDOS", ["COMANDO"]);

    // Comandos
    this.adicionarProducao("COMANDO", ["ident", ":=", "EXPR"]);
    this.adicionarProducao("COMANDO", ["ident", "(", "LISTA_ARGS", ")"]);
    this.adicionarProducao("COMANDO", ["ident"]);
    this.adicionarProducao("COMANDO", ["if", "EXPR", "then", "COMANDO", "else", "COMANDO"]);
    this.adicionarProducao("COMANDO", ["if", "EXPR", "then", "COMANDO"]);
    this.adicionarProducao("COMANDO", ["while", "EXPR", "do", "COMANDO"]);
    this.adicionarProducao("COMANDO", ["repeat", "LISTA_COMANDOS", "until", "EXPR"]);
    this.adicionarProducao("COMANDO", ["for", "ident", ":=", "EXPR", "to", "EXPR", "do", "COMANDO"]);
    this.adicionarProducao("COMANDO", ["for", "ident", "=", "EXPR", "to", "EXPR", "do", "COMANDO"]);
    this.adicionarProducao("COMANDO", ["for", "ident", ":=", "EXPR", "downto", "EXPR", "do", "COMANDO"]);
    this.adicionarProducao("COMANDO", ["for", "ident", "=", "EXPR", "downto", "EXPR", "do", "COMANDO"]);
    this.adicionarProducao("COMANDO", ["for", "ident", ":=", "EXPR", "dowto", "EXPR", "do", "COMANDO"]);
    this.adicionarProducao("COMANDO", ["for", "ident", "=", "EXPR", "dowto", "EXPR", "do", "COMANDO"]);
    this.adicionarProducao("COMANDO", ["begin", "LISTA_COMANDOS", "end"]);

    this.adicionarProducao("LISTA_ARGS", ["EXPR", ",", "LISTA_ARGS"]);
    this.adicionarProducao("LISTA_ARGS", ["EXPR"]);

    // Expressões
    this.adicionarProducao("EXPR", ["SIEXPR", "OP_REL", "SIEXPR"]);
    this.adicionarProducao("EXPR", ["SIEXPR"]);

    this.adicionarProducao("OP_REL", ["="]);
    this.adicionarProducao("OP_REL", ["<>"]);
    this.adicionarProducao("OP_REL", ["<"]);
    this.adicionarProducao("OP_REL", ["<="]);
    this.adicionarProducao("OP_REL", [">"]);
    this.adicionarProducao("OP_REL", [">="]);

    this.adicionarProducao("SIEXPR", ["SIEXPR", "+", "TERMO"]);
    this.adicionarProducao("SIEXPR", ["SIEXPR", "-", "TERMO"]);
    this.adicionarProducao("SIEXPR", ["SIEXPR", "or", "TERMO"]);
    this.adicionarProducao("SIEXPR", ["+", "TERMO"]);
    this.adicionarProducao("SIEXPR", ["-", "TERMO"]);
    this.adicionarProducao("SIEXPR", ["TERMO"]);

    this.adicionarProducao("TERMO", ["TERMO", "*", "FATOR"]);
    this.adicionarProducao("TERMO", ["TERMO", "/", "FATOR"]);
    this.adicionarProducao("TERMO", ["TERMO", "div", "FATOR"]);
    this.adicionarProducao("TERMO", ["TERMO", "mod", "FATOR"]);
    this.adicionarProducao("TERMO", ["TERMO", "and", "FATOR"]);
    this.adicionarProducao("TERMO", ["FATOR"]);

    this.adicionarProducao("FATOR", ["not", "FATOR"]);
    this.adicionarProducao("FATOR", ["numero"]);
    this.adicionarProducao("FATOR", ["ident"]);
    this.adicionarProducao("FATOR", ["string_literal"]);
    this.adicionarProducao("FATOR", ["char_literal"]);
    this.adicionarProducao("FATOR", ["(", "EXPR", ")"]);
  }

  getFirst(simbolo) {
    if (!this.naoTerminais.has(simbolo)) {
      return new Set([simbolo]);
    }
    return this.conjuntoFirst.get(simbolo) || new Set();
  }

  getFirstSequencia(seq) {
    const res = new Set();
    if (!seq || seq.length === 0) {
      res.add(EPSILON);
      return res;
    }

    let todosEpsilon = true;
    for (const s of seq) {
      const f = this.getFirst(s);
      for (const t of f) {
        if (t !== EPSILON) res.add(t);
      }
      if (!f.has(EPSILON)) {
        todosEpsilon = false;
        break;
      }
    }
    if (todosEpsilon) res.add(EPSILON);
    return res;
  }

  calcularFirst() {
    for (const nt of this.naoTerminais) {
      this.conjuntoFirst.set(nt, new Set());
    }

    let mudou = true;
    while (mudou) {
      mudou = false;
      for (const p of this.producoes) {
        const firstCabeca = this.conjuntoFirst.get(p.cabeca);
        const tamAntes = firstCabeca.size;

        if (p.ehVazia()) {
          firstCabeca.add(EPSILON);
        } else {
          let todosEpsilon = true;
          for (const s of p.corpo) {
            const f = this.getFirst(s);
            for (const t of f) {
              if (t !== EPSILON) firstCabeca.add(t);
            }
            if (!f.has(EPSILON)) {
              todosEpsilon = false;
              break;
            }
          }
          if (todosEpsilon) firstCabeca.add(EPSILON);
        }

        if (firstCabeca.size > tamAntes) mudou = true;
      }
    }
  }

  calcularFollow() {
    for (const nt of this.naoTerminais) {
      this.conjuntoFollow.set(nt, new Set());
    }

    this.conjuntoFollow.get("PROG'").add(SINAL_FIM);

    let mudou = true;
    while (mudou) {
      mudou = false;
      for (const p of this.producoes) {
        const cabeca = p.cabeca;
        const corpo = p.corpo;

        for (let i = 0; i < corpo.length; i++) {
          const b = corpo[i];
          if (this.naoTerminais.has(b)) {
            const followB = this.conjuntoFollow.get(b);
            const tamAntes = followB.size;

            const beta = corpo.slice(i + 1);
            const firstBeta = this.getFirstSequencia(beta);

            for (const t of firstBeta) {
              if (t !== EPSILON) followB.add(t);
            }

            if (firstBeta.has(EPSILON)) {
              for (const t of this.conjuntoFollow.get(cabeca)) {
                followB.add(t);
              }
            }

            if (followB.size > tamAntes) mudou = true;
          }
        }
      }
    }
  }
}
