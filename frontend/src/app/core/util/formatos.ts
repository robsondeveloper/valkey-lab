/** Formata um TTL do Valkey (segundos) para leitura humana. -1 e -2 têm significado especial. */
export function formatarTtl(ttl: number): string {
  if (ttl === -1) return 'sem expiração';
  if (ttl === -2) return 'não existe';
  if (ttl < 60) return `${ttl}s`;
  const minutos = Math.floor(ttl / 60);
  const segundos = ttl % 60;
  if (minutos < 60) return segundos ? `${minutos}min ${segundos}s` : `${minutos}min`;
  const horas = Math.floor(minutos / 60);
  return `${horas}h ${minutos % 60}min`;
}

/** Duração em ms com precisão adequada à escala (0.42 ms, 12 ms, 1503 ms). */
export function formatarDuracao(ms: number | null): string {
  if (ms === null || Number.isNaN(ms)) return '—';
  if (ms < 1) return `${ms.toFixed(2)} ms`;
  if (ms < 10) return `${ms.toFixed(1)} ms`;
  return `${Math.round(ms)} ms`;
}

/** Faixa de latência usada para colorir durações. */
export function faixaLatencia(ms: number | null): 'rapida' | 'media' | 'lenta' {
  if (ms === null || ms < 20) return 'rapida';
  if (ms < 300) return 'media';
  return 'lenta';
}

/**
 * Largura (0–100%) de uma barra de latência em escala logarítmica:
 * 0,1 ms ≈ 0% e 3000 ms ≈ 100%. Em escala linear, 2 ms nem apareceria ao lado de 1500 ms.
 */
export function larguraLatencia(ms: number | null): number {
  if (ms === null || ms <= 0) return 0;
  const min = Math.log10(0.1);
  const max = Math.log10(3000);
  const valor = (Math.log10(ms) - min) / (max - min);
  return Math.max(2, Math.min(100, valor * 100));
}

export function formatarMoeda(valor: number): string {
  return valor.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

/** Uptime em segundos → "2d 3h", "4h 12min", "35s". */
export function formatarUptime(segundos: number): string {
  const d = Math.floor(segundos / 86400);
  const h = Math.floor((segundos % 86400) / 3600);
  const m = Math.floor((segundos % 3600) / 60);
  if (d > 0) return `${d}d ${h}h`;
  if (h > 0) return `${h}h ${m}min`;
  if (m > 0) return `${m}min ${segundos % 60}s`;
  return `${segundos}s`;
}
