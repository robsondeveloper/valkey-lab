/**
 * Formata a resposta (já convertida em JSON pelo backend) no estilo do `valkey-cli`:
 *   (nil), (integer) 3, "texto", 1) "a"  2) "b", 1# "campo" => "valor", (empty array)
 */
const RESPOSTAS_DE_STATUS = new Set(['OK', 'PONG', 'QUEUED']);

export function formatarResposta(valor: unknown): string[] {
  return formatar(valor, '');
}

function formatar(valor: unknown, recuo: string): string[] {
  if (valor === null || valor === undefined) {
    return ['(nil)'];
  }
  if (typeof valor === 'number') {
    return [Number.isInteger(valor) ? `(integer) ${valor}` : `(double) ${valor}`];
  }
  if (typeof valor === 'boolean') {
    return [valor ? '(true)' : '(false)'];
  }
  if (typeof valor === 'string') {
    return [RESPOSTAS_DE_STATUS.has(valor) ? valor : JSON.stringify(valor)];
  }
  if (Array.isArray(valor)) {
    if (!valor.length) return ['(empty array)'];
    return valor.flatMap((item, i) => prefixar(`${i + 1}) `, formatar(item, recuo), recuo));
  }
  if (typeof valor === 'object') {
    const entradas = Object.entries(valor as Record<string, unknown>);
    if (!entradas.length) return ['(empty hash)'];
    return entradas.flatMap(([chave, item], i) =>
      prefixar(`${i + 1}# ${JSON.stringify(chave)} => `, formatar(item, recuo), recuo),
    );
  }
  return [String(valor)];
}

/** Coloca o prefixo na primeira linha e alinha as linhas seguintes (respostas aninhadas). */
function prefixar(prefixo: string, linhas: string[], recuo: string): string[] {
  const espacos = ' '.repeat(prefixo.length);
  return linhas.map((linha, i) =>
    i === 0 ? `${recuo}${prefixo}${linha}` : `${recuo}${espacos}${linha}`,
  );
}
