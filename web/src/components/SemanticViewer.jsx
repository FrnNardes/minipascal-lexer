import React, { useState } from 'react';

export function SemanticViewer({ simbolos = [], erros = [] }) {
  const [busca, setBusca] = useState('');

  const filtrados = simbolos.filter((s) => {
    if (!busca) return true;
    const term = busca.toLowerCase();
    return (
      s.nome.toLowerCase().includes(term) ||
      s.tipo.toLowerCase().includes(term) ||
      s.categoria.toLowerCase().includes(term) ||
      s.escopo.toLowerCase().includes(term)
    );
  });

  return (
    <div className="h-full flex flex-col bg-[#10141d] overflow-hidden select-text font-mono">
      {/* Barra de controle */}
      <div className="p-2.5 px-3 bg-[#181d28] border-b border-[#262c3d] flex items-center justify-between gap-3 text-xs">
        <div className="flex items-center gap-2">
          <span className="font-bold text-slate-300">Símbolos Registrados:</span>
          <span className="px-2 py-0.5 rounded bg-cyan-500/20 text-cyan-300 font-bold border border-cyan-500/30">
            {simbolos.length}
          </span>
          <span className="ml-2 font-bold text-slate-300">Erros Semânticos:</span>
          <span className={`px-2 py-0.5 rounded font-bold border ${
            erros.length === 0
              ? 'bg-emerald-500/20 text-emerald-300 border-emerald-500/30'
              : 'bg-rose-500/20 text-rose-300 border-rose-500/30'
          }`}>
            {erros.length}
          </span>
        </div>

        <input
          type="text"
          placeholder="Buscar símbolo..."
          value={busca}
          onChange={(e) => setBusca(e.target.value)}
          className="bg-[#0e1118] border border-[#262c3d] rounded px-2.5 py-1 text-xs text-slate-200 placeholder-slate-500 focus:outline-none focus:border-cyan-500/60 w-44"
        />
      </div>

      {/* Tabela de Símbolos por Escopo */}
      <div className="flex-1 overflow-y-auto">
        <table className="w-full text-left border-collapse text-[11px]">
          <thead className="sticky top-0 bg-[#161a24] text-slate-400 font-semibold border-b border-[#262c3d] shadow-sm">
            <tr>
              <th className="py-2 px-3">Identificador</th>
              <th className="py-2 px-3">Tipo de Dado</th>
              <th className="py-2 px-3">Categoria</th>
              <th className="py-2 px-3">Escopo (Nível)</th>
              <th className="py-2 px-3 text-right">Linha Decl.</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[#1e2330]">
            {filtrados.length === 0 ? (
              <tr>
                <td colSpan={5} className="py-8 text-center text-slate-500 text-xs">
                  Nenhum identificador registrado ou encontrado na busca.
                </td>
              </tr>
            ) : (
              filtrados.map((s, idx) => {
                let badgeTipo = 'bg-slate-800 text-slate-300';
                if (s.tipo === 'integer') badgeTipo = 'bg-orange-950/60 text-orange-300 border-orange-500/30';
                else if (s.tipo === 'real') badgeTipo = 'bg-amber-950/60 text-amber-300 border-amber-500/30';
                else if (s.tipo === 'string') badgeTipo = 'bg-emerald-950/60 text-emerald-300 border-emerald-500/30';
                else if (s.tipo === 'char') badgeTipo = 'bg-teal-950/60 text-teal-300 border-teal-500/30';
                else if (s.tipo === 'boolean') badgeTipo = 'bg-purple-950/60 text-purple-300 border-purple-500/30';

                return (
                  <tr key={idx} className="hover:bg-[#151923] transition-colors">
                    <td className="py-1.5 px-3 font-bold text-sky-300">{s.nome}</td>
                    <td className="py-1.5 px-3">
                      <span className={`px-2 py-0.5 rounded text-[10px] font-semibold border ${badgeTipo}`}>
                        {s.tipo}
                      </span>
                    </td>
                    <td className="py-1.5 px-3 text-slate-300">{s.categoria}</td>
                    <td className="py-1.5 px-3 text-slate-400">
                      {s.escopo} (nv {s.nivel})
                    </td>
                    <td className="py-1.5 px-3 text-right text-slate-400">{s.linha}</td>
                  </tr>
                );
              })
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
