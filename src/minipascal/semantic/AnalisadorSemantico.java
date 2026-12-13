package minipascal.semantic;

import minipascal.parser.NoSintatico;
import minipascal.parser.Producao;

import java.util.*;

/**
 * Analisador Semântico com verificação de tipos, escopos aninhados,
 * checagem de declarações de variáveis e procedimentos.
 */
public class AnalisadorSemantico {

    public static class ResultadoSemantico {
        private final boolean sucesso;
        private final Escopo escopoGlobal;
        private final List<ErroSemantico> erros;

        public ResultadoSemantico(boolean sucesso, Escopo escopoGlobal, List<ErroSemantico> erros) {
            this.sucesso = sucesso;
            this.escopoGlobal = escopoGlobal;
            this.erros = Collections.unmodifiableList(new ArrayList<>(erros));
        }

        public boolean isSucesso() {
            return sucesso;
        }

        public Escopo getEscopoGlobal() {
            return escopoGlobal;
        }

        public List<ErroSemantico> getErros() {
            return erros;
        }
    }

    private final List<ErroSemantico> erros = new ArrayList<>();
    private Escopo escopoAtual;
    private Escopo escopoGlobal;

    public AnalisadorSemantico() {
    }

    public ResultadoSemantico analisar(NoSintatico raiz) {
        erros.clear();
        escopoGlobal = new Escopo("global", 0, null);
        escopoAtual = escopoGlobal;

        // Registra procedimentos embutidos padrão do MiniPascal
        registrarEmbutidos();

        if (raiz != null) {
            visitarNo(raiz);
        }

        return new ResultadoSemantico(erros.isEmpty(), escopoGlobal, erros);
    }

    private void registrarEmbutidos() {
        // read(...)
        escopoGlobal.definir(new SimboloSemantico("read", TipoDado.VOID, CategoriaSimbolo.PROCEDIMENTO,
                0, "global", 0, 0));
        // write(...)
        escopoGlobal.definir(new SimboloSemantico("write", TipoDado.VOID, CategoriaSimbolo.PROCEDIMENTO,
                0, "global", 0, 0));
        // writeln(...)
        escopoGlobal.definir(new SimboloSemantico("writeln", TipoDado.VOID, CategoriaSimbolo.PROCEDIMENTO,
                0, "global", 0, 0));
    }

    private void visitarNo(NoSintatico no) {
        if (no == null) return;

        Producao p = no.getProducao();
        if (p == null) return;

        String cabeca = p.getCabeca().getNome();

        switch (cabeca) {
            case "PROG'":
            case "PROG":
                // Registra nome do programa se presente
                for (NoSintatico filho : no.getFilhos()) {
                    if (filho.getSimbolo().getNome().equals("ident") && filho.getToken() != null) {
                        escopoGlobal.definir(new SimboloSemantico(filho.getToken().getLexema(),
                                TipoDado.VOID, CategoriaSimbolo.PROGRAMA, 0, "global",
                                filho.getLinha(), filho.getColuna()));
                    } else if (filho.getSimbolo().getNome().equals("BLOCO")) {
                        visitarBloco(filho);
                    }
                }
                break;

            case "BLOCO":
                visitarBloco(no);
                break;

            default:
                for (NoSintatico filho : no.getFilhos()) {
                    visitarNo(filho);
                }
                break;
        }
    }

    private void visitarBloco(NoSintatico noBloco) {
        for (NoSintatico filho : noBloco.getFilhos()) {
            String nomeSimbolo = filho.getSimbolo().getNome();
            switch (nomeSimbolo) {
                case "SECOES_DECL":
                    processarSecoesDecl(filho);
                    break;
                case "DECL_CONST_BLOCO":
                    processarConstantes(filho);
                    break;
                case "DECL_VAR_BLOCO":
                    processarVariaveis(filho);
                    break;
                case "DECL_PROC_BLOCO":
                    processarProcedimentos(filho);
                    break;
                case "CORPO":
                    processarCorpo(filho);
                    break;
                default:
                    visitarNo(filho);
                    break;
            }
        }
    }

    private void processarSecoesDecl(NoSintatico noSecoes) {
        if (noSecoes == null || noSecoes.getFilhos().isEmpty()) return;
        for (NoSintatico f : noSecoes.getFilhos()) {
            String sNome = f.getSimbolo().getNome();
            if (sNome.equals("DECL_CONST_BLOCO")) {
                processarConstantes(f);
            } else if (sNome.equals("DECL_VAR_BLOCO")) {
                processarVariaveis(f);
            } else if (sNome.equals("DECL_PROC_BLOCO")) {
                processarProcedimentos(f);
            } else if (sNome.equals("SECOES_DECL")) {
                processarSecoesDecl(f);
            }
        }
    }

    private void processarConstantes(NoSintatico noDeclConsts) {
        if (noDeclConsts == null || noDeclConsts.getFilhos().isEmpty()) return;

        for (NoSintatico f : noDeclConsts.getFilhos()) {
            if (f.getSimbolo().getNome().equals("SECAO_CONSTS")) {
                processarSecaoConsts(f);
            } else if (f.getSimbolo().getNome().equals("DECL_CONSTS")) {
                processarConstantes(f);
            }
        }
    }

    private void processarSecaoConsts(NoSintatico noSecao) {
        if (noSecao == null || noSecao.getFilhos().isEmpty()) return;

        NoSintatico noId = null;
        NoSintatico noExpr = null;
        NoSintatico proxSecao = null;

        for (NoSintatico f : noSecao.getFilhos()) {
            String sNome = f.getSimbolo().getNome();
            if (sNome.equals("ident") && noId == null) {
                noId = f;
            } else if (sNome.equals("EXPR")) {
                noExpr = f;
            } else if (sNome.equals("SECAO_CONSTS")) {
                proxSecao = f;
            }
        }

        if (noId != null && noId.getToken() != null) {
            String nome = noId.getToken().getLexema();
            TipoDado tipoValor = avaliarTipoExpr(noExpr);

            SimboloSemantico existente = escopoAtual.buscarLocal(nome);
            if (existente != null) {
                erros.add(new ErroSemantico(noId.getLinha(), noId.getColuna(),
                        "Redeclaração de Símbolo",
                        "Constante '" + nome + "' já declarada anteriormente no escopo '" + escopoAtual.getNome() + "' (linha " + existente.getLinhaDeclaracao() + ")"));
            } else {
                escopoAtual.definir(new SimboloSemantico(nome, tipoValor, CategoriaSimbolo.CONSTANTE,
                        escopoAtual.getNivel(), escopoAtual.getNome(), noId.getLinha(), noId.getColuna()));
            }
        }

        if (proxSecao != null) {
            processarSecaoConsts(proxSecao);
        }
    }

    private void processarVariaveis(NoSintatico noDeclVars) {
        if (noDeclVars == null || noDeclVars.getFilhos().isEmpty()) return;

        for (NoSintatico f : noDeclVars.getFilhos()) {
            if (f.getSimbolo().getNome().equals("SECAO_VARS")) {
                processarSecaoVars(f);
            } else if (f.getSimbolo().getNome().equals("DECL_VARS")) {
                processarVariaveis(f);
            }
        }
    }

    private void processarSecaoVars(NoSintatico noSecao) {
        if (noSecao == null || noSecao.getFilhos().isEmpty()) return;

        for (NoSintatico f : noSecao.getFilhos()) {
            if (f.getSimbolo().getNome().equals("DEC_VAR")) {
                processarDecVar(f);
            } else if (f.getSimbolo().getNome().equals("SECAO_VARS")) {
                processarSecaoVars(f);
            }
        }
    }

    private void processarDecVar(NoSintatico noDecVar) {
        NoSintatico noListaId = null;
        TipoDado tipo = TipoDado.DESCONHECIDO;

        for (NoSintatico f : noDecVar.getFilhos()) {
            if (f.getSimbolo().getNome().equals("LISTA_ID")) {
                noListaId = f;
            } else if (f.getSimbolo().getNome().equals("TIPO")) {
                tipo = extrairTipo(f);
            }
        }

        List<NoSintatico> ids = new ArrayList<>();
        coletarIdentificadores(noListaId, ids);

        for (NoSintatico idNode : ids) {
            if (idNode.getToken() != null) {
                String nome = idNode.getToken().getLexema();
                SimboloSemantico existente = escopoAtual.buscarLocal(nome);
                if (existente != null) {
                    erros.add(new ErroSemantico(idNode.getLinha(), idNode.getColuna(),
                            "Redeclaração de Variável",
                            "Variável '" + nome + "' já declarada no escopo '" + escopoAtual.getNome() + "' (linha " + existente.getLinhaDeclaracao() + ")"));
                } else {
                    escopoAtual.definir(new SimboloSemantico(nome, tipo, CategoriaSimbolo.VARIAVEL,
                            escopoAtual.getNivel(), escopoAtual.getNome(), idNode.getLinha(), idNode.getColuna()));
                }
            }
        }
    }

    private TipoDado extrairTipo(NoSintatico noTipo) {
        if (noTipo == null || noTipo.getFilhos().isEmpty()) return TipoDado.DESCONHECIDO;
        NoSintatico prim = noTipo.getFilho(0);
        return TipoDado.aPartirDeTexto(prim.getTexto());
    }

    private void coletarIdentificadores(NoSintatico noListaId, List<NoSintatico> resultado) {
        if (noListaId == null) return;
        for (NoSintatico f : noListaId.getFilhos()) {
            if (f.getSimbolo().getNome().equals("ident")) {
                resultado.add(f);
            } else if (f.getSimbolo().getNome().equals("LISTA_ID")) {
                coletarIdentificadores(f, resultado);
            }
        }
    }

    private void processarProcedimentos(NoSintatico noDeclProcs) {
        if (noDeclProcs == null || noDeclProcs.getFilhos().isEmpty()) return;

        NoSintatico noProcId = null;
        NoSintatico noPalist = null;
        NoSintatico noBloco = null;
        NoSintatico noProxDeclProcs = null;

        for (NoSintatico f : noDeclProcs.getFilhos()) {
            String sNome = f.getSimbolo().getNome();
            if (sNome.equals("ident") && noProcId == null) {
                noProcId = f;
            } else if (sNome.equals("PALIST")) {
                noPalist = f;
            } else if (sNome.equals("BLOCO")) {
                noBloco = f;
            } else if (sNome.equals("DECL_PROCS")) {
                noProxDeclProcs = f;
            }
        }

        if (noProcId != null && noProcId.getToken() != null) {
            String procNome = noProcId.getToken().getLexema();

            // Extrai lista de parâmetros formais
            List<SimboloSemantico> params = new ArrayList<>();
            extrairParametros(noPalist, procNome, params);

            // Registra procedimento no escopo atual (pai do procedimento)
            SimboloSemantico existente = escopoAtual.buscarLocal(procNome);
            if (existente != null) {
                erros.add(new ErroSemantico(noProcId.getLinha(), noProcId.getColuna(),
                        "Redeclaração de Procedimento",
                        "Procedimento '" + procNome + "' já declarado neste escopo (linha " + existente.getLinhaDeclaracao() + ")"));
            } else {
                SimboloSemantico procSimbolo = new SimboloSemantico(procNome, TipoDado.VOID,
                        CategoriaSimbolo.PROCEDIMENTO, escopoAtual.getNivel(), escopoAtual.getNome(),
                        noProcId.getLinha(), noProcId.getColuna(), params);
                escopoAtual.definir(procSimbolo);
            }

            // Cria novo escopo para o corpo do procedimento
            Escopo escopoAnterior = escopoAtual;
            Escopo escopoProc = escopoAtual.criarFilho(procNome);
            escopoAtual = escopoProc;

            // Insere parâmetros no escopo local do procedimento
            for (SimboloSemantico p : params) {
                if (!escopoAtual.definir(p)) {
                    erros.add(new ErroSemantico(p.getLinhaDeclaracao(), p.getColunaDeclaracao(),
                            "Redeclaração de Parâmetro",
                            "Parâmetro '" + p.getNome() + "' duplicado na declaração do procedimento '" + procNome + "'"));
                }
            }

            // Visita o bloco interno do procedimento
            if (noBloco != null) {
                visitarBloco(noBloco);
            }

            // Retorna ao escopo anterior
            escopoAtual = escopoAnterior;
        }

        if (noProxDeclProcs != null) {
            processarProcedimentos(noProxDeclProcs);
        }
    }

    private void extrairParametros(NoSintatico noPalist, String nomeProc, List<SimboloSemantico> resultado) {
        if (noPalist == null || noPalist.getFilhos().isEmpty()) return;

        for (NoSintatico f : noPalist.getFilhos()) {
            if (f.getSimbolo().getNome().equals("LISTA_PARAMS")) {
                processarListaParams(f, nomeProc, resultado);
            }
        }
    }

    private void processarListaParams(NoSintatico noLista, String nomeProc, List<SimboloSemantico> resultado) {
        if (noLista == null || noLista.getFilhos().isEmpty()) return;

        for (NoSintatico f : noLista.getFilhos()) {
            if (f.getSimbolo().getNome().equals("SECAO_PARAM")) {
                processarSecaoParam(f, nomeProc, resultado);
            } else if (f.getSimbolo().getNome().equals("LISTA_PARAMS")) {
                processarListaParams(f, nomeProc, resultado);
            }
        }
    }

    private void processarSecaoParam(NoSintatico noSecao, String nomeProc, List<SimboloSemantico> resultado) {
        boolean porReferencia = false;
        NoSintatico noListaId = null;
        TipoDado tipo = TipoDado.DESCONHECIDO;

        for (NoSintatico f : noSecao.getFilhos()) {
            String sNome = f.getSimbolo().getNome();
            if (sNome.equals("var")) {
                porReferencia = true;
            } else if (sNome.equals("LISTA_ID")) {
                noListaId = f;
            } else if (sNome.equals("TIPO")) {
                tipo = extrairTipo(f);
            }
        }

        List<NoSintatico> ids = new ArrayList<>();
        coletarIdentificadores(noListaId, ids);

        CategoriaSimbolo cat = porReferencia ? CategoriaSimbolo.PARAMETRO_REFERENCIA : CategoriaSimbolo.PARAMETRO_VALOR;
        for (NoSintatico idNode : ids) {
            if (idNode.getToken() != null) {
                resultado.add(new SimboloSemantico(idNode.getToken().getLexema(), tipo, cat,
                        escopoAtual.getNivel() + 1, nomeProc, idNode.getLinha(), idNode.getColuna()));
            }
        }
    }

    private void processarCorpo(NoSintatico noCorpo) {
        if (noCorpo == null) return;
        for (NoSintatico f : noCorpo.getFilhos()) {
            if (f.getSimbolo().getNome().equals("LISTA_COMANDOS")) {
                processarListaComandos(f);
            }
        }
    }

    private void processarListaComandos(NoSintatico noListaCmds) {
        if (noListaCmds == null) return;
        for (NoSintatico f : noListaCmds.getFilhos()) {
            if (f.getSimbolo().getNome().equals("COMANDO")) {
                processarComando(f);
            } else if (f.getSimbolo().getNome().equals("LISTA_COMANDOS")) {
                processarListaComandos(f);
            }
        }
    }

    private void processarComando(NoSintatico noCmd) {
        if (noCmd == null || noCmd.getFilhos().isEmpty()) return;

        List<NoSintatico> filhos = noCmd.getFilhos();
        String primSimbolo = filhos.get(0).getSimbolo().getNome();

        if (primSimbolo.equals("ident")) {
            NoSintatico noId = filhos.get(0);
            String nome = noId.getToken().getLexema();

            if (filhos.size() >= 3 && filhos.get(1).getSimbolo().getNome().equals(":=")) {
                // Atribuição: ident := EXPR
                NoSintatico noExpr = filhos.get(2);
                processarAtribuicao(noId, noExpr);
            } else if (filhos.size() >= 3 && filhos.get(1).getSimbolo().getNome().equals("(")) {
                // Chamada de procedimento com argumentos: ident ( LISTA_ARGS )
                NoSintatico noArgs = filhos.get(2);
                processarChamadaProcedimento(noId, noArgs);
            } else if (filhos.size() == 1) {
                // Chamada de procedimento sem argumentos: ident
                processarChamadaProcedimento(noId, null);
            }
        } else if (primSimbolo.equals("if")) {
            // if EXPR then COMANDO [;] [else COMANDO]
            NoSintatico noExpr = filhos.get(1);
            TipoDado tipoCond = avaliarTipoExpr(noExpr);
            if (tipoCond != TipoDado.BOOLEAN && tipoCond != TipoDado.ERRO) {
                erros.add(new ErroSemantico(noCmd.getLinha(), noCmd.getColuna(),
                        "Tipo de Condição Inválido",
                        "A condição do 'if' deve resultar em valor booleano (obtido: " + tipoCond.getNome() + ")"));
            }
            if (filhos.size() >= 4) {
                processarComando(filhos.get(3)); // comando then
            }
            int idxElse = -1;
            for (int i = 0; i < filhos.size(); i++) {
                if (filhos.get(i).getSimbolo().getNome().equals("else")) {
                    idxElse = i;
                    break;
                }
            }
            if (idxElse != -1 && idxElse + 1 < filhos.size()) {
                processarComando(filhos.get(idxElse + 1)); // comando else
            }
        } else if (primSimbolo.equals("while")) {
            // while EXPR do COMANDO
            NoSintatico noExpr = filhos.get(1);
            TipoDado tipoCond = avaliarTipoExpr(noExpr);
            if (tipoCond != TipoDado.BOOLEAN && tipoCond != TipoDado.ERRO) {
                erros.add(new ErroSemantico(noCmd.getLinha(), noCmd.getColuna(),
                        "Tipo de Condição Inválido",
                        "A condição do 'while' deve resultar em valor booleano (obtido: " + tipoCond.getNome() + ")"));
            }
            if (filhos.size() >= 4) {
                processarComando(filhos.get(3));
            }
        } else if (primSimbolo.equals("repeat")) {
            // repeat LISTA_COMANDOS until EXPR
            NoSintatico noLista = filhos.get(1);
            processarListaComandos(noLista);
            if (filhos.size() >= 4) {
                NoSintatico noExpr = filhos.get(3);
                TipoDado tipoCond = avaliarTipoExpr(noExpr);
                if (tipoCond != TipoDado.BOOLEAN && tipoCond != TipoDado.ERRO) {
                    erros.add(new ErroSemantico(noCmd.getLinha(), noCmd.getColuna(),
                            "Tipo de Condição Inválido",
                            "A condição do 'until' deve resultar em valor booleano (obtido: " + tipoCond.getNome() + ")"));
                }
            }
        } else if (primSimbolo.equals("for")) {
            // for ident := EXPR to/downto EXPR do COMANDO
            NoSintatico noId = filhos.get(1);
            String nome = noId.getToken().getLexema();
            SimboloSemantico simb = escopoAtual.buscar(nome);

            if (simb == null) {
                erros.add(new ErroSemantico(noId.getLinha(), noId.getColuna(),
                        "Variável Não Declarada",
                        "Variável de controle '" + nome + "' no laço 'for' não foi declarada"));
            } else if (simb.getTipo() != TipoDado.INTEGER) {
                erros.add(new ErroSemantico(noId.getLinha(), noId.getColuna(),
                        "Tipo Inválido",
                        "Variável de controle '" + nome + "' no 'for' deve ser do tipo integer"));
            }

            NoSintatico noExprInicio = filhos.get(3);
            TipoDado tipoInicio = avaliarTipoExpr(noExprInicio);
            if (tipoInicio != TipoDado.INTEGER && tipoInicio != TipoDado.ERRO) {
                erros.add(new ErroSemantico(noExprInicio.getLinha(), noExprInicio.getColuna(),
                        "Tipo Inválido",
                        "O limite inicial do laço 'for' deve ser do tipo integer (obtido: " + tipoInicio.getNome() + ")"));
            }

            NoSintatico noExprFim = filhos.get(5);
            TipoDado tipoFim = avaliarTipoExpr(noExprFim);
            if (tipoFim != TipoDado.INTEGER && tipoFim != TipoDado.ERRO) {
                erros.add(new ErroSemantico(noExprFim.getLinha(), noExprFim.getColuna(),
                        "Tipo Inválido",
                        "O limite final do laço 'for' deve ser do tipo integer (obtido: " + tipoFim.getNome() + ")"));
            }

            if (filhos.size() >= 8) {
                processarComando(filhos.get(7));
            }
        } else if (primSimbolo.equals("begin")) {
            // begin LISTA_COMANDOS end
            for (NoSintatico f : filhos) {
                if (f.getSimbolo().getNome().equals("LISTA_COMANDOS")) {
                    processarListaComandos(f);
                }
            }
        }
    }

    private void processarAtribuicao(NoSintatico noId, NoSintatico noExpr) {
        String nome = noId.getToken().getLexema();
        SimboloSemantico simb = escopoAtual.buscar(nome);

        if (simb == null) {
            erros.add(new ErroSemantico(noId.getLinha(), noId.getColuna(),
                    "Variável Não Declarada",
                    "Variável '" + nome + "' não foi declarada"));
            avaliarTipoExpr(noExpr); // Avalia a expressão para detectar outros erros internos
            return;
        }

        if (!simb.ehVariavelOuParametro()) {
            erros.add(new ErroSemantico(noId.getLinha(), noId.getColuna(),
                    "Atribuição Inválida",
                    "Identificador '" + nome + "' é um(a) " + simb.getCategoria().getDescricao() + " e não pode receber atribuição"));
            return;
        }

        if (simb.getCategoria() == CategoriaSimbolo.CONSTANTE) {
            erros.add(new ErroSemantico(noId.getLinha(), noId.getColuna(),
                    "Modificação de Constante",
                    "Não é permitido reatribuir valor à constante '" + nome + "'"));
            return;
        }

        TipoDado tipoValor = avaliarTipoExpr(noExpr);
        if (!simb.getTipo().ehCompativelAtribuicao(tipoValor)) {
            erros.add(new ErroSemantico(noId.getLinha(), noId.getColuna(),
                    "Incompatibilidade de Tipos",
                    "Tipo incompatível na atribuição para '" + nome + "': esperado " + simb.getTipo().getNome() + ", obtido " + tipoValor.getNome()));
        }
    }

    private void processarChamadaProcedimento(NoSintatico noId, NoSintatico noArgs) {
        String nome = noId.getToken().getLexema();
        SimboloSemantico simb = escopoAtual.buscar(nome);

        if (simb == null) {
            erros.add(new ErroSemantico(noId.getLinha(), noId.getColuna(),
                    "Procedimento Não Declarado",
                    "Procedimento '" + nome + "' não foi declarado"));
            return;
        }

        if (!simb.ehProcedimento()) {
            erros.add(new ErroSemantico(noId.getLinha(), noId.getColuna(),
                    "Chamada Inválida",
                    "Identificador '" + nome + "' é uma variável e não pode ser chamado como procedimento"));
            return;
        }

        List<NoSintatico> exprArgs = new ArrayList<>();
        coletarArgumentos(noArgs, exprArgs);

        // Tratamento especial para procedimentos embutidos (read, write, writeln)
        String chave = nome.toLowerCase();
        if (chave.equals("read")) {
            if (exprArgs.isEmpty()) {
                erros.add(new ErroSemantico(noId.getLinha(), noId.getColuna(),
                        "Argumentos Insuficientes",
                        "Procedimento 'read' exige pelo menos uma variável como argumento"));
            } else {
                for (NoSintatico arg : exprArgs) {
                    if (!ehVariavelIdent(arg)) {
                        erros.add(new ErroSemantico(arg.getLinha(), arg.getColuna(),
                                "Argumento Inválido",
                                "O comando 'read' só aceita variáveis como parâmetros de entrada"));
                    } else {
                        avaliarTipoExpr(arg);
                    }
                }
            }
            return;
        } else if (chave.equals("write") || chave.equals("writeln")) {
            for (NoSintatico arg : exprArgs) {
                avaliarTipoExpr(arg);
            }
            return;
        }

        // Procedimento definido pelo usuário
        List<SimboloSemantico> paramsFormais = simb.getParametros();
        if (exprArgs.size() != paramsFormais.size()) {
            erros.add(new ErroSemantico(noId.getLinha(), noId.getColuna(),
                    "Quantidade de Argumentos Incompatível",
                    "Procedimento '" + nome + "' espera " + paramsFormais.size() + " argumento(s), mas recebeu " + exprArgs.size()));
            return;
        }

        for (int i = 0; i < exprArgs.size(); i++) {
            NoSintatico arg = exprArgs.get(i);
            SimboloSemantico paramFormal = paramsFormais.get(i);

            // Se for passagem por referência (var), o argumento TEM que ser uma variável
            if (paramFormal.getCategoria() == CategoriaSimbolo.PARAMETRO_REFERENCIA) {
                if (!ehVariavelIdent(arg)) {
                    erros.add(new ErroSemantico(arg.getLinha(), arg.getColuna(),
                            "Passagem por Referência Inválida",
                            "O parâmetro '" + paramFormal.getNome() + "' é passado por referência (var) e exige uma variável, não uma expressão ou literal"));
                }
            }

            TipoDado tipoArg = avaliarTipoExpr(arg);
            if (!paramFormal.getTipo().ehCompativelAtribuicao(tipoArg)) {
                erros.add(new ErroSemantico(arg.getLinha(), arg.getColuna(),
                        "Incompatibilidade de Tipo de Argumento",
                        "Tipo incompatível no " + (i + 1) + "º argumento para '" + nome + "': esperado " + paramFormal.getTipo().getNome() + ", obtido " + tipoArg.getNome()));
            }
        }
    }

    private boolean ehVariavelIdent(NoSintatico noExpr) {
        if (noExpr == null) return false;
        // Navega por EXPR -> SIEXPR -> TERMO -> FATOR -> ident
        NoSintatico noAtual = noExpr;
        while (noAtual != null && !noAtual.ehFolha()) {
            if (noAtual.getFilhos().size() == 1) {
                noAtual = noAtual.getFilho(0);
            } else {
                return false;
            }
        }
        return noAtual != null && noAtual.getSimbolo().getNome().equals("ident");
    }

    private void coletarArgumentos(NoSintatico noArgs, List<NoSintatico> resultado) {
        if (noArgs == null) return;
        for (NoSintatico f : noArgs.getFilhos()) {
            if (f.getSimbolo().getNome().equals("EXPR")) {
                resultado.add(f);
            } else if (f.getSimbolo().getNome().equals("LISTA_ARGS")) {
                coletarArgumentos(f, resultado);
            }
        }
    }

    public TipoDado avaliarTipoExpr(NoSintatico noExpr) {
        if (noExpr == null) return TipoDado.DESCONHECIDO;

        String nomeSimbolo = noExpr.getSimbolo().getNome();
        List<NoSintatico> filhos = noExpr.getFilhos();

        switch (nomeSimbolo) {
            case "EXPR":
                if (filhos.size() == 1) {
                    return avaliarTipoExpr(filhos.get(0));
                } else if (filhos.size() >= 3) {
                    // SIEXPR OP_REL SIEXPR
                    TipoDado tEsq = avaliarTipoExpr(filhos.get(0));
                    TipoDado tDir = avaliarTipoExpr(filhos.get(2));

                    if (tEsq == TipoDado.ERRO || tDir == TipoDado.ERRO) {
                        return TipoDado.ERRO;
                    }

                    if (tEsq.ehNumerico() && tDir.ehNumerico()) {
                        return TipoDado.BOOLEAN;
                    } else if (tEsq == tDir) {
                        return TipoDado.BOOLEAN;
                    } else {
                        erros.add(new ErroSemantico(noExpr.getLinha(), noExpr.getColuna(),
                                "Operação Relacional Inválida",
                                "Não é possível comparar tipos incompatíveis: " + tEsq.getNome() + " e " + tDir.getNome()));
                        return TipoDado.ERRO;
                    }
                }
                break;

            case "SIEXPR":
                if (filhos.size() == 1) {
                    return avaliarTipoExpr(filhos.get(0));
                } else if (filhos.size() == 2 && (filhos.get(0).getSimbolo().getNome().equals("+") || filhos.get(0).getSimbolo().getNome().equals("-"))) {
                    // + TERMO ou - TERMO
                    TipoDado t = avaliarTipoExpr(filhos.get(1));
                    if (!t.ehNumerico() && t != TipoDado.ERRO) {
                        erros.add(new ErroSemantico(noExpr.getLinha(), noExpr.getColuna(),
                                "Operação Unária Inválida",
                                "Operador unário requer operando numérico (obtido: " + t.getNome() + ")"));
                        return TipoDado.ERRO;
                    }
                    return t;
                } else if (filhos.size() >= 3) {
                    // SIEXPR (+|-|or) TERMO
                    TipoDado tEsq = avaliarTipoExpr(filhos.get(0));
                    String op = filhos.get(1).getSimbolo().getNome();
                    TipoDado tDir = avaliarTipoExpr(filhos.get(2));

                    if (tEsq == TipoDado.ERRO || tDir == TipoDado.ERRO) return TipoDado.ERRO;

                    if (op.equals("or")) {
                        if (tEsq == TipoDado.BOOLEAN && tDir == TipoDado.BOOLEAN) {
                            return TipoDado.BOOLEAN;
                        }
                        erros.add(new ErroSemantico(noExpr.getLinha(), noExpr.getColuna(),
                                "Operador Lógico Inválido",
                                "Operador 'or' requer operandos booleanos (obtido: " + tEsq.getNome() + " e " + tDir.getNome() + ")"));
                        return TipoDado.ERRO;
                    }

                    // Operador + ou -
                    if (op.equals("+") && tEsq == TipoDado.STRING && tDir == TipoDado.STRING) {
                        return TipoDado.STRING; // Concatenação
                    }

                    if (tEsq.ehNumerico() && tDir.ehNumerico()) {
                        if (tEsq == TipoDado.REAL || tDir == TipoDado.REAL) {
                            return TipoDado.REAL;
                        }
                        return TipoDado.INTEGER;
                    }

                    erros.add(new ErroSemantico(noExpr.getLinha(), noExpr.getColuna(),
                            "Operação Aritmética Inválida",
                            "Operador '" + op + "' não suporta operandos do tipo " + tEsq.getNome() + " e " + tDir.getNome()));
                    return TipoDado.ERRO;
                }
                break;

            case "TERMO":
                if (filhos.size() == 1) {
                    return avaliarTipoExpr(filhos.get(0));
                } else if (filhos.size() >= 3) {
                    // TERMO (*|/|div|mod|and) FATOR
                    TipoDado tEsq = avaliarTipoExpr(filhos.get(0));
                    String op = filhos.get(1).getSimbolo().getNome();
                    TipoDado tDir = avaliarTipoExpr(filhos.get(2));

                    if (tEsq == TipoDado.ERRO || tDir == TipoDado.ERRO) return TipoDado.ERRO;

                    if (op.equals("and")) {
                        if (tEsq == TipoDado.BOOLEAN && tDir == TipoDado.BOOLEAN) {
                            return TipoDado.BOOLEAN;
                        }
                        erros.add(new ErroSemantico(noExpr.getLinha(), noExpr.getColuna(),
                                "Operador Lógico Inválido",
                                "Operador 'and' requer operandos booleanos (obtido: " + tEsq.getNome() + " e " + tDir.getNome() + ")"));
                        return TipoDado.ERRO;
                    }

                    if (op.equals("div") || op.equals("mod")) {
                        if (tEsq == TipoDado.INTEGER && tDir == TipoDado.INTEGER) {
                            return TipoDado.INTEGER;
                        }
                        erros.add(new ErroSemantico(noExpr.getLinha(), noExpr.getColuna(),
                                "Operador Inteiro Inválido",
                                "Operador '" + op + "' requer ambos os operandos do tipo integer (obtido: " + tEsq.getNome() + " e " + tDir.getNome() + ")"));
                        return TipoDado.ERRO;
                    }

                    if (op.equals("/")) {
                        if (tEsq.ehNumerico() && tDir.ehNumerico()) {
                            return TipoDado.REAL; // Divisão real sempre resulta em real
                        }
                        erros.add(new ErroSemantico(noExpr.getLinha(), noExpr.getColuna(),
                                "Operação Inválida",
                                "Divisão '/' requer operandos numéricos (obtido: " + tEsq.getNome() + " e " + tDir.getNome() + ")"));
                        return TipoDado.ERRO;
                    }

                    if (op.equals("*")) {
                        if (tEsq.ehNumerico() && tDir.ehNumerico()) {
                            if (tEsq == TipoDado.REAL || tDir == TipoDado.REAL) {
                                return TipoDado.REAL;
                            }
                            return TipoDado.INTEGER;
                        }
                        erros.add(new ErroSemantico(noExpr.getLinha(), noExpr.getColuna(),
                                "Operação Inválida",
                                "Multiplicação requer operandos numéricos (obtido: " + tEsq.getNome() + " e " + tDir.getNome() + ")"));
                        return TipoDado.ERRO;
                    }
                }
                break;

            case "FATOR":
                if (filhos.size() == 1) {
                    NoSintatico f0 = filhos.get(0);
                    String sNome = f0.getSimbolo().getNome();

                    if (sNome.equals("numero")) {
                        String lex = f0.getToken() != null ? f0.getToken().getLexema() : "";
                        if (lex.contains(".") || lex.contains("e") || lex.contains("E")) {
                            return TipoDado.REAL;
                        }
                        return TipoDado.INTEGER;
                    } else if (sNome.equals("string_literal")) {
                        return TipoDado.STRING;
                    } else if (sNome.equals("char_literal")) {
                        return TipoDado.CHAR;
                    } else if (sNome.equals("ident")) {
                        String nomeId = f0.getToken().getLexema();
                        SimboloSemantico simb = escopoAtual.buscar(nomeId);
                        if (simb == null) {
                            erros.add(new ErroSemantico(f0.getLinha(), f0.getColuna(),
                                    "Variável Não Declarada",
                                    "Identificador '" + nomeId + "' usado na expressão não foi declarado"));
                            return TipoDado.ERRO;
                        }
                        if (simb.ehProcedimento()) {
                            erros.add(new ErroSemantico(f0.getLinha(), f0.getColuna(),
                                    "Uso Inválido de Procedimento",
                                    "Procedimento '" + nomeId + "' não retorna valor e não pode ser usado dentro de expressões"));
                            return TipoDado.ERRO;
                        }
                        return simb.getTipo();
                    }
                } else if (filhos.size() == 2 && filhos.get(0).getSimbolo().getNome().equals("not")) {
                    TipoDado t = avaliarTipoExpr(filhos.get(1));
                    if (t != TipoDado.BOOLEAN && t != TipoDado.ERRO) {
                        erros.add(new ErroSemantico(noExpr.getLinha(), noExpr.getColuna(),
                                "Operador Não Booleano",
                                "Operador 'not' requer operando booleano (obtido: " + t.getNome() + ")"));
                        return TipoDado.ERRO;
                    }
                    return TipoDado.BOOLEAN;
                } else if (filhos.size() >= 3 && filhos.get(0).getSimbolo().getNome().equals("(")) {
                    return avaliarTipoExpr(filhos.get(1));
                }
                break;
        }

        return TipoDado.DESCONHECIDO;
    }
}
