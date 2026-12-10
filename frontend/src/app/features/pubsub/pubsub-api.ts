import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { Canal, MensagemChat, Publicacao, Resultado } from '../../core/api/modelos';

/** Status de uma assinatura SSE. */
export type EstadoAssinatura = 'conectando' | 'inscrito' | 'reconectando' | 'encerrado';

export interface Assinatura {
  encerrar(): void;
}

@Service()
export class PubsubApi {
  private readonly http = inject(HttpClient);

  publicar(canal: string, autor: string, texto: string) {
    return this.http.post<Resultado<Publicacao>>('/api/pubsub/mensagens', {
      canal,
      autor,
      texto,
    });
  }

  canais() {
    return this.http.get<Resultado<Canal[]>>('/api/pubsub/canais');
  }

  /**
   * Abre um EventSource (Server-Sent Events). O backend faz SUBSCRIBE no canal do Valkey
   * e repassa cada mensagem recebida como um evento SSE.
   */
  assinar(
    canal: string,
    aoReceber: (mensagem: MensagemChat) => void,
    aoMudarEstado: (estado: EstadoAssinatura) => void,
  ): Assinatura {
    const fonte = new EventSource(`/api/pubsub/canais/${encodeURIComponent(canal)}/mensagens`);
    aoMudarEstado('conectando');
    fonte.onopen = () => aoMudarEstado('inscrito');
    fonte.onmessage = (evento: MessageEvent<string>) => {
      try {
        aoReceber(JSON.parse(evento.data) as MensagemChat);
      } catch {
        // evento que não é JSON (ex.: comentário/keep-alive) é ignorado
      }
    };
    fonte.onerror = () =>
      aoMudarEstado(fonte.readyState === EventSource.CLOSED ? 'encerrado' : 'reconectando');
    return {
      encerrar: () => {
        fonte.close();
        aoMudarEstado('encerrado');
      },
    };
  }
}
