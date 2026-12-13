import React from 'react';
import { Play, Download, Trash2, Code } from 'lucide-react';

export function Header({ onAnalyze, onClear, onExport, onLoadPreset }) {
  const presets = [
    {
      label: '1. Procedimentos & Escopo (OK)',
      code: `program TesteProcedimentos;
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
end.`
    },
    {
      label: '2. Precedência & Lógica (OK)',
      code: `program TestePrecedencia;
var
  i, j, k: integer;
  x, y, z: real;
  flag: boolean;
begin
  i := 10 + 5 * 2;
  j := (10 + 5) * 2;
  k := 100 div 3 mod 5;
  x := 3.14 * 2.0 + 1.5 / 0.5;
  y := -(x + 1.0);
  flag := (i > j) or (k <= 10) and not (x = y);
  if flag then
  begin
    writeln("Precedencia avaliada com sucesso: ", i, j, k);
  end;
end.`
    },
    {
      label: '3. Exemplo Piloto da Disciplina (OK)',
      code: `Program Piloto;
var
  cont, total: integer;
  Nota1, Nota2, Media_das_medias, med: real;
begin
  media_das_medias := 0;
  writeln("******** ENTRADA DE DADOS ***************");
  writeln("Digite o total de alunos");
  read(total);
  for cont=1 to total do
  begin
    writeln("Digite os valores da primeira nota do aluno ", cont);
    read(Nota1);
    writeln("Digite os valores da segunda nota do aluno ", cont);
    read(Nota2);
    med := (Nota1+Nota2)/2.0;
    media_das_medias := media_das_medias + med;
    write("Media = ",med);
  end;
  write("Media Geral = ", Media_das_medias/total);
end.`
    },
    {
      label: '4. Erro Sintático (Faltando ;)',
      code: `program TesteErroSintatico;
var
  x, y: integer;
begin
  x := 10
  y := 20;
  writeln(x + y);
end.`
    },
    {
      label: '5. Erro Semântico (Não Declarada / Duplicada)',
      code: `program TesteNaoDeclarada;
var
  a, b: integer;
  a: real;
begin
  a := 10;
  b := 20;
  total := a + b;
  writeln(total);
end.`
    },
    {
      label: '6. Erro Semântico (Tipos Incompatíveis)',
      code: `program TesteTiposIncompativeis;
var
  num: integer;
  msg: string;
begin
  msg := "Ola mundo";
  num := msg;
  if num + 5 then
  begin
    writeln("Condicao invalida");
  end;
end.`
    },
    {
      label: '7. Erro Semântico (Parâmetros de Procedimento)',
      code: `program TesteParametrosProc;
var
  x: integer;

procedure Atualizar(var ref: integer; incremento: integer);
begin
  ref := ref + incremento;
end;

begin
  x := 5;
  Atualizar(100, 10);
  Atualizar(x);
end.`
    }
  ];

  return (
    <header className="h-11 px-3 bg-[#131722] border border-[#262c3d] flex items-center justify-between shrink-0 select-none">
      <div className="flex items-center gap-2">
        <Code className="w-4 h-4 text-purple-400" />
        <h1 className="text-xs font-semibold text-slate-200">
          MiniPascal Compiler
        </h1>
        <span className="text-[10px] font-mono text-purple-300 bg-purple-950/60 px-1.5 py-0.5 border border-purple-500/30 rounded">
          SLR(1) + Semântico
        </span>
      </div>

      <div className="flex items-center gap-2">
        <select 
          onChange={(e) => {
            if (e.target.value !== "") {
              onLoadPreset(presets[parseInt(e.target.value)].code);
              e.target.value = "";
            }
          }}
          className="bg-[#1a1f2c] text-slate-300 text-xs border border-[#262c3d] px-2 py-1 focus:outline-none cursor-pointer hover:border-purple-500/50 rounded"
          defaultValue=""
        >
          <option value="" disabled>Carregar Exemplo de Teste...</option>
          {presets.map((p, idx) => (
            <option key={idx} value={idx}>{p.label}</option>
          ))}
        </select>

        <button onClick={onAnalyze} className="btn-action-primary text-xs py-1 px-3">
          <Play className="w-3 h-3 fill-current" />
          Compilar (F5)
        </button>

        <button onClick={onExport} className="btn-action text-xs py-1 px-3">
          <Download className="w-3 h-3 text-sky-400" />
          Salvar Tokens .txt
        </button>

        <button onClick={onClear} className="btn-action text-xs py-1 px-2.5 text-slate-400 hover:text-red-400" title="Limpar">
          <Trash2 className="w-3.5 h-3.5" />
        </button>
      </div>
    </header>
  );
}
