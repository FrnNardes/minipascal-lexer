import { SymbolTable } from './SymbolTable.js';

export const Estados = {
  Q0: 'Q0',
  ID: 'ID',
  INT: 'INT',
  REAL_PONTO: 'REAL_PONTO',
  REAL_FRAC: 'REAL_FRAC',
  EXP_E: 'EXP_E',
  EXP_SINAL: 'EXP_SINAL',
  EXP_DIG: 'EXP_DIG',
  MENOR: 'MENOR',
  MENOR_IGUAL: 'MENOR_IGUAL',
  DIFERENTE: 'DIFERENTE',
  MAIOR: 'MAIOR',
  MAIOR_IGUAL: 'MAIOR_IGUAL',
  IGUAL: 'IGUAL',
  DOIS_PONTOS: 'DOIS_PONTOS',
  ATRIB: 'ATRIB',
  MAIS: 'MAIS',
  MENOS: 'MENOS',
  ASTERISCO: 'ASTERISCO',
  BARRA: 'BARRA',
  COMENT: 'COMENT',
  COMENT_AST: 'COMENT_AST',
  COMENT_FIM: 'COMENT_FIM',
  STR_CORPO: 'STR_CORPO',
  STR_FIM: 'STR_FIM',
  CHR_ABRE: 'CHR_ABRE',
  CHR_CORPO: 'CHR_CORPO',
  CHR_FIM: 'CHR_FIM',
  ABRE_PAR: 'ABRE_PAR',
  FECHA_PAR: 'FECHA_PAR',
  VIRGULA: 'VIRGULA',
  PONTO_VIRGULA: 'PONTO_VIRGULA',
  PONTO: 'PONTO'
};

const ESTADOS_FINAIS = new Set([
  Estados.ID, Estados.INT, Estados.REAL_FRAC, Estados.EXP_DIG,
  Estados.MENOR, Estados.MENOR_IGUAL, Estados.DIFERENTE, Estados.MAIOR, Estados.MAIOR_IGUAL, Estados.IGUAL,
  Estados.DOIS_PONTOS, Estados.ATRIB, Estados.MAIS, Estados.MENOS, Estados.ASTERISCO, Estados.BARRA,
  Estados.COMENT_FIM, Estados.STR_FIM, Estados.CHR_FIM, Estados.ABRE_PAR, Estados.FECHA_PAR,
  Estados.VIRGULA, Estados.PONTO_VIRGULA, Estados.PONTO
]);

function tokenDoEstado(e) {
  switch (e) {
    case Estados.ID: return 'IDENTIFICADOR';
    case Estados.INT: return 'NUMERO_INTEIRO';
    case Estados.REAL_FRAC:
    case Estados.EXP_DIG: return 'NUMERO_REAL';
    case Estados.MENOR:
    case Estados.MENOR_IGUAL:
    case Estados.DIFERENTE:
    case Estados.MAIOR:
    case Estados.MAIOR_IGUAL:
    case Estados.IGUAL: return 'OPERADOR_RELACIONAL';
    case Estados.MAIS:
    case Estados.MENOS:
    case Estados.ASTERISCO:
    case Estados.BARRA: return 'OPERADOR_ARITMETICO';
    case Estados.DOIS_PONTOS:
    case Estados.ABRE_PAR:
    case Estados.FECHA_PAR:
    case Estados.VIRGULA:
    case Estados.PONTO_VIRGULA: return 'SIMBOLO_ESPECIAL';
    case Estados.ATRIB: return 'ATRIBUICAO';
    case Estados.PONTO: return 'FIM';
    case Estados.STR_FIM: return 'CONSTANTE_STRING';
    case Estados.CHR_FIM: return 'CONSTANTE_CHAR';
    case Estados.COMENT_FIM: return 'COMENTARIO';
    default: return null;
  }
}

function ehLetra(c) { return c === '_' || (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z'); }
function ehDigito(c) { return c >= '0' && c <= '9'; }
function ehQuebra(c) { return c === '\n' || c === '\r'; }

function transicao(e, c) {
  switch (e) {
    case Estados.Q0:
      if (ehLetra(c)) return Estados.ID;
      if (ehDigito(c)) return Estados.INT;
      switch (c) {
        case '<': return Estados.MENOR;
        case '>': return Estados.MAIOR;
        case '=': return Estados.IGUAL;
        case ':': return Estados.DOIS_PONTOS;
        case '+': return Estados.MAIS;
        case '-': return Estados.MENOS;
        case '*': return Estados.ASTERISCO;
        case '/': return Estados.BARRA;
        case '(': return Estados.ABRE_PAR;
        case ')': return Estados.FECHA_PAR;
        case '[': return Estados.ABRE_PAR;
        case ']': return Estados.FECHA_PAR;
        case ',': return Estados.VIRGULA;
        case ';': return Estados.PONTO_VIRGULA;
        case '.': return Estados.PONTO;
        case '"': return Estados.STR_CORPO;
        case '\'': return Estados.CHR_ABRE;
        default: return null;
      }
    case Estados.ID:
      return (ehLetra(c) || ehDigito(c)) ? Estados.ID : null;
    case Estados.INT:
      if (ehDigito(c)) return Estados.INT;
      if (c === '.') return Estados.REAL_PONTO;
      if (c === 'e' || c === 'E') return Estados.EXP_E;
      return null;
    case Estados.REAL_PONTO:
      return ehDigito(c) ? Estados.REAL_FRAC : null;
    case Estados.REAL_FRAC:
      if (ehDigito(c)) return Estados.REAL_FRAC;
      if (c === 'e' || c === 'E') return Estados.EXP_E;
      return null;
    case Estados.EXP_E:
      if (c === '+' || c === '-') return Estados.EXP_SINAL;
      return ehDigito(c) ? Estados.EXP_DIG : null;
    case Estados.EXP_SINAL:
      return ehDigito(c) ? Estados.EXP_DIG : null;
    case Estados.EXP_DIG:
      return ehDigito(c) ? Estados.EXP_DIG : null;
    case Estados.MENOR:
      if (c === '=') return Estados.MENOR_IGUAL;
      if (c === '>') return Estados.DIFERENTE;
      return null;
    case Estados.MAIOR:
      return c === '=' ? Estados.MAIOR_IGUAL : null;
    case Estados.DOIS_PONTOS:
      return c === '=' ? Estados.ATRIB : null;
    case Estados.BARRA:
      return c === '*' ? Estados.COMENT : null;
    case Estados.COMENT:
      return c === '*' ? Estados.COMENT_AST : Estados.COMENT;
    case Estados.COMENT_AST:
      if (c === '/') return Estados.COMENT_FIM;
      return c === '*' ? Estados.COMENT_AST : Estados.COMENT;
    case Estados.STR_CORPO:
      if (c === '"') return Estados.STR_FIM;
      return ehQuebra(c) ? null : Estados.STR_CORPO;
    case Estados.CHR_ABRE:
      return (c === '\'' || ehQuebra(c)) ? null : Estados.CHR_CORPO;
    case Estados.CHR_CORPO:
      return c === '\'' ? Estados.CHR_FIM : null;
    default:
      return null;
  }
}

export class LexerEngine {
  constructor(fonte) {
    this.fonte = fonte || '';
    this.tabela = new SymbolTable();
    this.pos = 0;
    this.linha = 1;
    this.coluna = 1;
    this.TAMANHO_MAX_IDENTIFICADOR = 32;
  }

  avancarAte(novaPos) {
    while (this.pos < novaPos) {
      const c = this.fonte.charAt(this.pos++);
      if (c === '\n') {
        this.linha++;
        this.coluna = 1;
      } else if (c !== '\r') {
        this.coluna++;
      }
    }
  }

  saltarBrancos() {
    while (this.pos < this.fonte.length && /\s/.test(this.fonte.charAt(this.pos))) {
      this.avancarAte(this.pos + 1);
    }
  }

  analisarTodos() {
    const tokens = [];
    const erros = [];
    const traceAFD = [];

    const inicioTempo = performance.now();

    while (this.pos < this.fonte.length) {
      this.saltarBrancos();
      if (this.pos >= this.fonte.length) break;

      const inicio = this.pos, linIni = this.linha, colIni = this.coluna;

      let atual = Estados.Q0;
      let ultimoFinal = null;
      let posUltimoFinal = -1;
      let p = this.pos;
      const caminho = [Estados.Q0];

      while (p < this.fonte.length) {
        const char = this.fonte.charAt(p);
        const prox = transicao(atual, char);
        if (!prox) break;
        atual = prox;
        caminho.push(atual);
        p++;
        if (ESTADOS_FINAIS.has(atual)) {
          ultimoFinal = atual;
          posUltimoFinal = p;
        }
      }

      if (atual === Estados.COMENT || atual === Estados.COMENT_AST) {
        this.avancarAte(this.fonte.length);
        const tokErro = {
          lexema: '/*',
          tipo: 'ERRO_LEXICO',
          linha: linIni,
          coluna: colIni,
          mensagemErro: 'comentário de bloco não fechado (faltou "*/")',
          caminho
        };
        tokens.push(tokErro);
        erros.push(tokErro);
        traceAFD.push(tokErro);
        break;
      }

      if (!ultimoFinal) {
        const tokErro = this.tratarErro(atual, inicio, p, linIni, colIni, caminho);
        tokens.push(tokErro);
        erros.push(tokErro);
        traceAFD.push(tokErro);
        continue;
      }

      const lexema = this.fonte.substring(inicio, posUltimoFinal);
      this.avancarAte(posUltimoFinal);

      // Comentário completo: não vai para a listagem final de tokens de saída (.txt),
      // MAS é incluído no traceAFD para ser animado no autômato!
      if (ultimoFinal === Estados.COMENT_FIM) {
        traceAFD.push({
          lexema,
          tipo: 'COMENTARIO',
          linha: linIni,
          coluna: colIni,
          caminho: ['Q0', 'COMENT_FIM']
        });
        continue;
      }

      let tipo = tokenDoEstado(ultimoFinal);

      if ((tipo === 'NUMERO_INTEIRO' || tipo === 'NUMERO_REAL') &&
          this.pos < this.fonte.length &&
          (ehLetra(this.fonte.charAt(this.pos)) || ehDigito(this.fonte.charAt(this.pos)))) {
        let fim = this.pos;
        while (fim < this.fonte.length && (ehLetra(this.fonte.charAt(fim)) || ehDigito(this.fonte.charAt(fim)))) fim++;
        const ruim = this.fonte.substring(inicio, fim);
        this.avancarAte(fim);
        const tokErro = {
          lexema: ruim,
          tipo: 'ERRO_LEXICO',
          linha: linIni,
          coluna: colIni,
          mensagemErro: 'número mal formado',
          caminho
        };
        tokens.push(tokErro);
        erros.push(tokErro);
        traceAFD.push(tokErro);
        continue;
      }

      if (ultimoFinal === Estados.ID) {
        if (lexema.length > this.TAMANHO_MAX_IDENTIFICADOR) {
          const tokErro = {
            lexema,
            tipo: 'ERRO_LEXICO',
            linha: linIni,
            coluna: colIni,
            mensagemErro: `identificador excede ${this.TAMANHO_MAX_IDENTIFICADOR} caracteres`,
            caminho
          };
          tokens.push(tokErro);
          erros.push(tokErro);
          traceAFD.push(tokErro);
          continue;
        }

        const e = this.tabela.buscar(lexema);
        if (e && e.reservada) {
          tipo = e.tipo;
        } else {
          this.tabela.registrarIdentificador(lexema, linIni);
          tipo = 'IDENTIFICADOR';
        }
      }

      const tokenObj = {
        lexema,
        tipo,
        linha: linIni,
        coluna: colIni,
        mensagemErro: null,
        caminho
      };

      tokens.push(tokenObj);
      traceAFD.push(tokenObj);
    }

    const fimTempo = performance.now();

    return {
      tokens,
      erros,
      tabela: this.tabela,
      simbolos: this.tabela.listarIdentificadores(),
      tempoMs: (fimTempo - inicioTempo).toFixed(2),
      traceAFD
    };
  }

  tratarErro(estadoTravou, inicio, fimLido, lin, col, caminho) {
    let msg = '';
    let fim = inicio + 1;

    switch (estadoTravou) {
      case Estados.STR_CORPO:
        fim = fimLido;
        msg = 'constante string não fechada (faltou o " de fechamento na mesma linha)';
        break;
      case Estados.CHR_ABRE:
      case Estados.CHR_CORPO: {
        let q = fimLido;
        while (q < this.fonte.length && !ehQuebra(this.fonte.charAt(q)) && this.fonte.charAt(q) !== '\'') q++;
        fim = (q < this.fonte.length && this.fonte.charAt(q) === '\'') ? q + 1 : q;
        if (fim <= inicio) fim = inicio + 1;
        msg = 'constante char inválida (deve conter exatamente um caractere entre \' \')';
        break;
      }
      default:
        fim = inicio + 1;
        msg = `símbolo desconhecido '${this.fonte.charAt(inicio)}'`;
    }

    const lexema = this.fonte.substring(inicio, fim);
    this.avancarAte(fim);
    return {
      lexema,
      tipo: 'ERRO_LEXICO',
      linha: lin,
      coluna: col,
      mensagemErro: msg,
      caminho
    };
  }
}
