import React, { useState, useEffect } from 'react';
import { Play, Pause, RotateCcw, FastForward, CheckCircle2, AlertOctagon } from 'lucide-react';

export function AfdVisualizer({ activeTrace }) {
  const [stepIndex, setStepIndex] = useState(0);
  const [isPlaying, setIsPlaying] = useState(false);
  const [isCompleted, setIsCompleted] = useState(false);
  const [hasError, setHasError] = useState(false);
  const [speedMs, setSpeedMs] = useState(400);

  const totalTokens = activeTrace ? activeTrace.length : 0;
  const currentToken = totalTokens > 0 ? activeTrace[stepIndex % totalTokens] : null;

  // Resetar estados quando a lista de tokens mudar (novo código analisado)
  useEffect(() => {
    setIsPlaying(false);
    setStepIndex(0);
    setIsCompleted(false);
    setHasError(false);
  }, [totalTokens, activeTrace]);

  // Animação rigorosa: para IMEDIATAMENTE ao encontrar um erro léxico ou ao final
  useEffect(() => {
    if (!isPlaying || totalTokens === 0) return;

    // Se o token atual já for um erro léxico, interromper imediatamente!
    const tokenAtual = activeTrace[stepIndex];
    if (tokenAtual && tokenAtual.tipo === 'ERRO_LEXICO') {
      setIsPlaying(false);
      setHasError(true);
      setIsCompleted(false);
      return;
    }

    const timer = setInterval(() => {
      setStepIndex((prevStep) => {
        const nextStep = prevStep + 1;

        // Se o próximo passo for um erro léxico, avança para ele e interrompe a análise
        if (nextStep < totalTokens && activeTrace[nextStep]?.tipo === 'ERRO_LEXICO') {
          setIsPlaying(false);
          setHasError(true);
          setIsCompleted(false);
          return nextStep;
        }

        // Se chegou ao último token
        if (nextStep >= totalTokens) {
          setIsPlaying(false);
          const ultimo = activeTrace[prevStep];
          if (ultimo?.tipo === 'ERRO_LEXICO') {
            setHasError(true);
            setIsCompleted(false);
          } else {
            setIsCompleted(true);
            setHasError(false);
          }
          return prevStep;
        }

        return nextStep;
      });
    }, speedMs);

    return () => clearInterval(timer);
  }, [isPlaying, totalTokens, speedMs, stepIndex, activeTrace]);

  const handleTogglePlay = () => {
    if (isPlaying) {
      setIsPlaying(false);
      return;
    }
    // Se já tiver completado ou travado em erro, reiniciar antes de rodar
    if (isCompleted || hasError || stepIndex >= totalTokens - 1) {
      setStepIndex(0);
      setIsCompleted(false);
      setHasError(false);
    }
    setIsPlaying(true);
  };

  const handleNextStep = () => {
    if (currentToken?.tipo === 'ERRO_LEXICO') {
      setHasError(true);
      return;
    }

    if (stepIndex >= totalTokens - 1) {
      if (currentToken?.tipo === 'ERRO_LEXICO') {
        setHasError(true);
      } else {
        setIsCompleted(true);
      }
      return;
    }

    const next = stepIndex + 1;
    setStepIndex(next);
    if (activeTrace[next]?.tipo === 'ERRO_LEXICO') {
      setHasError(true);
    } else if (next >= totalTokens - 1) {
      setIsCompleted(true);
    }
  };

  const handleReset = () => {
    setIsPlaying(false);
    setStepIndex(0);
    setIsCompleted(false);
    setHasError(false);
  };

  /*
   * Mapeamento dos estados do LexerEngine para os nós do grafo
   */
  const mapStateToNodeId = (state, tipoToken) => {
    if (tipoToken === 'COMENTARIO' || state === 'COMENT_FIM' || state === 'COMENT' || state === 'COMENT_AST') {
      return 'COMENT_FIM';
    }
    if (!state || state === 'Q0') return 'Q0';
    if (state === 'ID') return 'ID';
    if (state === 'INT') return 'INT';
    if (state === 'REAL_PONTO') return 'REAL_PONTO';
    if (state === 'REAL_FRAC') return 'REAL_FRAC';
    if (['EXP_E', 'EXP_SINAL', 'EXP_DIG'].includes(state)) return 'EXP_DIG';
    if (['MAIS', 'MENOS', 'ASTERISCO', 'BARRA', 'MENOR', 'MAIOR', 'IGUAL', 'DIFERENTE', 'MENOR_IGUAL', 'MAIOR_IGUAL'].includes(state)) return 'OPERADOR';
    if (state === 'DOIS_PONTOS') return 'DOIS_PONTOS';
    if (state === 'ATRIB') return 'ATRIB';
    if (['PONTO_VIRGULA', 'VIRGULA', 'PONTO', 'ABRE_PAR', 'FECHA_PAR'].includes(state)) return 'SIMBOLO';
    if (state === 'STR_CORPO') return 'STR_CORPO';
    if (['STR_FIM', 'CHR_FIM'].includes(state)) return 'STR_FIM';
    return 'SIMBOLO';
  };

  const isErroLexico = currentToken?.tipo === 'ERRO_LEXICO';
  const rawCaminho = currentToken ? currentToken.caminho : ['Q0'];

  // Mapear toda a sequência de nós navegados do Q0 até o estado final do token
  const visitedNodeSequence = rawCaminho.map((st) => mapStateToNodeId(st, currentToken?.tipo));
  const activeNodeId = visitedNodeSequence[visitedNodeSequence.length - 1] || 'Q0';

  // Conjunto de pares (A -> B) de arestas percorridas na sequência completa deste token
  const activeEdgePairs = new Set();
  for (let i = 1; i < visitedNodeSequence.length; i++) {
    activeEdgePairs.add(`${visitedNodeSequence[i - 1]}->${visitedNodeSequence[i]}`);
  }

  /*
   * Layout Simétrico sem cruzamento de linhas e distribuído em 7 ramos horizontais
   * ViewBox: 960 x 480
   * Q0 centralizado em x: 60, y: 240
   */
  const nodes = [
    // Nó Inicial
    { id: 'Q0', label: 'Q0', sub: 'Estado Inicial', x: 60, y: 240, isFinal: false },

    // Ramo 1: Identificador / Reservadas
    { id: 'ID', label: 'ID', sub: 'Identificador / Reservada', x: 300, y: 45, isFinal: true },

    // Ramo 2: Comentários
    { id: 'COMENT_FIM', label: 'COM', sub: 'Comentário (/* */)', x: 300, y: 110, isFinal: true },

    // Ramo 3: Inteiros, Reais e Exponenciais
    { id: 'INT', label: 'INT', sub: 'Número Inteiro', x: 300, y: 175, isFinal: true },
    { id: 'REAL_PONTO', label: 'REAL.', sub: 'Ponto Flutuante', x: 490, y: 175, isFinal: false },
    { id: 'REAL_FRAC', label: 'REAL', sub: 'Número Real', x: 680, y: 175, isFinal: true },
    { id: 'EXP_DIG', label: 'EXP', sub: 'Exponencial (e+/-d)', x: 870, y: 175, isFinal: true },

    // Ramo 4: Operadores (+ - * / < > =)
    { id: 'OPERADOR', label: 'OP', sub: 'Aritmético / Relacional', x: 300, y: 240, isFinal: true },

    // Ramo 5: Dois Pontos e Atribuição (Q0 -> DOIS_PONTOS -> ATRIB)
    { id: 'DOIS_PONTOS', label: ':', sub: 'Dois Pontos', x: 300, y: 305, isFinal: true },
    { id: 'ATRIB', label: ':=', sub: 'Atribuição', x: 490, y: 305, isFinal: true },

    // Ramo 6: Símbolos Especiais (; , . ( ) [ ])
    { id: 'SIMBOLO', label: 'SIMB', sub: 'Símbolo (; , . ( ) [ ])', x: 300, y: 370, isFinal: true },

    // Ramo 7: Constantes String ("...")
    { id: 'STR_CORPO', label: 'STR"', sub: 'Corpo da String', x: 300, y: 435, isFinal: false },
    { id: 'STR_FIM', label: 'STR', sub: 'Constante String', x: 490, y: 435, isFinal: true }
  ];

  /*
   * Arestas conectando os nós com os rótulos do alfabeto
   */
  const edges = [
    { from: 'Q0', to: 'ID', label: '[a-zA-Z_]', isFinalTarget: true },
    { from: 'Q0', to: 'COMENT_FIM', label: "'/* ... */'", isFinalTarget: true },
    { from: 'Q0', to: 'INT', label: '[0-9]', isFinalTarget: true },
    { from: 'INT', to: 'REAL_PONTO', label: "'.'", isFinalTarget: false },
    { from: 'REAL_PONTO', to: 'REAL_FRAC', label: '[0-9]', isFinalTarget: true },
    { from: 'REAL_FRAC', to: 'EXP_DIG', label: "'e' | 'E'", isFinalTarget: true },
    { from: 'Q0', to: 'OPERADOR', label: "'+' '-' '*' '/' '<' '>' '='", isFinalTarget: true },
    { from: 'Q0', to: 'DOIS_PONTOS', label: "':'", isFinalTarget: true },
    { from: 'DOIS_PONTOS', to: 'ATRIB', label: "'='", isFinalTarget: true },
    { from: 'Q0', to: 'SIMBOLO', label: "';' ',' '.' '(' ')' '[' ']'", isFinalTarget: true },
    { from: 'Q0', to: 'STR_CORPO', label: '"', isFinalTarget: false },
    { from: 'STR_CORPO', to: 'STR_FIM', label: '"', isFinalTarget: true }
  ];

  return (
    <div className="flex flex-col h-full bg-[#131722] p-4 select-none">
      {/* Barra de Controles da Animação */}
      <div className="flex flex-wrap justify-between items-center pb-3 border-b border-[#262c3d] gap-2">
        <div className="flex items-center gap-2">
          <span className="text-xs font-semibold text-slate-200">Autômato Finito Determinístico (AFD)</span>
        </div>

        {/* Botões de Controle */}
        <div className="flex items-center gap-2">
          <button
            onClick={handleTogglePlay}
            className={`btn-action text-xs py-1 px-3 ${isPlaying ? 'bg-amber-600 text-white border-amber-500' : 'btn-action-primary'}`}
          >
            {isPlaying ? <Pause className="w-3.5 h-3.5" /> : <Play className="w-3.5 h-3.5 fill-current" />}
            {isPlaying ? 'Pausar' : '▶ Animar AFD'}
          </button>

          <button
            onClick={handleNextStep}
            disabled={isPlaying || totalTokens === 0 || hasError}
            className="btn-action text-xs py-1 px-2.5 disabled:opacity-50"
            title="Avançar 1 token"
          >
            <FastForward className="w-3.5 h-3.5" /> Passo (+1)
          </button>

          <button
            onClick={handleReset}
            className="btn-action text-xs py-1 px-2 text-slate-400 hover:text-white"
            title="Reiniciar animação"
          >
            <RotateCcw className="w-3.5 h-3.5" />
          </button>

          <select
            value={speedMs}
            onChange={(e) => setSpeedMs(Number(e.target.value))}
            className="bg-[#1a1f2c] text-slate-300 text-xs border border-[#262c3d] px-2 py-1 focus:outline-none cursor-pointer"
          >
            <option value={600}>Lento (600ms)</option>
            <option value={400}>Normal (400ms)</option>
            <option value={200}>Rápido (200ms)</option>
          </select>
        </div>
      </div>

      {/* Banner de Status: Sucesso, Erro ou Passo Atual */}
      {isCompleted ? (
        <div className="mt-2 bg-emerald-950/40 border border-emerald-500/40 p-2.5 px-3.5 flex justify-between items-center text-xs animate-fade-in">
          <div className="flex items-center gap-2 text-emerald-300 font-semibold">
            <CheckCircle2 className="w-4 h-4 text-emerald-400 shrink-0" />
            <span>Análise Concluída com Sucesso! Todos os {totalTokens} tokens foram aceitos pelo AFD.</span>
          </div>
          <button
            onClick={() => {
              setStepIndex(0);
              setIsCompleted(false);
              setHasError(false);
              setIsPlaying(true);
            }}
            className="text-[11px] font-semibold text-emerald-200 bg-emerald-900/60 hover:bg-emerald-800 border border-emerald-500/40 px-2.5 py-1 transition-colors"
          >
            ▶ Repetir Animação
          </button>
        </div>
      ) : hasError ? (
        <div className="mt-2 bg-red-950/40 border border-red-500/40 p-2.5 px-3.5 flex justify-between items-center text-xs animate-fade-in">
          <div className="flex items-center gap-2 text-red-300 font-semibold">
            <AlertOctagon className="w-4 h-4 text-red-400 shrink-0" />
            <span>
              Análise Interrompida! Erro léxico no lexema "{currentToken?.lexema}" ({currentToken?.mensagemErro || 'símbolo inválido'} - Linha {currentToken?.linha}, Coluna {currentToken?.coluna}).
            </span>
          </div>
          <button
            onClick={() => {
              setStepIndex(0);
              setHasError(false);
              setIsCompleted(false);
              setIsPlaying(true);
            }}
            className="text-[11px] font-semibold text-red-200 bg-red-900/60 hover:bg-red-800 border border-red-500/40 px-2.5 py-1 transition-colors"
          >
            ▶ Repetir Animação
          </button>
        </div>
      ) : (
        /* Destaque do Token Atual durante o processamento normal */
        currentToken && (
          <div className="mt-2 bg-[#1a1f2c] border border-[#262c3d] p-2 px-3 flex justify-between items-center text-xs">
            <div className="flex items-center gap-2">
              <span className="text-slate-400 font-mono text-[11px]">Passo {stepIndex + 1} de {totalTokens}:</span>
              <span className={`font-mono font-bold text-sm bg-[#0b0d14] px-2.5 py-0.5 border ${
                isErroLexico ? 'border-red-500/50 text-red-400' : 'border-[#3b435a] text-white'
              }`}>
                "{currentToken.lexema}"
              </span>
              <span className={`px-2 py-0.5 text-[10px] font-sans font-semibold badge-${currentToken.tipo}`}>
                {currentToken.tipo}
              </span>
            </div>

            <div className="flex items-center gap-1.5 text-slate-300 font-mono text-[11px]">
              <span>Linha {currentToken.linha}, Col {currentToken.coluna}</span>
            </div>
          </div>
        )
      )}

      {/* Área do Diagrama do Autômato em Grafo SVG */}
      <div className="flex-1 bg-[#0b0d14] border border-[#262c3d] mt-2 relative overflow-hidden flex items-center justify-center p-2">
        <svg className="w-full h-full max-h-[440px]" viewBox="0 0 960 480">
          <defs>
            <marker id="arrow-normal" viewBox="0 0 10 10" refX="21" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse">
              <path d="M 0 0 L 10 5 L 0 10 z" fill="#3b435a" />
            </marker>
            <marker id="arrow-final" viewBox="0 0 10 10" refX="27" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse">
              <path d="M 0 0 L 10 5 L 0 10 z" fill="#3b435a" />
            </marker>
            <marker id="arrow-active" viewBox="0 0 10 10" refX="27" refY="5" markerWidth="6.5" markerHeight="6.5" orient="auto-start-reverse">
              <path d="M 0 0 L 10 5 L 0 10 z" fill="#818cf8" />
            </marker>
            <marker id="arrow-error" viewBox="0 0 10 10" refX="27" refY="5" markerWidth="6.5" markerHeight="6.5" orient="auto-start-reverse">
              <path d="M 0 0 L 10 5 L 0 10 z" fill="#f87171" />
            </marker>
          </defs>

          {/* Seta Inicial para Q0 */}
          <line x1="15" y1="240" x2="42" y2="240" stroke={activeNodeId === 'Q0' && isErroLexico ? "#f87171" : "#818cf8"} strokeWidth="2" markerEnd={activeNodeId === 'Q0' && isErroLexico ? "url(#arrow-error)" : "url(#arrow-active)"} />
          <text x="16" y="231" fill={activeNodeId === 'Q0' && isErroLexico ? "#f87171" : "#818cf8"} fontSize="9.5" fontFamily="Fira Code, monospace" fontWeight="bold">início</text>

          {/* Arestas do AFD */}
          {edges.map((e, idx) => {
            const fromNode = nodes.find((n) => n.id === e.from);
            const toNode = nodes.find((n) => n.id === e.to);
            if (!fromNode || !toNode) return null;

            // Ilumina se a aresta fez parte de todo o caminho percorrido para o token atual
            const isEdgeActive = activeEdgePairs.has(`${e.from}->${e.to}`);
            const isErrorEdge = isEdgeActive && isErroLexico;

            const midX = (fromNode.x + toNode.x) / 2;
            const midY = (fromNode.y + toNode.y) / 2;

            const markerType = isErrorEdge ? "url(#arrow-error)" : (isEdgeActive ? "url(#arrow-active)" : (e.isFinalTarget ? "url(#arrow-final)" : "url(#arrow-normal)"));

            return (
              <g key={idx}>
                <line
                  x1={fromNode.x}
                  y1={fromNode.y}
                  x2={toNode.x}
                  y2={toNode.y}
                  stroke={isErrorEdge ? "#f87171" : (isEdgeActive ? "#818cf8" : "#262c3d")}
                  strokeWidth={isEdgeActive ? "3" : "1.5"}
                  markerEnd={markerType}
                />

                <g transform={`translate(${midX}, ${midY})`}>
                  <rect
                    x="-42"
                    y="-9"
                    width="84"
                    height="16"
                    fill="#0b0d14"
                    stroke={isErrorEdge ? "#f87171" : (isEdgeActive ? "#818cf8" : "#1a1f2c")}
                    strokeWidth="1"
                  />
                  <text
                    x="0"
                    y="3"
                    textAnchor="middle"
                    fill={isErrorEdge ? "#f87171" : (isEdgeActive ? "#c7d2fe" : "#64748b")}
                    fontSize="9.5"
                    fontFamily="Fira Code, monospace"
                    fontWeight={isEdgeActive ? "bold" : "500"}
                  >
                    {e.label}
                  </text>
                </g>
              </g>
            );
          })}

          {/* Nós do Autômato (DFA States) */}
          {nodes.map((n) => {
            const isVisited = visitedNodeSequence.includes(n.id);
            const isActive = activeNodeId === n.id;
            const isStalledErrorNode = isActive && isErroLexico;

            return (
              <g key={n.id} className="transition-all duration-150">
                {/* Círculo Duplo para Estados Finais */}
                {n.isFinal && (
                  <circle
                    cx={n.x}
                    cy={n.y}
                    r={isActive ? "24" : (isVisited ? "22" : "21")}
                    fill="none"
                    stroke={isStalledErrorNode ? "#f87171" : (isActive ? "#34d399" : (isVisited ? "#818cf8" : "#3b435a"))}
                    strokeWidth="2"
                  />
                )}

                {/* Círculo Principal do Estado */}
                <circle
                  cx={n.x}
                  cy={n.y}
                  r={isActive ? "18" : "15"}
                  fill={isStalledErrorNode ? "#991b1b" : (isActive ? (n.isFinal ? "#059669" : "#4f46e5") : (isVisited ? "#312e81" : "#1a1f2c"))}
                  stroke={isStalledErrorNode ? "#f87171" : (isActive ? (n.isFinal ? "#34d399" : "#818cf8") : (isVisited ? "#818cf8" : "#3b435a"))}
                  strokeWidth={isActive ? "2.5" : "1.5"}
                />

                {/* Nome do Estado */}
                <text
                  x={n.x}
                  y={n.y + 4}
                  textAnchor="middle"
                  fill={isActive ? "#ffffff" : (isVisited ? "#e0e7ff" : "#f1f5f9")}
                  fontSize="10.5"
                  fontWeight="bold"
                  fontFamily="Fira Code, monospace"
                >
                  {n.label}
                </text>

                {/* Descrição do Estado Abaixo */}
                <text
                  x={n.x}
                  y={n.y + 36}
                  textAnchor="middle"
                  fill={isStalledErrorNode ? "#f87171" : (isActive ? "#34d399" : (isVisited ? "#a5b4fc" : "#64748b"))}
                  fontSize="9.5"
                  fontFamily="Inter, sans-serif"
                  fontWeight={isActive ? "600" : "400"}
                >
                  {isStalledErrorNode ? '⚠️ Travou (Falha)' : n.sub}
                </text>
              </g>
            );
          })}
        </svg>

        {/* Rodapé Informativo */}
        <div className="absolute bottom-2 left-2 right-2 bg-[#1a1f2c] border border-[#262c3d] px-3 py-1.5 flex justify-between items-center text-xs font-mono text-slate-300">
          <div className="flex items-center gap-3">
            <span>Nó Ativo: <strong className={isErroLexico ? 'text-red-400 font-bold' : 'text-emerald-400'}>{activeNodeId}</strong></span>
            {currentToken && (
              <span className="text-slate-400 text-[11px]">
                Caminho: <strong className={isErroLexico ? 'text-red-400' : 'text-indigo-300'}>[{visitedNodeSequence.join(' → ')}]</strong>
              </span>
            )}
          </div>
          <div className="text-[11px] text-slate-400 font-sans flex items-center gap-3">
            <span>◯◯ Círculo Duplo = Estado Final</span>
            <span className="text-indigo-400 font-semibold">● Linha Azul = Caminho Percorrido</span>
            {hasError && <span className="text-red-400 font-bold">● Análise Interrompida por Erro</span>}
          </div>
        </div>
      </div>
    </div>
  );
}
