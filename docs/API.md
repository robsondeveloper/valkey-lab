# Contrato da API — Valkey Lab

Base: `/v1` (backend Quarkus em `http://localhost:28080`; no container do frontend, o nginx
encaminha `/v1/**` para o backend). Swagger UI: `http://localhost:28080/q/swagger-ui`.

Todas as chaves criadas pelo laboratório ficam no namespace `lab:` (ex.: `lab:cache:clima:cuiaba`).

## Convenções

### Envelope didático — `Resultado<T>`

Quase todo endpoint devolve o resultado embrulhado num envelope que mostra **quais comandos
foram enviados ao Valkey** e **quanto tempo a operação levou**:

```json
{
  "dados": { "...": "payload específico do endpoint" },
  "comandos": ["GET lab:cache:clima:cuiaba", "SET lab:cache:clima:cuiaba \"{...}\" EX 30"],
  "duracaoMs": 1503.2
}
```

- `comandos`: strings no formato do `valkey-cli` (argumentos com espaço vêm entre aspas; valores
  muito longos são truncados com `…`).
- Endpoints marcados como **(sem envelope)** devolvem o payload direto.

### Erro

```json
{ "status": 404, "mensagem": "Jogador não encontrado no ranking" }
```

Erros de validação (Bean Validation) retornam `400` no formato padrão do Quarkus
(`{ "title": "Constraint Violation", "status": 400, "violations": [{ "field": "...", "message": "..." }] }`).

### TTL

`ttl` / `ttlRestante` em segundos: `-1` = chave sem expiração, `-2` = chave não existe.

---

## 1. Sistema — `/v1/sistema`

| Método | Caminho | Corpo | Resposta |
|---|---|---|---|
| GET | `/v1/sistema/info` | — | `Resultado<InfoServidor>` |
| GET | `/v1/sistema/ping` | — | `Resultado<Ping>` |
| POST | `/v1/sistema/exemplos` | — | `Resultado<Exemplos>` — popula dados de exemplo em todos os módulos |
| DELETE | `/v1/sistema/dados` | — | `Resultado<Limpeza>` — remove todas as chaves `lab:*` (SCAN + DEL, nunca FLUSHALL) |

```ts
InfoServidor { versao: string; modo: string; porta: number; uptimeSegundos: number;
  clientesConectados: number; memoriaUsada: string; memoriaMaxima: string;
  politicaDespejo: string; totalChaves: number; chavesLab: number;
  comandosProcessados: number; persistenciaAof: boolean }
Ping { resposta: string; latenciaMs: number }
Exemplos { chavesCriadas: number }
Limpeza { chavesRemovidas: number }
```

## 2. Cache (Strings + TTL) — `/v1/cache`

Padrão *cache-aside* em frente a uma "API de clima" lenta (simulada, ~1,5 s).

| Método | Caminho | Corpo | Resposta |
|---|---|---|---|
| GET | `/v1/cache/cidades` | — | `Cidade[]` **(sem envelope)** |
| GET | `/v1/cache/clima/{cidadeId}?ttl=30` | — | `Resultado<ClimaResultado>` (`ttl` 5–300, padrão 30) |
| GET | `/v1/cache/clima` | — | `Resultado<EntradaCache[]>` — o que está em cache agora |
| DELETE | `/v1/cache/clima/{cidadeId}` | — | `Resultado<Remocao>` — invalida o cache |

```ts
Cidade { id: string; nome: string }            // ids: cuiaba, sao-paulo, rio-de-janeiro, manaus, porto-alegre, recife
ClimaResultado { origem: 'CACHE' | 'FONTE'; chave: string; ttlRestante: number; clima: Clima }
Clima { cidadeId: string; cidade: string; temperatura: number; condicao: string; umidade: number; consultadoEm: string /* ISO */ }
EntradaCache { chave: string; cidadeId: string; ttlRestante: number }
Remocao { chave: string; removida: boolean }
```

## 3. Contadores — `/v1/contadores`

`nome` segue `^[a-z0-9-]{1,30}$`. Chave: `lab:contador:{nome}`.

| Método | Caminho | Corpo | Resposta |
|---|---|---|---|
| GET | `/v1/contadores` | — | `Resultado<Contador[]>` |
| POST | `/v1/contadores/{nome}/incrementar?passo=1` | — | `Resultado<Contador>` (INCR / INCRBY) |
| POST | `/v1/contadores/{nome}/decrementar?passo=1` | — | `Resultado<Contador>` (DECR / DECRBY) |
| DELETE | `/v1/contadores/{nome}` | — | `Resultado<Remocao>` |

```ts
Contador { nome: string; chave: string; valor: number }
```

## 4. Rate limiting — `/v1/rate-limit`

Janela fixa com `INCR` + `EXPIRE ... NX`. Chave: `lab:ratelimit:{usuario}`.

| Método | Caminho | Corpo | Resposta |
|---|---|---|---|
| POST | `/v1/rate-limit/requisicoes` | `{ usuario: string; limite: number (1–100); janelaSegundos: number (1–300) }` | `200` se permitido, **`429`** se bloqueado — em ambos o corpo é `Resultado<RateLimit>` |

```ts
RateLimit { usuario: string; chave: string; permitido: boolean; contagem: number;
  limite: number; restantes: number; ttlRestante: number }
```

## 5. Hashes (carrinho de compras) — `/v1/carrinhos`

Chave: `lab:carrinho:{usuario}` — campo = `produtoId`, valor = quantidade. Expira em 30 min sem uso.

| Método | Caminho | Corpo | Resposta |
|---|---|---|---|
| GET | `/v1/carrinhos/produtos` | — | `Produto[]` **(sem envelope)** |
| GET | `/v1/carrinhos/{usuario}` | — | `Resultado<Carrinho>` |
| POST | `/v1/carrinhos/{usuario}/itens` | `{ produtoId: string; quantidade: number }` (pode ser negativa, ≠ 0) | `Resultado<Carrinho>` (HINCRBY; remove o campo se ficar ≤ 0) |
| DELETE | `/v1/carrinhos/{usuario}/itens/{produtoId}` | — | `Resultado<Carrinho>` (HDEL) |
| DELETE | `/v1/carrinhos/{usuario}` | — | `Resultado<Remocao>` |

```ts
Produto { id: string; nome: string; preco: number }
Carrinho { usuario: string; chave: string; itens: ItemCarrinho[]; quantidadeTotal: number;
  valorTotal: number; ttlRestante: number }
ItemCarrinho { produtoId: string; nome: string; preco: number; quantidade: number; subtotal: number }
```

## 6. Listas (fila de tarefas) — `/v1/filas`

Chaves: `lab:fila:pendentes` e `lab:fila:concluidas` (mantém só as 10 últimas com LTRIM).
Tarefa normal entra pela **esquerda** (`LPUSH`); urgente "fura a fila" entrando pela **direita** (`RPUSH`).
O processamento move atomicamente da direita de `pendentes` para a esquerda de `concluidas` (`LMOVE ... RIGHT LEFT`).

| Método | Caminho | Corpo | Resposta |
|---|---|---|---|
| GET | `/v1/filas` | — | `Resultado<Fila>` |
| POST | `/v1/filas/tarefas` | `{ descricao: string (1–120); urgente: boolean }` | `Resultado<Tarefa>` |
| POST | `/v1/filas/processamentos` | — | `Resultado<Tarefa \| null>` (`null` = fila vazia) |
| DELETE | `/v1/filas` | — | `Resultado<Limpeza>` |

```ts
Fila { pendentes: Tarefa[]; concluidas: Tarefa[]; totalPendentes: number }
// pendentes vem na ordem crua do LRANGE 0 -1: índice 0 = LEFT (fim da fila),
// último elemento = RIGHT = PRÓXIMA a ser processada.
// concluidas: índice 0 = processada mais recentemente.
Tarefa { id: string; descricao: string; urgente: boolean; criadaEm: string /* ISO */ }
```

## 7. Sets (alunos por curso) — `/v1/conjuntos`

`curso` e `aluno` seguem `^[a-z0-9-]{1,30}$`. Chave: `lab:curso:{curso}`.

| Método | Caminho | Corpo | Resposta |
|---|---|---|---|
| GET | `/v1/conjuntos/cursos` | — | `Resultado<Curso[]>` |
| POST | `/v1/conjuntos/cursos/{curso}/alunos` | `{ aluno: string }` | `Resultado<MembroConjunto>` (SADD) |
| DELETE | `/v1/conjuntos/cursos/{curso}/alunos/{aluno}` | — | `Resultado<MembroConjunto>` (SREM) |
| GET | `/v1/conjuntos/operacoes?tipo=INTERSECAO&cursos=java&cursos=angular` | — | `Resultado<OperacaoConjunto>` — `tipo`: `INTERSECAO` (SINTER), `UNIAO` (SUNION), `DIFERENCA` (SDIFF); mínimo 2 cursos |

```ts
Curso { curso: string; chave: string; alunos: string[] /* ordenado alfabeticamente */; total: number }
MembroConjunto { curso: string; aluno: string; alterado: boolean /* false = já existia (SADD) ou não existia (SREM) */; total: number }
OperacaoConjunto { tipo: 'INTERSECAO' | 'UNIAO' | 'DIFERENCA'; comando: string; cursos: string[]; resultado: string[] }
```

## 8. Sorted sets (ranking) — `/v1/ranking`

`jogador` segue `^[a-z0-9-]{1,30}$`. Chave: `lab:ranking`.

| Método | Caminho | Corpo | Resposta |
|---|---|---|---|
| GET | `/v1/ranking?top=10` | — | `Resultado<Ranking>` (`top` 1–100) |
| POST | `/v1/ranking/pontuacoes` | `{ jogador: string; pontos: number (≠ 0, pode ser negativo) }` | `Resultado<JogadorRanking>` (ZINCRBY) |
| GET | `/v1/ranking/jogadores/{jogador}` | — | `Resultado<JogadorRanking>` (404 se não existir) |
| DELETE | `/v1/ranking/jogadores/{jogador}` | — | `Resultado<Remocao>` |
| GET | `/v1/ranking/faixa?min=0&max=1000` | — | `Resultado<JogadorRanking[]>` (ZRANGE BYSCORE, ordem crescente; `posicao` = null) |

```ts
Ranking { jogadores: JogadorRanking[]; totalJogadores: number }
JogadorRanking { posicao: number | null /* 1 = líder */; jogador: string; pontos: number }
```

## 9. Pub/Sub (chat) — `/v1/pubsub`

`canal` segue `^[a-z0-9-]{1,30}$`. Canal no Valkey: `lab:chat:{canal}`.
Mensagens **não são persistidas**: quem não estiver inscrito no momento do PUBLISH perde a mensagem.

| Método | Caminho | Corpo | Resposta |
|---|---|---|---|
| POST | `/v1/pubsub/mensagens` | `{ canal: string; autor: string (1–30); texto: string (1–280) }` | `Resultado<Publicacao>` |
| GET | `/v1/pubsub/canais/{canal}/mensagens` | — | **SSE** (`text/event-stream`); cada evento `data:` é um `MensagemChat` em JSON |
| GET | `/v1/pubsub/canais` | — | `Resultado<Canal[]>` (PUBSUB CHANNELS + PUBSUB NUMSUB) |

```ts
Publicacao { canal: string; chaveCanal: string; receptores: number }
MensagemChat { canal: string; autor: string; texto: string; enviadaEm: string /* ISO */ }
Canal { canal: string; chaveCanal: string; inscritos: number }
```

## 10. Streams (eventos de pedidos) — `/v1/streams`

Chave: `lab:stream:pedidos`. `grupo` e `consumidor` seguem `^[a-z0-9-]{1,30}$`.
O grupo é criado automaticamente (`XGROUP CREATE ... 0 MKSTREAM`) na primeira leitura.

| Método | Caminho | Corpo | Resposta |
|---|---|---|---|
| POST | `/v1/streams/eventos` | `{ cliente: string (1–60); produto: string (1–60); valor: number (> 0) }` | `Resultado<EventoStream>` (XADD) |
| GET | `/v1/streams/eventos?quantidade=20` | — | `Resultado<Stream>` (XREVRANGE, mais recentes primeiro) |
| GET | `/v1/streams/grupos` | — | `Resultado<GrupoStream[]>` (XINFO GROUPS) |
| POST | `/v1/streams/grupos/{grupo}/leituras` | `{ consumidor: string; quantidade: number (1–10) }` | `Resultado<EventoStream[]>` (XREADGROUP `>`) |
| POST | `/v1/streams/grupos/{grupo}/confirmacoes` | `{ ids: string[] (≥ 1) }` | `Resultado<Confirmacao>` (XACK) |
| GET | `/v1/streams/grupos/{grupo}/pendentes` | — | `Resultado<Pendente[]>` (XPENDING) |
| DELETE | `/v1/streams` | — | `Resultado<Remocao>` — apaga o stream e seus grupos |

```ts
EventoStream { id: string /* ex.: 1765370000000-0 */; timestamp: string /* ISO, derivado do id */; campos: Record<string, string> }
Stream { chave: string; tamanho: number; eventos: EventoStream[] }
GrupoStream { nome: string; consumidores: number; pendentes: number; ultimoIdEntregue: string; lag: number | null }
Confirmacao { grupo: string; confirmados: number }
Pendente { id: string; consumidor: string; ociosoMs: number; entregas: number }
```

## 11. Explorador e console — `/v1/explorador`

| Método | Caminho | Corpo | Resposta |
|---|---|---|---|
| GET | `/v1/explorador/chaves?padrao=lab:*&limite=200` | — | `Resultado<Chave[]>` (SCAN MATCH + TYPE + TTL), ordenado por nome |
| GET | `/v1/explorador/valor?chave=lab:ranking` | — | `Resultado<ValorChave>` (404 se a chave não existir) |
| DELETE | `/v1/explorador/chaves?chave=lab:ranking` | — | `Resultado<Remocao>` |
| POST | `/v1/explorador/console` | `{ comando: string }` ex.: `HGETALL lab:carrinho:ana` | `Resultado<Console>`; `400` para comandos bloqueados (FLUSHALL, FLUSHDB, CONFIG, SHUTDOWN, DEBUG, MONITOR, SUBSCRIBE, ...) |

```ts
Chave { chave: string; tipo: 'string' | 'hash' | 'list' | 'set' | 'zset' | 'stream' | string; ttl: number }
ValorChave { chave: string; tipo: string; ttl: number; valor: unknown }
// valor por tipo: string → string; hash → Record<string,string>; list/set → string[];
// zset → { membro: string; score: number }[]; stream → EventoStream[]
Console { comando: string; resposta: unknown /* string | number | boolean | null | array | object */; erro: string | null }
// Erros do próprio Valkey (ex.: "ERR unknown command") vêm com status 200 e `erro` preenchido.
```
