import React from 'react';
import { FileCode2 } from 'lucide-react';

export function CodeEditor({ code, onChange }) {
  const lines = code.split('\n');

  const handleDragOver = (e) => e.preventDefault();
  const handleDrop = (e) => {
    e.preventDefault();
    if (e.dataTransfer.files && e.dataTransfer.files[0]) {
      const file = e.dataTransfer.files[0];
      const reader = new FileReader();
      reader.onload = (event) => onChange(event.target.result);
      reader.readAsText(file);
    }
  };

  return (
    <div className="panel-card flex flex-col h-full overflow-hidden border border-[#262c3d]">
      {/* Header do Editor */}
      <div className="h-10 px-3.5 bg-[#1a1f2c] border-b border-[#262c3d] flex justify-between items-center text-xs text-slate-300 select-none shrink-0">
        <div className="flex items-center gap-2 font-semibold text-slate-200">
          <FileCode2 className="w-4 h-4 text-indigo-400" />
          <span>código_fonte.pas</span>
        </div>
        <span className="text-[11px] text-slate-400 font-mono">MiniPascal</span>
      </div>

      <div 
        className="flex-1 flex overflow-hidden relative bg-[#131722]"
        onDragOver={handleDragOver}
        onDrop={handleDrop}
      >
        {/* Line numbers gutter com mais espaçamento (w-12, pr-3) */}
        <div className="py-3 pl-2 pr-3 bg-[#0b0d14] text-slate-500 select-none font-mono text-xs text-right border-r border-[#262c3d] w-12 shrink-0">
          {lines.map((_, i) => (
            <div key={i} className="h-6 leading-6">{i + 1}</div>
          ))}
        </div>

        {/* Textarea com recuo interno maior à esquerda (pl-5) para afastar do indicador de linha */}
        <textarea
          value={code}
          onChange={(e) => onChange(e.target.value)}
          spellCheck="false"
          placeholder="// Digite ou cole o código MiniPascal aqui..."
          className="flex-1 bg-transparent py-3 pr-4 pl-5 text-xs font-mono text-slate-100 focus:outline-none resize-none leading-6 scrollbar-thin"
        />
      </div>
    </div>
  );
}
