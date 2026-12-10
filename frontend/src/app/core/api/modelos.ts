/**
 * Tipos do contrato da API (docs/API.md). Os nomes dos campos seguem exatamente o backend.
 */

/** Envelope didático: o payload + os comandos enviados ao Valkey + o tempo gasto. */
export interface Resultado<T> {
  dados: T;
  comandos: string[];
  duracaoMs: number;
}

export interface ErroApi {
  status: number;
  mensagem: string;
}

export interface Remocao {
  chave: string;
  removida: boolean;
}

export interface Limpeza {
  chavesRemovidas: number;
}

// ---------- Sistema ----------
export interface InfoServidor {
  versao: string;
  modo: string;
  porta: number;
  uptimeSegundos: number;
  clientesConectados: number;
  memoriaUsada: string;
  memoriaMaxima: string;
  politicaDespejo: string;
  totalChaves: number;
  chavesLab: number;
  comandosProcessados: number;
  persistenciaAof: boolean;
}

export interface Ping {
  resposta: string;
  latenciaMs: number;
}

export interface Exemplos {
  chavesCriadas: number;
}

// ---------- Cache ----------
export interface Cidade {
  id: string;
  nome: string;
}

export interface Clima {
  cidadeId: string;
  cidade: string;
  temperatura: number;
  condicao: string;
  umidade: number;
  consultadoEm: string;
}

export interface ClimaResultado {
  origem: 'CACHE' | 'FONTE';
  chave: string;
  ttlRestante: number;
  clima: Clima;
}

export interface EntradaCache {
  chave: string;
  cidadeId: string;
  ttlRestante: number;
}

// ---------- Contadores / rate limit ----------
export interface Contador {
  nome: string;
  chave: string;
  valor: number;
}

export interface RateLimit {
  usuario: string;
  chave: string;
  permitido: boolean;
  contagem: number;
  limite: number;
  restantes: number;
  ttlRestante: number;
}

// ---------- Hashes ----------
export interface Produto {
  id: string;
  nome: string;
  preco: number;
}

export interface ItemCarrinho {
  produtoId: string;
  nome: string;
  preco: number;
  quantidade: number;
  subtotal: number;
}

export interface Carrinho {
  usuario: string;
  chave: string;
  itens: ItemCarrinho[];
  quantidadeTotal: number;
  valorTotal: number;
  ttlRestante: number;
}

// ---------- Listas ----------
export interface Tarefa {
  id: string;
  descricao: string;
  urgente: boolean;
  criadaEm: string;
}

export interface Fila {
  /** Ordem crua do LRANGE 0 -1: índice 0 = LEFT; último = RIGHT = próxima a ser processada. */
  pendentes: Tarefa[];
  /** Índice 0 = processada mais recentemente. */
  concluidas: Tarefa[];
  totalPendentes: number;
}

// ---------- Sets ----------
export interface Curso {
  curso: string;
  chave: string;
  alunos: string[];
  total: number;
}

export interface MembroConjunto {
  curso: string;
  aluno: string;
  alterado: boolean;
  total: number;
}

export type TipoOperacaoConjunto = 'INTERSECAO' | 'UNIAO' | 'DIFERENCA';

export interface OperacaoConjunto {
  tipo: TipoOperacaoConjunto;
  comando: string;
  cursos: string[];
  resultado: string[];
}

// ---------- Sorted sets ----------
export interface JogadorRanking {
  posicao: number | null;
  jogador: string;
  pontos: number;
}

export interface Ranking {
  jogadores: JogadorRanking[];
  totalJogadores: number;
}

// ---------- Pub/Sub ----------
export interface Publicacao {
  canal: string;
  chaveCanal: string;
  receptores: number;
}

export interface MensagemChat {
  canal: string;
  autor: string;
  texto: string;
  enviadaEm: string;
}

export interface Canal {
  canal: string;
  chaveCanal: string;
  inscritos: number;
}

// ---------- Streams ----------
export interface EventoStream {
  id: string;
  timestamp: string;
  campos: Record<string, string>;
}

export interface Stream {
  chave: string;
  tamanho: number;
  eventos: EventoStream[];
}

export interface GrupoStream {
  nome: string;
  consumidores: number;
  pendentes: number;
  ultimoIdEntregue: string;
  lag: number | null;
}

export interface Confirmacao {
  grupo: string;
  confirmados: number;
}

export interface Pendente {
  id: string;
  consumidor: string;
  ociosoMs: number;
  entregas: number;
}

// ---------- Explorador ----------
export type TipoValkey = 'string' | 'hash' | 'list' | 'set' | 'zset' | 'stream';

export interface Chave {
  chave: string;
  tipo: TipoValkey | string;
  ttl: number;
}

export interface ValorChave {
  chave: string;
  tipo: string;
  ttl: number;
  valor: unknown;
}

export interface MembroZset {
  membro: string;
  score: number;
}

export interface Console {
  comando: string;
  resposta: unknown;
  erro: string | null;
}
