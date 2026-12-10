import { Component, computed, inject } from '@angular/core';
import { ServidorStatus } from '../core/api/servidor-status';
import { formatarDuracao } from '../core/util/formatos';

/** Badge com o resultado do último PING ao Valkey (via backend). */
@Component({
  selector: 'app-status-servidor',
  template: `
    <span class="ponto" aria-hidden="true"></span>
    <span>{{ texto() }}</span>
  `,
  host: {
    role: 'status',
    '[attr.data-estado]': 'status.estado()',
    '[attr.title]': '"Atualizado a cada 15 s com PING (fora do terminal)"',
  },
  styles: `
    :host {
      display: inline-flex;
      align-items: center;
      gap: 7px;
      padding: 3px 10px 3px 8px;
      border-radius: 999px;
      font-family: var(--fonte-mono);
      font-size: 0.74rem;
      font-weight: 600;
      background: var(--superficie-2);
      color: var(--tinta-2);
      white-space: nowrap;
    }
    .ponto {
      width: 8px;
      height: 8px;
      border-radius: 50%;
      background: var(--tinta-3);
    }
    :host([data-estado='online']) {
      background: var(--ok-fundo);
      color: var(--ok);
    }
    :host([data-estado='online']) .ponto {
      background: var(--ok);
      box-shadow: 0 0 0 3px color-mix(in srgb, var(--ok) 22%, transparent);
    }
    :host([data-estado='offline']) {
      background: var(--perigo-fundo);
      color: var(--perigo);
    }
    :host([data-estado='offline']) .ponto {
      background: var(--perigo);
    }
  `,
})
export class StatusServidor {
  protected readonly status = inject(ServidorStatus);

  protected readonly texto = computed(() => {
    switch (this.status.estado()) {
      case 'online':
        return `PONG · ${formatarDuracao(this.status.latenciaMs())}`;
      case 'offline':
        return 'backend/Valkey offline';
      default:
        return 'verificando…';
    }
  });
}
