import React from 'react';

export function OfficialOutputPanel({ resultadoCompleto }) {
  const { sucesso, saidaOficial, sintatico, semantico, errosLexicos } = resultadoCompleto;

  return (
    <div className="h-full flex flex-col p-4 overflow-y-auto bg-[#10141d] font-mono select-text">
      {sucesso ? (
        <div className="flex flex-col items-center justify-center p-8 bg-[#0e2a1d] border border-[#22c55e]/40 rounded-xl my-auto text-center shadow-lg shadow-green-950/20">
          <div className="w-16 h-16 rounded-full bg-emerald-500/20 border border-emerald-500/40 flex items-center justify-center mb-4">
            <span className="text-3xl text-emerald-400">✓</span>
          </div>
          <h2 className="text-3xl font-extrabold text-emerald-400 tracking-wider mb-2">OK</h2>
          <p className="text-emerald-200/90 text-sm max-w-md">
            O programa fonte foi analisado com sucesso e está 100% correto sintática e semanticamente!
          </p>
          <div className="grid grid-cols-3 gap-4 mt-6 pt-6 border-t border-emerald-500/20 w-full max-w-md text-xs text-emerald-300/80">
            <div>
              <span className="block font-bold text-white">Léxico</span>
              <span>0 erros</span>
            </div>
            <div>
              <span className="block font-bold text-white">SLR(1)</span>
              <span>Aceito (acc)</span>
            </div>
            <div>
              <span className="block font-bold text-white">Semântico</span>
              <span>0 erros</span>
            </div>
          </div>
        </div>
      ) : (
        <div className="flex flex-col gap-4">
          <div className="p-4 bg-red-950/40 border border-red-500/50 rounded-xl">
            <div className="flex items-center gap-3 mb-2">
              <span className="text-2xl text-red-400">✕</span>
              <h3 className="text-lg font-bold text-red-400">FALHA NA COMPILAÇÃO</h3>
            </div>
            <p className="text-xs text-red-200/80">
              Foram detectados erros no código-fonte. Abaixo está a listagem detalhada exigida pela disciplina:
            </p>
          </div>

          <div className="bg-[#181d28] border border-[#262c3d] rounded-xl p-4 flex flex-col gap-2">
            <span className="text-xs font-bold text-slate-400 uppercase tracking-wider mb-1">
              Saída Padrão com Tipo e Linha:
            </span>
            <pre className="text-xs leading-relaxed text-red-300 bg-[#0d1017] p-3 rounded-lg border border-red-500/20 overflow-x-auto whitespace-pre-wrap">
              {saidaOficial || "Erro desconhecido."}
            </pre>
          </div>
        </div>
      )}
    </div>
  );
}
