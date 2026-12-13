import React, { useState } from 'react';

export function SlrStackVisualizer({ passos = [], sucesso = false }) {
  const [busca, setBusca] = useState('');

  const passosFiltrados = passos.filter((p) => {
    if (!busca) return true;
    const term = busca.toLowerCase();
    return (
      String(p.passo).includes(term) ||
      p.estados.toLowerCase().includes(term) ||
      p.simbolos.toLowerCase().includes(term) ||
      p.token.toLowerCase().includes(term) ||
      p.acao.toLowerCase().includes(term)
    );
  });

  return (
    <div className="h-full flex flex-col bg-[#10141d] overflow-hidden select-text font-mono">
      {/* Barra de controle / estatísticas */}
      <div className="p-2.5 px-3 bg-[#181d28] border-b border-[#262c3d] flex items-center justify-between gap-3 text-xs">
        <div className="flex items-center gap-2">
          <span className="font-bold text-slate-300">Total de Passos:</span>
          <span className="px-2 py-0.5 rounded bg-purple-500/20 text-purple-300 font-bold border border-purple-500/30">
            {passos.length}
          </span>
          <span className="ml-2 font-bold text-slate-300">Status:</span>
          <span className={`px-2 py-0.5 rounded font-bold border ${
            sucesso
              ? 'bg-emerald-500/20 text-emerald-300 border-emerald-500/30'
              : 'bg-rose-500/20 text-rose-300 border-rose-500/30'
          }`}>
            {sucesso ? 'Aceito (acc)' : 'Erro Sintático'}
          </span>
        </div>

        <input
          type="text"
          placeholder="Filtrar passos..."
          value={busca}
          onChange={(e) => setBusca(e.target.value)}
          className="bg-[#0e1118] border border-[#262c3d] rounded px-2.5 py-1 text-xs text-slate-200 placeholder-slate-500 focus:outline-none focus:border-purple-500/60 w-44"
        />
      </div>

      {/* Tabela de Passos */}
      <div className="flex-1 overflow-y-auto">
        <table className="w-full text-left border-collapse text-[11px]">
          <thead className="sticky top-0 bg-[#161a24] text-slate-400 font-semibold border-b border-[#262c3d] shadow-sm">
            <tr>
              <th className="py-2 px-3 w-16"># Passo</th>
              <th className="py-2 px-3 w-1/4">Pilha de Estados</th>
              <th className="py-2 px-3 w-1/4">Pilha de Símbolos</th>
              <th className="py-2 px-3 w-1/5">Token de Entrada</th>
              <th className="py-2 px-3">Ação SLR(1)</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[#1e2330]">
            {passosFiltrados.length === 0 ? (
              <tr>
                <td colSpan={5} className="py-8 text-center text-slate-500 text-xs">
                  Nenhum passo executado ou correspondente à busca.
                </td>
              </tr>
            ) : (
              passosFiltrados.map((p) => {
                const ehShift = p.acao.startsWith('s');
                const ehReduce = p.acao.startsWith('r');
                const ehAcc = p.acao === 'acc';
                const ehErro = p.acao === 'ERRO';

                let corAcao = 'text-slate-300';
                if (ehShift) corAcao = 'text-purple-300 font-bold';
                else if (ehReduce) corAcao = 'text-sky-300 font-bold';
                else if (ehAcc) corAcao = 'text-emerald-400 font-extrabold';
                else if (ehErro) corAcao = 'text-rose-400 font-extrabold';

                return (
                  <tr key={p.passo} className="hover:bg-[#151923] transition-colors">
                    <td className="py-1.5 px-3 text-slate-400">{p.passo}</td>
                    <td className="py-1.5 px-3 text-slate-300 max-w-[200px] truncate" title={p.estados}>
                      {p.estados}
                    </td>
                    <td className="py-1.5 px-3 text-slate-300 max-w-[200px] truncate" title={p.simbolos}>
                      {p.simbolos}
                    </td>
                    <td className="py-1.5 px-3 text-amber-300">{p.token}</td>
                    <td className={`py-1.5 px-3 ${corAcao}`}>{p.acao}</td>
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
