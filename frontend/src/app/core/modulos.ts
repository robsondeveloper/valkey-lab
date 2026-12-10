/** Tipo visual de um módulo — corresponde ao tipo de dado do Valkey que ele explora. */
export type TipoModulo =
  | 'string'
  | 'hash'
  | 'list'
  | 'set'
  | 'zset'
  | 'stream'
  | 'pubsub'
  | 'sistema';

export interface ModuloLab {
  rota: string;
  titulo: string;
  tipo: TipoModulo;
  /** Padrão das chaves que o módulo cria — a navegação é desenhada como um "keyspace". */
  padrao: string;
  /** O que o aluno aprende ali, em uma frase. */
  aprende: string;
  grupo: 'Estruturas de dados' | 'Mensageria' | 'Ferramentas';
  /** Texto da etiqueta quando o módulo não é de um tipo de dado (ex.: explorador). */
  rotuloTag?: string;
}

export const ROTULO_TIPO: Record<TipoModulo, string> = {
  string: 'STRING',
  hash: 'HASH',
  list: 'LIST',
  set: 'SET',
  zset: 'ZSET',
  stream: 'STREAM',
  pubsub: 'PUBSUB',
  sistema: 'INFO',
};

export const MODULOS: readonly ModuloLab[] = [
  {
    rota: 'cache',
    titulo: 'Cache com TTL',
    tipo: 'string',
    padrao: 'lab:cache:clima:*',
    aprende: 'Cache-aside com GET/SET EX: a mesma consulta cai de ~1500 ms para ~1 ms.',
    grupo: 'Estruturas de dados',
  },
  {
    rota: 'contadores',
    titulo: 'Contadores e rate limit',
    tipo: 'string',
    padrao: 'lab:contador:*',
    aprende: 'INCR atômico para contadores e para limitar requisições por janela de tempo.',
    grupo: 'Estruturas de dados',
  },
  {
    rota: 'hashes',
    titulo: 'Carrinho com hashes',
    tipo: 'hash',
    padrao: 'lab:carrinho:*',
    aprende: 'Um objeto em uma chave: campos independentes com HSET, HINCRBY e HDEL.',
    grupo: 'Estruturas de dados',
  },
  {
    rota: 'listas',
    titulo: 'Fila com listas',
    tipo: 'list',
    padrao: 'lab:fila:*',
    aprende: 'Fila de tarefas com LPUSH/RPUSH e LMOVE atômico entre listas.',
    grupo: 'Estruturas de dados',
  },
  {
    rota: 'conjuntos',
    titulo: 'Turmas com sets',
    tipo: 'set',
    padrao: 'lab:curso:*',
    aprende: 'Membros únicos e álgebra de conjuntos: SINTER, SUNION e SDIFF.',
    grupo: 'Estruturas de dados',
  },
  {
    rota: 'ranking',
    titulo: 'Ranking com sorted sets',
    tipo: 'zset',
    padrao: 'lab:ranking',
    aprende: 'Placar sempre ordenado com ZINCRBY, ZREVRANGE e consultas por faixa de pontos.',
    grupo: 'Estruturas de dados',
  },
  {
    rota: 'pubsub',
    titulo: 'Chat com Pub/Sub',
    tipo: 'pubsub',
    padrao: 'lab:chat:*',
    aprende: 'Mensagens em tempo real com PUBLISH/SUBSCRIBE — e por que elas se perdem.',
    grupo: 'Mensageria',
  },
  {
    rota: 'streams',
    titulo: 'Pedidos com streams',
    tipo: 'stream',
    padrao: 'lab:stream:pedidos',
    aprende: 'Log de eventos persistente com grupos de consumidores, XREADGROUP e XACK.',
    grupo: 'Mensageria',
  },
  {
    rota: 'explorador',
    titulo: 'Explorador e console',
    tipo: 'sistema',
    padrao: 'lab:*',
    aprende: 'SCAN no keyspace, inspeção de qualquer chave e um valkey-cli no navegador.',
    grupo: 'Ferramentas',
    rotuloTag: 'SCAN',
  },
];
