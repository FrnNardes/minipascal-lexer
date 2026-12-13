import React, { useState } from 'react';

export function TokenTable({ tokens }) {
  const [filterType, setFilterType] = useState('TODOS');
  const [searchTerm, setSearchTerm] = useState('');

  const filteredTokens = tokens.filter((t) => {
    const matchesCategory = filterType === 'TODOS' || t.tipo === filterType;
    const matchesSearch = t.lexema.toLowerCase().includes(searchTerm.toLowerCase());
    return matchesCategory && matchesSearch;
  });

  const categories = [
    { id: 'TODOS', label: 'Todas as Categorias' },
    { id: 'PALAVRA_RESERVADA', label: 'Palavras Reservadas' },
    { id: 'IDENTIFICADOR', label: 'Identificadores' },
    { id: 'NUMERO_INTEIRO', label: 'Números Inteiros' },
    { id: 'NUMERO_REAL', label: 'Números Reais' },
    { id: 'OPERADOR_ARITMETICO', label: 'Operadores Aritméticos' },
    { id: 'OPERADOR_RELACIONAL', label: 'Operadores Relacionais' },
    { id: 'ERRO_LEXICO', label: 'Erros Léxicos' }
  ];

  return (
    <div className="p-4 flex flex-col h-full bg-[#131722] overflow-hidden select-none">
      <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center pb-3 border-b border-[#262c3d] gap-3">
        <div className="flex items-center gap-2">
          <span className="text-xs font-semibold text-slate-200">Tokens Reconhecidos</span>
          <span className="text-[11px] bg-indigo-500/15 text-indigo-300 border border-indigo-500/30 px-2 py-0.5 font-mono font-semibold">
            {filteredTokens.length}
          </span>
        </div>

        {/* Campo de Busca & Filtro */}
        <div className="flex items-center gap-2.5 w-full sm:w-auto">
          <div className="flex-1 sm:w-44">
            <input
              type="text"
              placeholder="Buscar lexema..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              className="w-full bg-[#1a1f2c] text-xs text-slate-200 border border-[#262c3d] px-3 py-1.5 focus:outline-none focus:border-indigo-500 font-mono placeholder:text-slate-500"
            />
          </div>

          <select
            value={filterType}
            onChange={(e) => setFilterType(e.target.value)}
            className="bg-[#1a1f2c] text-xs text-slate-300 border border-[#262c3d] px-2.5 py-1.5 focus:outline-none cursor-pointer focus:border-indigo-500"
          >
            {categories.map((c) => (
              <option key={c.id} value={c.id}>{c.label}</option>
            ))}
          </select>
        </div>
      </div>

      {/* Tabela de Saída */}
      <div className="flex-1 overflow-auto mt-3 border border-[#262c3d] bg-[#0b0d14]">
        <table className="w-full text-left text-xs">
          <thead className="bg-[#1a1f2c] text-slate-300 font-medium sticky top-0 border-b border-[#262c3d]">
            <tr>
              <th className="py-2.5 px-3 w-16 text-slate-400 font-mono">Linha</th>
              <th className="py-2.5 px-3 w-16 text-slate-400 font-mono">Coluna</th>
              <th className="py-2.5 px-3">Lexema</th>
              <th className="py-2.5 px-3">Categoria / Token</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[#1a1f2c] font-mono">
            {filteredTokens.length === 0 ? (
              <tr>
                <td colSpan="4" className="py-8 text-center text-slate-500">
                  Nenhum token encontrado.
                </td>
              </tr>
            ) : (
              filteredTokens.map((t, index) => (
                <tr key={index} className="hover:bg-[#151924] transition-colors">
                  <td className="py-2 px-3 text-slate-500">{t.linha}</td>
                  <td className="py-2 px-3 text-slate-500">{t.coluna}</td>
                  <td className="py-2 px-3 font-semibold text-slate-200">
                    "{t.lexema}"
                  </td>
                  <td className="py-2 px-3">
                    <span className={`px-2 py-0.5 text-[11px] font-sans font-semibold inline-block badge-${t.tipo}`}>
                      {t.tipo}
                    </span>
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
