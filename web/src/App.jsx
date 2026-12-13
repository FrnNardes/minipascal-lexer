import React, { useState, useEffect } from 'react';
import { Header } from './components/Header';
import { MetricsCards } from './components/MetricsCards';
import { CodeEditor } from './components/CodeEditor';
import { AfdVisualizer } from './components/AfdVisualizer';
import { TokenTable } from './components/TokenTable';
import { SymbolTableViewer } from './components/SymbolTableViewer';
import { ErrorDiagnosticPanel } from './components/ErrorDiagnosticPanel';
import { OfficialOutputPanel } from './components/OfficialOutputPanel';
import { SlrStackVisualizer } from './components/SlrStackVisualizer';
import { SemanticViewer } from './components/SemanticViewer';
import { LexerEngine } from './lexer/LexerEngine';
import { ParserSLR } from './parser/ParserSLR';
import { AnalisadorSemantico } from './semantic/AnalisadorSemantico';

export default function App() {
  const [code, setCode] = useState(`program TesteProcedimentos;
var
  a, b, resultado: integer;
  taxa: real;

procedure CalcularMedia(var res: integer; val1, val2: integer);
var
  soma: integer;
begin
  soma := val1 + val2;
  res := soma div 2;
end;

begin
  a := 10;
  b := 20;
  taxa := 1.5;
  CalcularMedia(resultado, a, b);
  if resultado > 10 then
  begin
    writeln("Resultado acima da media: ", resultado);
  end
  else
    writeln("Resultado abaixo ou igual a 10");
end.`);

  const [resultadoLexico, setResultadoLexico] = useState({
    tokens: [],
    erros: [],
    simbolos: [],
    tempoMs: '0',
    traceAFD: []
  });

  const [resultadoSintatico, setResultadoSintatico] = useState({
    sucesso: false,
    raiz: null,
    erros: [],
    passos: []
  });

  const [resultadoSemantico, setResultadoSemantico] = useState({
    sucesso: false,
    simbolos: [],
    erros: []
  });

  const [activeTab, setActiveTab] = useState('saida');

  const executarCompilacao = () => {
    // 1. Análise Léxica
    const lexer = new LexerEngine(code);
    const resLex = lexer.analisarTodos();
    setResultadoLexico(resLex);

    // 2. Análise Sintática SLR(1)
    const parser = new ParserSLR();
    const resSint = parser.analisar(resLex.tokens);
    setResultadoSintatico(resSint);

    // 3. Análise Semântica
    if (resSint.sucesso && resSint.raiz) {
      const semantico = new AnalisadorSemantico();
      const resSem = semantico.analisar(resSint.raiz);
      setResultadoSemantico(resSem);
    } else {
      setResultadoSemantico({
        sucesso: false,
        simbolos: [],
        erros: []
      });
    }
  };

  useEffect(() => {
    executarCompilacao();
  }, [code]);

  const handleExportTxt = () => {
    let conteudo = '';
    resultadoLexico.tokens.forEach((t) => {
      conteudo += `<${t.lexema}, ${t.tipo}>\n`;
    });

    const blob = new Blob([conteudo], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = 'saida_tokens.txt';
    link.click();
    URL.revokeObjectURL(url);
  };

  const totalLinhas = code.split('\n').length;

  // Monta a string da saída oficial
  const sucessoGeral =
    resultadoLexico.erros.length === 0 &&
    resultadoSintatico.sucesso &&
    resultadoSemantico.sucesso;

  let saidaOficial = 'OK';
  if (!sucessoGeral) {
    const linhasErros = [];
    resultadoLexico.erros.forEach((e) => {
      linhasErros.push(`[ERRO LÉXICO] Linha ${e.linha}, Coluna ${e.coluna}: ${e.mensagemErro || e.lexema}`);
    });
    resultadoSintatico.erros.forEach((e) => {
      linhasErros.push(`[ERRO SINTÁTICO] Linha ${e.linha}, Coluna ${e.coluna}: ${e.mensagem}`);
    });
    resultadoSemantico.erros.forEach((e) => {
      linhasErros.push(`[ERRO SEMÂNTICO] Linha ${e.linha}, Coluna ${e.coluna} (${e.tipo}): ${e.mensagem}`);
    });
    saidaOficial = linhasErros.join('\n');
  }

  const totalErros =
    resultadoLexico.erros.length +
    resultadoSintatico.erros.length +
    resultadoSemantico.erros.length;

  return (
    <div className="w-screen h-screen p-3.5 sm:p-4 flex flex-col gap-3 bg-[#050608] text-slate-100 overflow-hidden font-sans select-none">
      {/* 1. Header */}
      <Header
        onAnalyze={executarCompilacao}
        onClear={() => setCode('')}
        onExport={handleExportTxt}
        onLoadPreset={(novoCodigo) => setCode(novoCodigo)}
      />

      {/* 2. Visual Metrics Cards */}
      <MetricsCards
        totalTokens={resultadoLexico.tokens.length}
        statusSintatico={resultadoSintatico.sucesso}
        statusSemantico={resultadoSemantico.sucesso}
        totalErros={totalErros}
        totalLinhas={totalLinhas}
      />

      {/* 3. Main Central Grid */}
      <div className="flex-1 grid grid-cols-1 lg:grid-cols-12 gap-3.5 overflow-hidden min-h-0">
        {/* Left Column: Code Editor */}
        <div className="lg:col-span-5 h-full min-h-0">
          <CodeEditor
            code={code}
            onChange={(val) => setCode(val)}
          />
        </div>

        {/* Right Column: Tabbed Results */}
        <div className="lg:col-span-7 h-full flex flex-col panel-card overflow-hidden min-h-0 border border-[#262c3d]">
          {/* Tab Header Navigation */}
          <div className="h-10 px-2 bg-[#1a1f2c] border-b border-[#262c3d] flex items-center gap-1 shrink-0 overflow-x-auto text-[11px]">
            <button
              onClick={() => setActiveTab('saida')}
              className={`px-3 py-1.5 font-bold transition-all rounded ${
                activeTab === 'saida'
                  ? sucessoGeral
                    ? 'bg-emerald-600 text-white shadow-sm'
                    : 'bg-rose-600 text-white shadow-sm'
                  : 'text-slate-400 hover:text-slate-200 hover:bg-[#222838]'
              }`}
            >
              📋 Saída Oficial ({sucessoGeral ? 'OK' : 'ERRO'})
            </button>

            <button
              onClick={() => setActiveTab('sintatico')}
              className={`px-3 py-1.5 font-semibold transition-all rounded ${
                activeTab === 'sintatico'
                  ? 'bg-purple-600 text-white shadow-sm'
                  : 'text-slate-400 hover:text-slate-200 hover:bg-[#222838]'
              }`}
            >
              🔢 Sintático SLR(1) ({resultadoSintatico.passos.length})
            </button>

            <button
              onClick={() => setActiveTab('semantico')}
              className={`px-3 py-1.5 font-semibold transition-all rounded ${
                activeTab === 'semantico'
                  ? 'bg-cyan-600 text-white shadow-sm'
                  : 'text-slate-400 hover:text-slate-200 hover:bg-[#222838]'
              }`}
            >
              🛡️ Semântico ({resultadoSemantico.simbolos.length})
            </button>

            <button
              onClick={() => setActiveTab('tokens')}
              className={`px-3 py-1.5 font-semibold transition-all rounded ${
                activeTab === 'tokens'
                  ? 'bg-indigo-600 text-white shadow-sm'
                  : 'text-slate-400 hover:text-slate-200 hover:bg-[#222838]'
              }`}
            >
              🏷️ Tokens ({resultadoLexico.tokens.length})
            </button>

            <button
              onClick={() => setActiveTab('afd')}
              className={`px-3 py-1.5 font-semibold transition-all rounded ${
                activeTab === 'afd'
                  ? 'bg-indigo-600 text-white shadow-sm'
                  : 'text-slate-400 hover:text-slate-200 hover:bg-[#222838]'
              }`}
            >
              🕸️ Grafo AFD
            </button>

            <button
              onClick={() => setActiveTab('simbolos')}
              className={`px-3 py-1.5 font-semibold transition-all rounded ${
                activeTab === 'simbolos'
                  ? 'bg-indigo-600 text-white shadow-sm'
                  : 'text-slate-400 hover:text-slate-200 hover:bg-[#222838]'
              }`}
            >
              📚 Símbolos Globais
            </button>

            <button
              onClick={() => setActiveTab('erros')}
              className={`px-3 py-1.5 font-semibold transition-all rounded ${
                activeTab === 'erros'
                  ? 'bg-rose-600 text-white shadow-sm'
                  : 'text-slate-400 hover:text-slate-200 hover:bg-[#222838]'
              }`}
            >
              ⚠️ Erros ({totalErros})
            </button>
          </div>

          {/* Dynamic Content */}
          <div className="flex-1 overflow-hidden bg-[#131722]">
            {activeTab === 'saida' && (
              <OfficialOutputPanel
                resultadoCompleto={{
                  sucesso: sucessoGeral,
                  saidaOficial,
                  sintatico: resultadoSintatico,
                  semantico: resultadoSemantico,
                  errosLexicos: resultadoLexico.erros
                }}
              />
            )}
            {activeTab === 'sintatico' && (
              <SlrStackVisualizer
                passos={resultadoSintatico.passos}
                sucesso={resultadoSintatico.sucesso}
              />
            )}
            {activeTab === 'semantico' && (
              <SemanticViewer
                simbolos={resultadoSemantico.simbolos}
                erros={resultadoSemantico.erros}
              />
            )}
            {activeTab === 'tokens' && <TokenTable tokens={resultadoLexico.tokens} />}
            {activeTab === 'afd' && <AfdVisualizer activeTrace={resultadoLexico.traceAFD} />}
            {activeTab === 'simbolos' && <SymbolTableViewer simbolos={resultadoLexico.simbolos} />}
            {activeTab === 'erros' && (
              <ErrorDiagnosticPanel
                erros={[
                  ...resultadoLexico.erros.map((e) => ({
                    fase: 'LÉXICO',
                    linha: e.linha,
                    coluna: e.coluna,
                    detalhe: e.lexema ? `"${e.lexema}"` : null,
                    mensagem: e.mensagemErro || e.mensagem || 'Caractere ou lexema inválido.'
                  })),
                  ...resultadoSintatico.erros.map((e) => ({
                    fase: 'SINTÁTICO',
                    linha: e.linha,
                    coluna: e.coluna,
                    detalhe: 'SLR(1)',
                    mensagem: e.mensagem || 'Erro de sintaxe.'
                  })),
                  ...resultadoSemantico.erros.map((e) => ({
                    fase: 'SEMÂNTICO',
                    linha: e.linha,
                    coluna: e.coluna,
                    detalhe: e.tipo || 'Regra Semântica',
                    mensagem: e.mensagem || 'Erro semântico.'
                  }))
                ]}
              />
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
