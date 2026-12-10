import { HttpClient, HttpContext } from '@angular/common/http';
import { DestroyRef, Service, inject, signal } from '@angular/core';
import { Ping, Resultado } from './modelos';
import { SILENCIOSO } from '../terminal/terminal-interceptor';

export type EstadoServidor = 'verificando' | 'online' | 'offline';

const INTERVALO_MS = 15_000;

/** Faz PING periódico (silencioso, fora do terminal) para o badge de status. */
@Service()
export class ServidorStatus {
  private readonly http = inject(HttpClient);

  readonly estado = signal<EstadoServidor>('verificando');
  readonly latenciaMs = signal<number | null>(null);

  constructor() {
    this.verificar();
    const timer = setInterval(() => this.verificar(), INTERVALO_MS);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }

  verificar(): void {
    this.http
      .get<Resultado<Ping>>('/api/sistema/ping', {
        context: new HttpContext().set(SILENCIOSO, true),
      })
      .subscribe({
        next: (r) => {
          this.estado.set(r.dados.resposta === 'PONG' ? 'online' : 'offline');
          this.latenciaMs.set(r.dados.latenciaMs);
        },
        error: () => {
          this.estado.set('offline');
          this.latenciaMs.set(null);
        },
      });
  }
}
