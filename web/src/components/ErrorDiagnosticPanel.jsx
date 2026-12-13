import React from 'react';
import { AlertCircle, CheckCircle2 } from 'lucide-react';

export function ErrorDiagnosticPanel({ erros }) {
  if (erros.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center text-center h-full bg-[#131722] p-6 text-xs text-slate-400">
        <CheckCircle2 className="w-8 h-8 text-emerald-400 mb-2" />
        <p className="font-semibold text-slate-200">Nenhum erro encontrado</p>
        <p className="text-[11px] text-slate-400 mt-0.5">
          O código-fonte passou pelas análises léxica, sintática SLR(1) e semântica sem erros.
        </p>
      </div>
    );
  }

  const getFaseStyle = (fase) => {
    if (fase === 'SINTÁTICO') {
      return 'bg-purple-950/70 text-purple-300 border-purple-500/40';
    }
    if (fase === 'SEMÂNTICO') {
      return 'bg-cyan-950/70 text-cyan-300 border-cyan-500/40';
    }
    return 'bg-amber-950/70 text-amber-300 border-amber-500/40';
  };

  return (
    <div className="flex flex-col h-full bg-[#131722] p-4 select-text">
      <div className="flex items-center gap-2 pb-3 border-b border-[#262c3d] text-red-400 text-xs font-semibold">
        <AlertCircle className="w-4 h-4" />
        <span>Erros de Compilação Detectados</span>
        <span className="text-[11px] bg-red-500/15 text-red-400 border border-red-500/30 px-2 py-0.5 font-mono rounded">
          {erros.length}
        </span>
      </div>

      <div className="flex-1 overflow-auto mt-3 space-y-2 font-mono text-xs">
        {erros.map((err, index) => {
          const fase = err.fase || 'LÉXICO';
          const detalhe = err.detalhe || (err.lexema ? `"${err.lexema}"` : err.tipo || null);
          const mensagem = err.mensagem || err.mensagemErro || 'Erro desconhecido.';

          return (
            <div key={index} className="p-3 bg-red-950/20 border border-red-900/40 rounded text-slate-200 space-y-1.5">
              <div className="flex flex-wrap justify-between items-center gap-2 text-red-400 font-semibold">
                <div className="flex items-center gap-2">
                  <span className={`text-[10px] px-2 py-0.5 rounded border font-bold ${getFaseStyle(fase)}`}>
                    {fase}
                  </span>
                  <span>
                    Linha {err.linha ?? '?'}, Coluna {err.coluna ?? '?'}
                  </span>
                </div>
                {detalhe && (
                  <span className="bg-red-950 px-2 py-0.5 border border-red-800 text-red-300 rounded text-[11px]">
                    {detalhe}
                  </span>
                )}
              </div>
              <p className="text-slate-300 text-[11px] leading-relaxed">{mensagem}</p>
            </div>
          );
        })}
      </div>
    </div>
  );
}
