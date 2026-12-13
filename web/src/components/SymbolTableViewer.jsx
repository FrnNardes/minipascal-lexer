import React from 'react';

export function SymbolTableViewer({ simbolos }) {
  return (
    <div className="p-4 flex flex-col h-full bg-[#131722] select-none overflow-hidden">
      <div className="flex justify-between items-center pb-3 border-b border-[#262c3d]">
        <div className="flex items-center gap-2">
          <span className="text-xs font-semibold text-slate-200">Tabela de Símbolos (Identificadores)</span>
        </div>
        <span className="text-[11px] bg-indigo-500/15 text-indigo-300 border border-indigo-500/30 px-2 py-0.5 font-mono font-semibold">
          {simbolos.length} entradas
        </span>
      </div>

      <div className="flex-1 overflow-auto mt-3 border border-[#262c3d] bg-[#0b0d14]">
        <table className="w-full text-left text-xs">
          <thead className="bg-[#1a1f2c] text-slate-300 font-medium sticky top-0 border-b border-[#262c3d]">
            <tr>
              <th className="py-2.5 px-3">Identificador (Chave Hash)</th>
              <th className="py-2.5 px-3 w-28">1ª Linha</th>
              <th className="py-2.5 px-3 w-28 text-right">Ocorrências</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[#1a1f2c] font-mono">
            {simbolos.length === 0 ? (
              <tr>
                <td colSpan="3" className="py-8 text-center text-slate-500">
                  Nenhum identificador registrado ainda.
                </td>
              </tr>
            ) : (
              simbolos.map((s, index) => (
                <tr key={index} className="hover:bg-[#151924] transition-colors">
                  <td className="py-2 px-3 font-semibold text-sky-400">
                    {s.chave}
                  </td>
                  <td className="py-2 px-3 text-slate-400">
                    Linha {s.primeiraLinha}
                  </td>
                  <td className="py-2 px-3 text-right font-semibold text-purple-400">
                    {s.ocorrencias}x
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
