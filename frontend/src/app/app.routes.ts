import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'Valkey Lab',
    loadComponent: () =>
      import('./features/inicio/inicio-page/inicio-page').then((m) => m.InicioPage),
  },
  {
    path: 'cache',
    title: 'Cache com TTL · Valkey Lab',
    loadComponent: () => import('./features/cache/cache-page/cache-page').then((m) => m.CachePage),
  },
  {
    path: 'contadores',
    title: 'Contadores e rate limit · Valkey Lab',
    loadComponent: () =>
      import('./features/contadores/contadores-page/contadores-page').then(
        (m) => m.ContadoresPage,
      ),
  },
  {
    path: 'hashes',
    title: 'Carrinho com hashes · Valkey Lab',
    loadComponent: () =>
      import('./features/hashes/hashes-page/hashes-page').then((m) => m.HashesPage),
  },
  {
    path: 'listas',
    title: 'Fila com listas · Valkey Lab',
    loadComponent: () =>
      import('./features/listas/listas-page/listas-page').then((m) => m.ListasPage),
  },
  {
    path: 'conjuntos',
    title: 'Turmas com sets · Valkey Lab',
    loadComponent: () =>
      import('./features/conjuntos/conjuntos-page/conjuntos-page').then((m) => m.ConjuntosPage),
  },
  {
    path: 'ranking',
    title: 'Ranking com sorted sets · Valkey Lab',
    loadComponent: () =>
      import('./features/ranking/ranking-page/ranking-page').then((m) => m.RankingPage),
  },
  {
    path: 'pubsub',
    title: 'Chat com Pub/Sub · Valkey Lab',
    loadComponent: () =>
      import('./features/pubsub/pubsub-page/pubsub-page').then((m) => m.PubsubPage),
  },
  {
    path: 'streams',
    title: 'Pedidos com streams · Valkey Lab',
    loadComponent: () =>
      import('./features/streams/streams-page/streams-page').then((m) => m.StreamsPage),
  },
  {
    path: 'explorador',
    title: 'Explorador e console · Valkey Lab',
    loadComponent: () =>
      import('./features/explorador/explorador-page/explorador-page').then(
        (m) => m.ExploradorPage,
      ),
  },
  { path: '**', redirectTo: '' },
];
