import React from 'react';
import { Layers, CheckCircle2, ShieldCheck, AlertOctagon, FileCode } from 'lucide-react';

export function MetricsCards({ totalTokens, statusSintatico, statusSemantico, totalErros, totalLinhas }) {
  const cards = [
    {
      label: 'Tokens Reconhecidos',
      value: totalTokens,
      icon: Layers,
      color: 'text-sky-400',
      bg: 'bg-sky-500/10 border-sky-500/20'
    },
    {
      label: 'Sintático SLR(1)',
      value: statusSintatico ? 'OK' : 'ERRO',
      icon: CheckCircle2,
      color: statusSintatico ? 'text-emerald-400' : 'text-rose-400',
      bg: statusSintatico ? 'bg-emerald-500/10 border-emerald-500/20' : 'bg-rose-500/15 border-rose-500/30'
    },
    {
      label: 'Análise Semântica',
      value: statusSemantico ? 'OK' : 'ERRO',
      icon: ShieldCheck,
      color: statusSemantico ? 'text-cyan-400' : 'text-rose-400',
      bg: statusSemantico ? 'bg-cyan-500/10 border-cyan-500/20' : 'bg-rose-500/15 border-rose-500/30'
    },
    {
      label: 'Erros Totais',
      value: totalErros,
      icon: AlertOctagon,
      color: totalErros > 0 ? 'text-rose-400' : 'text-emerald-400',
      bg: totalErros > 0 ? 'bg-rose-500/15 border-rose-500/30' : 'bg-emerald-500/10 border-emerald-500/20'
    },
    {
      label: 'Linhas de Código',
      value: totalLinhas,
      icon: FileCode,
      color: 'text-teal-400',
      bg: 'bg-teal-500/10 border-teal-500/20'
    }
  ];

  return (
    <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-3 shrink-0">
      {cards.map((c, i) => {
        const Icon = c.icon;
        return (
          <div key={i} className={`panel-card p-3 flex items-center gap-3 border ${c.bg}`}>
            <div className={`p-2 bg-slate-950/60 border border-white/5 ${c.color} shrink-0`}>
              <Icon className="w-4 h-4" />
            </div>
            <div className="min-w-0 flex-1">
              <p className="text-[11px] font-semibold text-slate-400 tracking-tight truncate">{c.label}</p>
              <p className={`text-lg font-bold font-['Outfit'] ${c.color} leading-none mt-1`}>{c.value}</p>
            </div>
          </div>
        );
      })}
    </div>
  );
}
