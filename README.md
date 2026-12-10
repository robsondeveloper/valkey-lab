# Valkey Lab

Laboratório didático para aprender **[Valkey](https://valkey.io/)** na prática: um sistema web em que
cada tela exercita uma estrutura de dados do Valkey e **mostra os comandos exatos** enviados ao servidor,
junto com o tempo de resposta.

| Camada | Tecnologia |
|---|---|
| Banco em memória | Valkey 9.2 (`valkey/valkey:9.2-alpine`) |
| Backend | Java 25 + Quarkus 4.0.2 (cliente Redis do Quarkus — o Valkey fala o mesmo protocolo RESP) |
| Frontend | Angular 22 (standalone, signals, zoneless) servido por nginx |
| Infra | Docker Compose |

## O que é o Valkey?

O Valkey é um banco de dados **chave → valor em memória**, *open source* (licença BSD), mantido pela
Linux Foundation. Ele nasceu em 2024 como um *fork* do Redis 7.2.4, quando o Redis mudou de licença, e
continua compatível com os comandos e o protocolo do Redis. Por isso, clientes Redis (como o do Quarkus)
funcionam com o Valkey sem nenhuma adaptação.

Ideias centrais que o laboratório explora:

- **Tudo em memória** → leituras e escritas em microssegundos. A persistência em disco (RDB/AOF) é opcional.
- **Estruturas de dados, não só strings** → hashes, listas, sets, sorted sets, streams...
  Cada uma com comandos próprios e complexidade conhecida (O(1), O(log N)...).
- **Comandos atômicos** → o servidor executa um comando por vez; `INCR` nunca perde incrementos.
- **TTL** → qualquer chave pode expirar sozinha; a base de caches e rate limiting.

## Estrutura

```
valkey-lab/
├── backend/            # Quarkus 4 (Java 25)
├── frontend/           # Angular 22
├── valkey/valkey.conf  # configuração comentada do servidor
├── docs/API.md         # contrato da API REST
└── docker-compose.yml
```

## Como rodar

Pré-requisito: Docker com Compose. Não é preciso ter Java, Maven ou Node instalados — o build acontece
dentro dos containers.

```bash
docker compose up -d --build
```

| Serviço | Endereço | Porta padrão evitada |
|---|---|---|
| Frontend | http://localhost:24200 | 4200 |
| Backend (API) | http://localhost:28080/api | 8080 |
| Swagger UI | http://localhost:28080/q/swagger-ui | — |
| Health check | http://localhost:28080/q/health | — |
| Valkey | `localhost:26379` | 6379 |

As portas são publicadas apenas em `127.0.0.1`, ou seja, só esta máquina acessa. Os containers e o
volume usam o prefixo `valkey-lab` para não colidir com outros projetos.

Na tela inicial, clique em **Popular dados de exemplo** para ter o que explorar em todos os módulos.

### valkey-cli

Para conversar direto com o servidor, abra o cliente de linha de comando dentro do container:

```bash
docker exec -it valkey-lab-valkey valkey-cli -p 26379
127.0.0.1:26379> SCAN 0 MATCH lab:* COUNT 100
127.0.0.1:26379> MONITOR        # mostra, ao vivo, todos os comandos que o backend envia
```

### Parar

```bash
docker compose down        # para os containers e mantém os dados (volume valkey-lab_valkey-dados)
docker compose down -v     # para e apaga também os dados
```

## Roteiro de estudo

Cada tela tem uma seção **Conceito** com a explicação, a complexidade dos comandos e um painel
**Terminal** com tudo o que foi enviado ao Valkey. Todas as chaves do lab começam com `lab:`.

| # | Módulo | Estrutura | Cenário | Comandos principais |
|---|---|---|---|---|
| 1 | Cache | String + TTL | *Cache-aside* na frente de uma API de clima lenta (~1,5 s) | `GET`, `SET ... EX`, `TTL`, `DEL` |
| 2 | Contadores | String numérica | Visitas, curtidas, downloads | `INCR`, `INCRBY`, `DECR`, `MGET` |
| 3 | Rate limit | String + TTL | No máximo N requisições por janela; a próxima recebe HTTP 429 | `INCR`, `EXPIRE ... NX` |
| 4 | Carrinho | Hash | Um hash por usuário, um campo por produto | `HINCRBY`, `HDEL`, `HGETALL`, `EXPIRE` |
| 5 | Fila de tarefas | List | Produtor/consumidor FIFO, tarefa urgente "fura a fila" | `LPUSH`, `RPUSH`, `LMOVE`, `LTRIM`, `LRANGE` |
| 6 | Cursos | Set | Alunos por curso e operações de conjunto | `SADD`, `SREM`, `SINTER`, `SUNION`, `SDIFF` |
| 7 | Ranking | Sorted Set | Leaderboard de jogadores | `ZINCRBY`, `ZRANGE ... REV WITHSCORES`, `ZREVRANK`, `ZRANGE ... BYSCORE` |
| 8 | Chat | Pub/Sub | Mensagens em tempo real (SSE até o navegador) | `PUBLISH`, `SUBSCRIBE`, `PUBSUB NUMSUB` |
| 9 | Pedidos | Stream | Log de eventos com grupos de consumidores e confirmação | `XADD`, `XREADGROUP`, `XACK`, `XPENDING`, `XINFO GROUPS` |
| 10 | Explorador | — | Navegar pelas chaves e console estilo `valkey-cli` | `SCAN`, `TYPE`, `TTL` + qualquer comando |

Sugestões para observar:

- **Cache**: compare a duração da 1ª consulta (MISS, ~1500 ms) com a 2ª (HIT, poucos ms).
- **Pub/Sub × Streams**: publique no chat sem ninguém inscrito e veja `receptores: 0` — a mensagem se
  perdeu. Agora produza eventos no stream: eles ficam guardados até um consumidor ler e confirmar.
- **Grupos de consumidores**: dois consumidores do mesmo grupo dividem os eventos; grupos diferentes
  recebem todos.
- **Console**: rode `OBJECT ENCODING lab:ranking`, `MEMORY USAGE lab:ranking`, `INFO memory`,
  `SLOWLOG GET 5`, `CONFIG GET maxmemory*`.

### Exercícios propostos

1. **Visitantes únicos com HyperLogLog**: `PFADD lab:visitantes ana bruno ana` e `PFCOUNT` — compare a
   memória com um Set de mesmo conteúdo (`MEMORY USAGE`).
2. **Lock distribuído**: `SET lab:lock:relatorio <token> NX PX 10000` e libere com um script Lua que só
   apaga se o token for o seu.
3. **Notificações de expiração**: descomente `notify-keyspace-events Ex` no `valkey/valkey.conf`,
   reinicie e assine `PSUBSCRIBE __keyevent@0__:expired`; depois consulte o clima de uma cidade com TTL curto.
4. **Transação**: no `valkey-cli`, use `MULTI`/`EXEC` para transferir pontos entre dois jogadores do ranking.
5. **Geo**: `GEOADD lab:cidades -56.0974 -15.6014 cuiaba` e `GEOSEARCH` por raio.
6. **Despejo de memória**: reduza `maxmemory` e observe a política `volatile-lru` descartando só chaves com TTL.

## Desenvolvimento local (sem Docker para as aplicações)

Suba apenas o Valkey e rode backend e frontend na máquina:

```bash
docker compose up -d valkey
```

**Backend** (JDK 25):

```bash
cd backend
./mvnw quarkus:dev        # http://localhost:28080 — usa o Valkey em localhost:26379
```

> O Quarkus 4.0.2 vem do Maven Central. Se o seu `~/.m2/settings.xml` redireciona tudo para um
> repositório corporativo que ainda não tem essa versão, o build local falha — nesse caso use o build
> via Docker (`docker compose build backend`) ou peça a inclusão do Quarkus 4 no repositório.

**Testes** do backend (`@QuarkusTest`, sem mocks, Valkey real):

```bash
./mvnw test   # o Quarkus Dev Services sobe um Valkey descartável (precisa de Docker)
```

Ou, sem Maven local, contra o Valkey do compose (banco lógico 1, para não misturar com os dados do lab):

```bash
docker run --rm --network valkey-lab_default -v "$PWD/backend:/src:ro" \
  -e QUARKUS_REDIS_HOSTS=redis://valkey:26379/1 maven:3.9-eclipse-temurin-25 \
  sh -c 'cp -r /src /work && cd /work && mvn -B test'
```

**Frontend** (Node 22.22+ ou 24.15+):

```bash
cd frontend
npm install
npm start                 # http://localhost:24201 — /api é encaminhado para localhost:28080
```

## Configuração do Valkey

O arquivo [`valkey/valkey.conf`](valkey/valkey.conf) é comentado linha a linha. Destaques:

- `appendonly yes` + `save 60 100`: persistência AOF e snapshots RDB no volume `valkey-dados`.
- `maxmemory 128mb` + `maxmemory-policy volatile-lru`: ao atingir o limite, só chaves com TTL (o cache)
  são descartadas; ranking, filas e streams ficam.
- `slowlog-log-slower-than 10000`: registra comandos acima de 10 ms (`SLOWLOG GET`).

## Observações de segurança

Este é um ambiente de estudo:

- O Valkey roda **sem senha** e o console da aplicação executa comandos livres. Por isso as portas só
  são publicadas em `127.0.0.1`. Não exponha este compose na rede.
- O console bloqueia comandos destrutivos (`FLUSHALL`, `CONFIG SET`, `SHUTDOWN`...), os que alteram o
  estado da conexão compartilhada (`SELECT`, `MULTI`, `SUBSCRIBE`...) e os bloqueantes (`BLPOP`...).
  Para experimentá-los, use o `valkey-cli`.
- Em produção: `requirepass`/ACLs, TLS, `protected-mode`, rede privada e nunca `KEYS *`.
