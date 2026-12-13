/**
 * Analisador Semântico com verificação de tipos e escopos para o Frontend Web.
 */

export class SimboloSemantico {
  constructor(nome, tipo, categoria, nivel, escopo, linha, coluna, params = []) {
    this.nome = nome;
    this.tipo = tipo; // 'integer', 'real', 'char', 'string', 'boolean', 'void'
    this.categoria = categoria; // 'Variável', 'Constante', 'Procedimento', 'Parâmetro Valor', 'Parâmetro Referência'
    this.nivel = nivel;
    this.escopo = escopo;
    this.linha = linha;
    this.coluna = coluna;
    this.params = params;
  }
}

export class Escopo {
  constructor(nome, nivel = 0, pai = null) {
    this.nome = nome;
    this.nivel = nivel;
    this.pai = pai;
    this.tabela = new Map();
    this.filhos = [];
    if (pai) pai.filhos.push(this);
  }

  definir(simbolo) {
    const chave = simbolo.nome.toLowerCase();
    if (this.tabela.has(chave)) return false;
    this.tabela.set(chave, simbolo);
    return true;
  }

  buscarLocal(nome) {
    return this.tabela.get(nome.toLowerCase()) || null;
  }

  buscar(nome) {
    const s = this.buscarLocal(nome);
    if (s) return s;
    if (this.pai) return this.pai.buscar(nome);
    return null;
  }

  criarFilho(nome) {
    return new Escopo(nome, this.nivel + 1, this);
  }

  listarTodosSimbolos() {
    let lista = Array.from(this.tabela.values());
    for (const f of this.filhos) {
      lista = lista.concat(f.listarTodosSimbolos());
    }
    return lista;
  }
}

export class AnalisadorSemantico {
  constructor() {
    this.erros = [];
    this.escopoGlobal = null;
    this.escopoAtual = null;
  }

  analisar(raiz) {
    this.erros = [];
    this.escopoGlobal = new Escopo('global', 0, null);
    this.escopoAtual = this.escopoGlobal;

    // Embutidos
    this.escopoGlobal.definir(new SimboloSemantico('read', 'void', 'Procedimento', 0, 'global', 0, 0));
    this.escopoGlobal.definir(new SimboloSemantico('write', 'void', 'Procedimento', 0, 'global', 0, 0));
    this.escopoGlobal.definir(new SimboloSemantico('writeln', 'void', 'Procedimento', 0, 'global', 0, 0));

    if (raiz) {
      this.visitarNo(raiz);
    }

    return {
      sucesso: this.erros.length === 0,
      escopoGlobal: this.escopoGlobal,
      simbolos: this.escopoGlobal.listarTodosSimbolos(),
      erros: this.erros
    };
  }

  visitarNo(no) {
    if (!no || !no.producao) return;
    const cabeca = no.producao.cabeca;

    switch (cabeca) {
      case "PROG'":
      case 'PROG':
        for (const f of no.filhos) {
          if (f.simbolo === 'BLOCO') {
            this.visitarBloco(f);
          }
        }
        break;
      case 'BLOCO':
        this.visitarBloco(no);
        break;
      default:
        for (const f of no.filhos) {
          this.visitarNo(f);
        }
    }
  }

  visitarBloco(noBloco) {
    for (const f of noBloco.filhos) {
      switch (f.simbolo) {
        case 'SECOES_DECL':
          this.processarSecoesDecl(f);
          break;
        case 'DECL_CONST_BLOCO':
          this.processarConstantes(f);
          break;
        case 'DECL_VAR_BLOCO':
          this.processarVariaveis(f);
          break;
        case 'DECL_PROC_BLOCO':
          this.processarProcedimentos(f);
          break;
        case 'CORPO':
          this.processarCorpo(f);
          break;
        default:
          this.visitarNo(f);
      }
    }
  }

  processarSecoesDecl(noSecoes) {
    if (!noSecoes || noSecoes.filhos.length === 0) return;
    for (const f of noSecoes.filhos) {
      if (f.simbolo === 'DECL_CONST_BLOCO') this.processarConstantes(f);
      else if (f.simbolo === 'DECL_VAR_BLOCO') this.processarVariaveis(f);
      else if (f.simbolo === 'DECL_PROC_BLOCO') this.processarProcedimentos(f);
      else if (f.simbolo === 'SECOES_DECL') this.processarSecoesDecl(f);
    }
  }

  processarConstantes(noDecl) {
    for (const f of noDecl.filhos) {
      if (f.simbolo === 'SECAO_CONSTS') this.processarSecaoConsts(f);
    }
  }

  processarSecaoConsts(noSecao) {
    let noId = null, noExpr = null, prox = null;
    for (const f of noSecao.filhos) {
      if (f.simbolo === 'ident' && !noId) noId = f;
      else if (f.simbolo === 'EXPR') noExpr = f;
      else if (f.simbolo === 'SECAO_CONSTS') prox = f;
    }

    if (noId && noId.token) {
      const nome = noId.token.lexema;
      const tipoVal = this.avaliarTipoExpr(noExpr);
      const ex = this.escopoAtual.buscarLocal(nome);
      if (ex) {
        this.erros.push({
          linha: noId.linha,
          coluna: noId.coluna,
          tipo: 'Redeclaração de Símbolo',
          mensagem: `Constante '${nome}' já declarada no escopo '${this.escopoAtual.nome}' (linha ${ex.linha})`
        });
      } else {
        this.escopoAtual.definir(new SimboloSemantico(nome, tipoVal, 'Constante', this.escopoAtual.nivel, this.escopoAtual.nome, noId.linha, noId.coluna));
      }
    }

    if (prox) this.processarSecaoConsts(prox);
  }

  processarVariaveis(noDecl) {
    for (const f of noDecl.filhos) {
      if (f.simbolo === 'SECAO_VARS') this.processarSecaoVars(f);
    }
  }

  processarSecaoVars(noSecao) {
    for (const f of noSecao.filhos) {
      if (f.simbolo === 'DEC_VAR') this.processarDecVar(f);
      else if (f.simbolo === 'SECAO_VARS') this.processarSecaoVars(f);
    }
  }

  processarDecVar(noDecVar) {
    let noListaId = null;
    let tipo = 'desconhecido';

    for (const f of noDecVar.filhos) {
      if (f.simbolo === 'LISTA_ID') noListaId = f;
      else if (f.simbolo === 'TIPO') tipo = f.filhos[0].getTexto().toLowerCase();
    }

    const ids = [];
    this.coletarIdentificadores(noListaId, ids);

    for (const idNode of ids) {
      if (idNode.token) {
        const nome = idNode.token.lexema;
        const ex = this.escopoAtual.buscarLocal(nome);
        if (ex) {
          this.erros.push({
            linha: idNode.linha,
            coluna: idNode.coluna,
            tipo: 'Redeclaração de Variável',
            mensagem: `Variável '${nome}' já declarada no escopo '${this.escopoAtual.nome}' (linha ${ex.linha})`
          });
        } else {
          this.escopoAtual.definir(new SimboloSemantico(nome, tipo, 'Variável', this.escopoAtual.nivel, this.escopoAtual.nome, idNode.linha, idNode.coluna));
        }
      }
    }
  }

  coletarIdentificadores(noLista, res) {
    if (!noLista) return;
    for (const f of noLista.filhos) {
      if (f.simbolo === 'ident') res.push(f);
      else if (f.simbolo === 'LISTA_ID') this.coletarIdentificadores(f, res);
    }
  }

  processarProcedimentos(noDecl) {
    let noProcId = null, noPalist = null, noBloco = null;
    for (const f of noDecl.filhos) {
      if (f.simbolo === 'ident' && !noProcId) noProcId = f;
      else if (f.simbolo === 'PALIST') noPalist = f;
      else if (f.simbolo === 'BLOCO') noBloco = f;
    }

    if (noProcId && noProcId.token) {
      const procNome = noProcId.token.lexema;
      const params = [];
      this.extrairParametros(noPalist, procNome, params);

      const ex = this.escopoAtual.buscarLocal(procNome);
      if (ex) {
        this.erros.push({
          linha: noProcId.linha,
          coluna: noProcId.coluna,
          tipo: 'Redeclaração de Procedimento',
          mensagem: `Procedimento '${procNome}' já declarado neste escopo (linha ${ex.linha})`
        });
      } else {
        this.escopoAtual.definir(new SimboloSemantico(procNome, 'void', 'Procedimento', this.escopoAtual.nivel, this.escopoAtual.nome, noProcId.linha, noProcId.coluna, params));
      }

      const escopoAnterior = this.escopoAtual;
      const escopoProc = this.escopoAtual.criarFilho(procNome);
      this.escopoAtual = escopoProc;

      for (const p of params) {
        if (!this.escopoAtual.definir(p)) {
          this.erros.push({
            linha: p.linha,
            coluna: p.coluna,
            tipo: 'Redeclaração de Parâmetro',
            mensagem: `Parâmetro '${p.nome}' duplicado no procedimento '${procNome}'`
          });
        }
      }

      if (noBloco) this.visitarBloco(noBloco);
      this.escopoAtual = escopoAnterior;
    }
  }

  extrairParametros(noPalist, nomeProc, res) {
    if (!noPalist || noPalist.filhos.length === 0) return;
    for (const f of noPalist.filhos) {
      if (f.simbolo === 'LISTA_PARAMS') this.processarListaParams(f, nomeProc, res);
    }
  }

  processarListaParams(noLista, nomeProc, res) {
    for (const f of noLista.filhos) {
      if (f.simbolo === 'SECAO_PARAM') {
        let porRef = false, noIds = null, tipo = 'desconhecido';
        for (const sf of f.filhos) {
          if (sf.simbolo === 'var') porRef = true;
          else if (sf.simbolo === 'LISTA_ID') noIds = sf;
          else if (sf.simbolo === 'TIPO') tipo = sf.filhos[0].getTexto().toLowerCase();
        }
        const ids = [];
        this.coletarIdentificadores(noIds, ids);
        for (const idNode of ids) {
          res.push(new SimboloSemantico(
            idNode.token.lexema, tipo,
            porRef ? 'Parâmetro Referência' : 'Parâmetro Valor',
            this.escopoAtual.nivel + 1, nomeProc, idNode.linha, idNode.coluna
          ));
        }
      } else if (f.simbolo === 'LISTA_PARAMS') {
        this.processarListaParams(f, nomeProc, res);
      }
    }
  }

  processarCorpo(noCorpo) {
    for (const f of noCorpo.filhos) {
      if (f.simbolo === 'LISTA_COMANDOS') this.processarListaComandos(f);
    }
  }

  processarListaComandos(noLista) {
    for (const f of noLista.filhos) {
      if (f.simbolo === 'COMANDO') this.processarComando(f);
      else if (f.simbolo === 'LISTA_COMANDOS') this.processarListaComandos(f);
    }
  }

  processarComando(noCmd) {
    const f = noCmd.filhos;
    if (f.length === 0) return;
    const prim = f[0].simbolo;

    if (prim === 'ident') {
      const noId = f[0];
      const nome = noId.token.lexema;

      if (f.length >= 3 && f[1].simbolo === ':=') {
        // Atribuição
        this.processarAtribuicao(noId, f[2]);
      } else if (f.length >= 3 && f[1].simbolo === '(') {
        // Chamada de procedimento com argumentos
        this.processarChamadaProc(noId, f[2]);
      } else if (f.length === 1) {
        // Chamada de procedimento sem argumentos
        this.processarChamadaProc(noId, null);
      }
    } else if (prim === 'if') {
      const tipoCond = this.avaliarTipoExpr(f[1]);
      if (tipoCond !== 'boolean' && tipoCond !== 'erro') {
        this.erros.push({
          linha: noCmd.linha,
          coluna: noCmd.coluna,
          tipo: 'Tipo de Condição Inválido',
          mensagem: `A condição do 'if' deve resultar em boolean (obtido: ${tipoCond})`
        });
      }
      if (f.length >= 4) this.processarComando(f[3]);
      const idxElse = f.findIndex(c => c.simbolo === 'else');
      if (idxElse !== -1 && idxElse + 1 < f.length) {
        this.processarComando(f[idxElse + 1]);
      }
    } else if (prim === 'while') {
      const tipoCond = this.avaliarTipoExpr(f[1]);
      if (tipoCond !== 'boolean' && tipoCond !== 'erro') {
        this.erros.push({
          linha: noCmd.linha,
          coluna: noCmd.coluna,
          tipo: 'Tipo de Condição Inválido',
          mensagem: `A condição do 'while' deve resultar em boolean (obtido: ${tipoCond})`
        });
      }
      if (f.length >= 4) this.processarComando(f[3]);
    } else if (prim === 'repeat') {
      this.processarListaComandos(f[1]);
      if (f.length >= 4) {
        const tipoCond = this.avaliarTipoExpr(f[3]);
        if (tipoCond !== 'boolean' && tipoCond !== 'erro') {
          this.erros.push({
            linha: noCmd.linha,
            coluna: noCmd.coluna,
            tipo: 'Tipo de Condição Inválido',
            mensagem: `A condição do 'until' deve resultar em boolean (obtido: ${tipoCond})`
          });
        }
      }
    } else if (prim === 'for') {
      const nomeVar = f[1].token.lexema;
      const s = this.escopoAtual.buscar(nomeVar);
      if (!s) {
        this.erros.push({
          linha: f[1].linha,
          coluna: f[1].coluna,
          tipo: 'Variável Não Declarada',
          mensagem: `Variável '${nomeVar}' no laço 'for' não foi declarada`
        });
      } else if (s.tipo !== 'integer') {
        this.erros.push({
          linha: f[1].linha,
          coluna: f[1].coluna,
          tipo: 'Tipo Inválido',
          mensagem: `Variável '${nomeVar}' no 'for' deve ser integer`
        });
      }
      this.avaliarTipoExpr(f[3]);
      this.avaliarTipoExpr(f[5]);
      if (f.length >= 8) this.processarComando(f[7]);
    } else if (prim === 'begin') {
      for (const sf of f) {
        if (sf.simbolo === 'LISTA_COMANDOS') this.processarListaComandos(sf);
      }
    }
  }

  processarAtribuicao(noId, noExpr) {
    const nome = noId.token.lexema;
    const s = this.escopoAtual.buscar(nome);

    if (!s) {
      this.erros.push({
        linha: noId.linha,
        coluna: noId.coluna,
        tipo: 'Variável Não Declarada',
        mensagem: `Variável '${nome}' não foi declarada`
      });
      this.avaliarTipoExpr(noExpr);
      return;
    }

    if (s.categoria === 'Constante') {
      this.erros.push({
        linha: noId.linha,
        coluna: noId.coluna,
        tipo: 'Modificação de Constante',
        mensagem: `Não é permitido alterar valor da constante '${nome}'`
      });
      return;
    }

    if (s.categoria === 'Procedimento') {
      this.erros.push({
        linha: noId.linha,
        coluna: noId.coluna,
        tipo: 'Atribuição Inválida',
        mensagem: `Não é possível atribuir valor ao procedimento '${nome}'`
      });
      return;
    }

    const tipoVal = this.avaliarTipoExpr(noExpr);
    if (!this.ehCompativel(s.tipo, tipoVal)) {
      this.erros.push({
        linha: noId.linha,
        coluna: noId.coluna,
        tipo: 'Incompatibilidade de Tipos',
        mensagem: `Tipo incompatível na atribuição para '${nome}': esperado ${s.tipo}, obtido ${tipoVal}`
      });
    }
  }

  processarChamadaProc(noId, noArgs) {
    const nome = noId.token.lexema;
    const s = this.escopoAtual.buscar(nome);

    if (!s) {
      this.erros.push({
        linha: noId.linha,
        coluna: noId.coluna,
        tipo: 'Procedimento Não Declarado',
        mensagem: `Procedimento '${nome}' não foi declarado`
      });
      return;
    }

    if (s.categoria !== 'Procedimento') {
      this.erros.push({
        linha: noId.linha,
        coluna: noId.coluna,
        tipo: 'Chamada Inválida',
        mensagem: `'${nome}' é uma variável e não pode ser chamado como procedimento`
      });
      return;
    }

    const args = [];
    this.coletarArgumentos(noArgs, args);

    const chave = nome.toLowerCase();
    if (chave === 'read') {
      if (args.length === 0) {
        this.erros.push({
          linha: noId.linha,
          coluna: noId.coluna,
          tipo: 'Argumentos Insuficientes',
          mensagem: `'read' exige pelo menos uma variável`
        });
      }
      return;
    } else if (chave === 'write' || chave === 'writeln') {
      for (const a of args) this.avaliarTipoExpr(a);
      return;
    }

    if (args.length !== s.params.length) {
      this.erros.push({
        linha: noId.linha,
        coluna: noId.coluna,
        tipo: 'Quantidade de Argumentos Incompatível',
        mensagem: `Procedimento '${nome}' espera ${s.params.length} argumento(s), mas recebeu ${args.length}`
      });
      return;
    }

    for (let i = 0; i < args.length; i++) {
      const arg = args[i];
      const param = s.params[i];

      if (param.categoria === 'Parâmetro Referência' && !this.ehVariavelIdent(arg)) {
        this.erros.push({
          linha: arg.linha,
          coluna: arg.coluna,
          tipo: 'Passagem por Referência Inválida',
          mensagem: `Parâmetro '${param.nome}' é passado por referência (var) e exige uma variável`
        });
      }

      const tipoArg = this.avaliarTipoExpr(arg);
      if (!this.ehCompativel(param.tipo, tipoArg)) {
        this.erros.push({
          linha: arg.linha,
          coluna: arg.coluna,
          tipo: 'Incompatibilidade de Tipo de Argumento',
          mensagem: `Argumento ${i + 1} de '${nome}': esperado ${param.tipo}, obtido ${tipoArg}`
        });
      }
    }
  }

  ehVariavelIdent(noExpr) {
    let cur = noExpr;
    while (cur && cur.filhos.length > 0) {
      if (cur.filhos.length === 1) cur = cur.filhos[0];
      else return false;
    }
    return cur && cur.simbolo === 'ident';
  }

  coletarArgumentos(noArgs, res) {
    if (!noArgs) return;
    for (const f of noArgs.filhos) {
      if (f.simbolo === 'EXPR') res.push(f);
      else if (f.simbolo === 'LISTA_ARGS') this.coletarArgumentos(f, res);
    }
  }

  ehCompativel(esperado, obtido) {
    if (esperado === 'erro' || obtido === 'erro') return true;
    if (esperado === obtido) return true;
    if (esperado === 'real' && obtido === 'integer') return true;
    if (esperado === 'string' && obtido === 'char') return true;
    return false;
  }

  avaliarTipoExpr(noExpr) {
    if (!noExpr) return 'desconhecido';
    const s = noExpr.simbolo;
    const f = noExpr.filhos;

    switch (s) {
      case 'EXPR':
        if (f.length === 1) return this.avaliarTipoExpr(f[0]);
        if (f.length >= 3) {
          const t1 = this.avaliarTipoExpr(f[0]);
          const t2 = this.avaliarTipoExpr(f[2]);
          if ((t1 === 'integer' || t1 === 'real') && (t2 === 'integer' || t2 === 'real')) return 'boolean';
          if (t1 === t2) return 'boolean';
          this.erros.push({
            linha: noExpr.linha,
            coluna: noExpr.coluna,
            tipo: 'Operação Relacional Inválida',
            mensagem: `Comparação inválida entre ${t1} e ${t2}`
          });
          return 'erro';
        }
        break;

      case 'SIEXPR':
        if (f.length === 1) return this.avaliarTipoExpr(f[0]);
        if (f.length === 2) return this.avaliarTipoExpr(f[1]);
        if (f.length >= 3) {
          const t1 = this.avaliarTipoExpr(f[0]);
          const op = f[1].simbolo;
          const t2 = this.avaliarTipoExpr(f[2]);
          if (op === 'or') return (t1 === 'boolean' && t2 === 'boolean') ? 'boolean' : 'erro';
          if (op === '+' && t1 === 'string' && t2 === 'string') return 'string';
          if ((t1 === 'integer' || t1 === 'real') && (t2 === 'integer' || t2 === 'real')) {
            return (t1 === 'real' || t2 === 'real') ? 'real' : 'integer';
          }
          return 'erro';
        }
        break;

      case 'TERMO':
        if (f.length === 1) return this.avaliarTipoExpr(f[0]);
        if (f.length >= 3) {
          const t1 = this.avaliarTipoExpr(f[0]);
          const op = f[1].simbolo;
          const t2 = this.avaliarTipoExpr(f[2]);
          if (op === 'and') return (t1 === 'boolean' && t2 === 'boolean') ? 'boolean' : 'erro';
          if (op === 'div' || op === 'mod') return (t1 === 'integer' && t2 === 'integer') ? 'integer' : 'erro';
          if (op === '/') return ((t1 === 'integer' || t1 === 'real') && (t2 === 'integer' || t2 === 'real')) ? 'real' : 'erro';
          if (op === '*') {
            if ((t1 === 'integer' || t1 === 'real') && (t2 === 'integer' || t2 === 'real')) {
              return (t1 === 'real' || t2 === 'real') ? 'real' : 'integer';
            }
          }
          return 'erro';
        }
        break;

      case 'FATOR':
        if (f.length === 1) {
          const f0 = f[0];
          if (f0.simbolo === 'numero') {
            const lx = f0.token ? f0.token.lexema : '';
            return (lx.includes('.') || lx.includes('e') || lx.includes('E')) ? 'real' : 'integer';
          }
          if (f0.simbolo === 'string_literal') return 'string';
          if (f0.simbolo === 'char_literal') return 'char';
          if (f0.simbolo === 'ident') {
            const nome = f0.token ? f0.token.lexema : '';
            const sym = this.escopoAtual.buscar(nome);
            if (!sym) {
              this.erros.push({
                linha: f0.linha,
                coluna: f0.coluna,
                tipo: 'Variável Não Declarada',
                mensagem: `Identificador '${nome}' não foi declarado`
              });
              return 'erro';
            }
            if (sym.categoria === 'Procedimento') {
              this.erros.push({
                linha: f0.linha,
                coluna: f0.coluna,
                tipo: 'Uso Inválido de Procedimento',
                mensagem: `Procedimento '${nome}' não pode ser usado em expressões`
              });
              return 'erro';
            }
            return sym.tipo;
          }
        } else if (f.length === 2 && f[0].simbolo === 'not') {
          return this.avaliarTipoExpr(f[1]) === 'boolean' ? 'boolean' : 'erro';
        } else if (f.length >= 3 && f[0].simbolo === '(') {
          return this.avaliarTipoExpr(f[1]);
        }
        break;
    }

    return 'desconhecido';
  }
}
