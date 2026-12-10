# Valkey Lab — frontend

Angular 22 (standalone, signals, zoneless, Signal Forms). Cada página ensina um tipo de dado do
Valkey; o terminal no rodapé mostra os comandos que o backend enviou ao Valkey em cada chamada
(campo `comandos` do envelope `Resultado`, registrado pelo `terminalInterceptor`).

## Desenvolvimento

```bash
npm ci
npm start            # http://localhost:24201 — /api é encaminhado para http://localhost:28080
npx ng build         # build de produção em dist/valkey-lab-frontend/browser
npx ng test --watch=false
```

O backend precisa estar rodando na porta 28080 (veja o README na raiz do projeto).

## Docker

```bash
docker build -t valkey-lab-frontend .
```

A imagem final é `nginxinc/nginx-unprivileged` (usuário não-root), escuta na porta **24200** e
encaminha `/api/**` para `http://backend:28080` — o serviço do backend no compose deve se chamar
`backend`. O proxy desliga o buffer para o Server-Sent Events da página de Pub/Sub.

## Organização

```
src/app/
  core/        modelos da API, terminal (store + interceptor), status do servidor, utilitários
  layout/      navegação (keyspace), badge de status, terminal fixo no rodapé
  shared/ui/   cabeçalho de página, etiqueta de tipo, tabela "Comandos usados nesta página"
  features/    uma pasta por módulo: inicio, cache, contadores, hashes, listas,
               conjuntos, ranking, pubsub, streams, explorador (página + serviço de API)
src/styles/    tokens (cores por tipo de dado, fontes), base, componentes visuais, coluna "Conceito"
```
