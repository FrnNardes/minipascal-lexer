import { GramaticaSLR, ItemLR, EPSILON, SINAL_FIM } from './GramaticaSLR.js';

export class NoSintatico {
  constructor(simbolo, token = null, producao = null, filhos = []) {
    this.simbolo = simbolo;
    this.token = token;
    this.producao = producao;
    this.filhos = filhos;

    let l = token ? token.linha : 1;
    let c = token ? token.coluna : 1;
    if (!token && filhos.length > 0) {
      for (const f of filhos) {
        if (f.linha > 0) {
          l = f.linha;
          c = f.coluna;
          break;
        }
      }
    }
    this.linha = l;
    this.coluna = c;
  }

  getTexto() {
    return this.token ? this.token.lexema : this.simbolo;
  }
}

export class TabelaSLR {
  constructor(gramatica) {
    this.gramatica = gramatica;
    this.estados = [];
    this.estadosPorChave = new Map();
    this.transicoes = new Map();
    this.tabelaAcao = new Map();
    this.tabelaDesvio = new Map();

    this.construirColecaoCanonica();
    this.construirTabelaSLR();
  }

  obterAcao(estadoId, terminal) {
    const acoes = this.tabelaAcao.get(estadoId);
    if (!acoes) return { tipo: 'ERROR' };
    return acoes.get(terminal) || { tipo: 'ERROR' };
  }

  obterDesvio(estadoId, naoTerminal) {
    const desvios = this.tabelaDesvio.get(estadoId);
    if (!desvios) return null;
    return desvios.get(naoTerminal) ?? null;
  }

  obterTerminaisEsperados(estadoId) {
    const acoes = this.tabelaAcao.get(estadoId);
    if (!acoes) return [];
    return Array.from(acoes.keys()).sort();
  }

  fecho(itensIniciais) {
    const fechoMap = new Map();
    const fila = [];

    for (const item of itensIniciais) {
      fechoMap.set(item.key, item);
      fila.push(item);
    }

    while (fila.length > 0) {
      const item = fila.shift();
      const prox = item.getProximoSimbolo();

      if (prox && this.gramatica.naoTerminais.has(prox)) {
        for (const p of this.gramatica.producoes) {
          if (p.cabeca === prox) {
            const novoItem = new ItemLR(p, 0);
            if (!fechoMap.has(novoItem.key)) {
              fechoMap.set(novoItem.key, novoItem);
              fila.push(novoItem);
            }
          }
        }
      }
    }
    return Array.from(fechoMap.values());
  }

  gerarChaveEstado(itens) {
    const keys = itens.map(i => i.key).sort();
    return keys.join('|');
  }

  irPara(itens, simbolo) {
    const nucleo = [];
    for (const item of itens) {
      if (item.getProximoSimbolo() === simbolo) {
        nucleo.push(item.avancar());
      }
    }
    if (nucleo.length === 0) return [];
    return this.fecho(nucleo);
  }

  construirColecaoCanonica() {
    const prodInicial = this.gramatica.producoes[0];
    const inicialItens = this.fecho([new ItemLR(prodInicial, 0)]);
    const chaveI0 = this.gerarChaveEstado(inicialItens);

    const i0 = { id: 0, itens: inicialItens };
    this.estados.push(i0);
    this.estadosPorChave.set(chaveI0, i0);

    const fila = [i0];
    const todosSimbolos = [
      ...Array.from(this.gramatica.terminais),
      ...Array.from(this.gramatica.naoTerminais)
    ];

    while (fila.length > 0) {
      const atual = fila.shift();
      this.transicoes.set(atual.id, new Map());

      for (const x of todosSimbolos) {
        const destItens = this.irPara(atual.itens, x);
        if (destItens.length > 0) {
          const chaveDest = this.gerarChaveEstado(destItens);
          let destino = this.estadosPorChave.get(chaveDest);

          if (!destino) {
            destino = { id: this.estados.length, itens: destItens };
            this.estados.push(destino);
            this.estadosPorChave.set(chaveDest, destino);
            fila.push(destino);
          }
          this.transicoes.get(atual.id).set(x, destino.id);
        }
      }
    }
  }

  construirTabelaSLR() {
    const prodInicial = this.gramatica.producoes[0];

    for (const estado of this.estados) {
      const id = estado.id;
      this.tabelaAcao.set(id, new Map());
      this.tabelaDesvio.set(id, new Map());

      // 1. Shift e Desvios
      const trans = this.transicoes.get(id) || new Map();
      for (const [simbolo, destId] of trans.entries()) {
        if (this.gramatica.terminais.has(simbolo)) {
          this.definirAcao(id, simbolo, { tipo: 'SHIFT', valor: destId });
        } else {
          this.tabelaDesvio.get(id).set(simbolo, destId);
        }
      }

      // 2. Reduce e Accept
      for (const item of estado.itens) {
        if (item.ehCompleto()) {
          const p = item.producao;
          if (p.cabeca === prodInicial.cabeca) {
            this.definirAcao(id, SINAL_FIM, { tipo: 'ACCEPT' });
          } else {
            const follow = this.gramatica.conjuntoFollow.get(p.cabeca) || new Set();
            for (const t of follow) {
              this.definirAcao(id, t, { tipo: 'REDUCE', valor: p.id, producao: p });
            }
          }
        }
      }
    }
  }

  definirAcao(estadoId, terminal, novaAcao) {
    const acoes = this.tabelaAcao.get(estadoId);
    const existente = acoes.get(terminal);

    if (!existente) {
      acoes.set(terminal, novaAcao);
    } else {
      // Conflito shift/reduce: favorecer shift (dangling else)
      if (existente.tipo === 'SHIFT' && novaAcao.tipo === 'REDUCE') {
        // mantém shift
      } else if (existente.tipo === 'REDUCE' && novaAcao.tipo === 'SHIFT') {
        acoes.set(terminal, novaAcao); // favorece shift
      }
    }
  }
}

// Singleton da Tabela para não recomputar desnecessariamente no React
let instanciaTabela = null;
export function obterTabelaSLR() {
  if (!instanciaTabela) {
    const g = new GramaticaSLR();
    instanciaTabela = new TabelaSLR(g);
  }
  return instanciaTabela;
}

export class ParserSLR {
  constructor(tabela = null) {
    this.tabela = tabela || obterTabelaSLR();
  }

  mapearTokenParaTerminal(t) {
    if (!t || t.tipo === 'EOF') return SINAL_FIM;
    switch (t.tipo) {
      case 'IDENTIFICADOR': return 'ident';
      case 'NUMERO_INTEIRO':
      case 'NUMERO_REAL': return 'numero';
      case 'CONSTANTE_STRING': return 'string_literal';
      case 'CONSTANTE_CHAR': return 'char_literal';
      default: return t.lexema.toLowerCase();
    }
  }

  analisar(tokensEntrada) {
    const tokens = [...tokensEntrada];
    if (tokens.length === 0 || tokens[tokens.length - 1].tipo !== 'EOF') {
      const u = tokens[tokens.length - 1] || { linha: 1, coluna: 1 };
      tokens.push({ lexema: '$', tipo: 'EOF', linha: u.linha, coluna: u.coluna + 1 });
    }

    const pilhaEstados = [0];
    const pilhaSimbolos = [];
    const passos = [];
    const erros = [];

    let ip = 0;
    const maxPassos = 50000;
    let numPasso = 1;

    while (ip < tokens.length && numPasso <= maxPassos) {
      const estadoAtual = pilhaEstados[pilhaEstados.length - 1];
      const tokenAtual = tokens[ip];

      if (tokenAtual.tipo === 'ERRO_LEXICO') {
        erros.push({
          linha: tokenAtual.linha,
          coluna: tokenAtual.coluna,
          mensagem: `Erro léxico pendente: ${tokenAtual.mensagemErro || tokenAtual.lexema}`
        });
        return { sucesso: false, raiz: null, erros, passos, tabela: this.tabela };
      }

      const terminal = this.mapearTokenParaTerminal(tokenAtual);
      const acao = this.tabela.obterAcao(estadoAtual, terminal);

      const strAcao = acao.tipo === 'SHIFT' ? `s${acao.valor}` :
                      acao.tipo === 'REDUCE' ? `r${acao.valor} (${acao.producao.cabeca} -> ${acao.producao.corpo.join(' ')})` :
                      acao.tipo === 'ACCEPT' ? 'acc' : 'ERRO';

      passos.push({
        passo: numPasso++,
        estados: `[${pilhaEstados.join(', ')}]`,
        simbolos: `[${pilhaSimbolos.map(s => s.getTexto()).join(', ')}]`,
        token: `${tokenAtual.lexema} (${terminal})`,
        acao: strAcao
      });

      if (acao.tipo === 'SHIFT') {
        pilhaEstados.push(acao.valor);
        pilhaSimbolos.push(new NoSintatico(terminal, tokenAtual));
        ip++;
      } else if (acao.tipo === 'REDUCE') {
        const p = acao.producao;
        const filhos = [];
        const tam = p.corpo.length;

        for (let i = 0; i < tam; i++) {
          pilhaEstados.pop();
          filhos.unshift(pilhaSimbolos.pop());
        }

        const estadoBase = pilhaEstados[pilhaEstados.length - 1];
        const desvio = this.tabela.obterDesvio(estadoBase, p.cabeca);

        if (desvio === null) {
          erros.push({
            linha: tokenAtual.linha,
            coluna: tokenAtual.coluna,
            mensagem: `Falha de desvio (GOTO) para ${p.cabeca} no estado ${estadoBase}`
          });
          return { sucesso: false, raiz: null, erros, passos, tabela: this.tabela };
        }

        pilhaEstados.push(desvio);
        pilhaSimbolos.push(new NoSintatico(p.cabeca, null, p, filhos));
      } else if (acao.tipo === 'ACCEPT') {
        return {
          sucesso: true,
          raiz: pilhaSimbolos[pilhaSimbolos.length - 1],
          erros,
          passos,
          tabela: this.tabela
        };
      } else {
        const esperados = this.tabela.obterTerminaisEsperados(estadoAtual);
        erros.push({
          linha: tokenAtual.linha,
          coluna: tokenAtual.coluna,
          mensagem: `Token inesperado '${tokenAtual.lexema}'. Esperado: ${esperados.join(', ')}`
        });
        return { sucesso: false, raiz: null, erros, passos, tabela: this.tabela };
      }
    }

    if (numPasso > maxPassos) {
      erros.push({ linha: 1, coluna: 1, mensagem: 'Limite de passos SLR(1) excedido.' });
    }

    return { sucesso: false, raiz: null, erros, passos, tabela: this.tabela };
  }
}
