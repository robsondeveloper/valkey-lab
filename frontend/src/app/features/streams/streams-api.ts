import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  Confirmacao,
  EventoStream,
  GrupoStream,
  Pendente,
  Remocao,
  Resultado,
  Stream,
} from '../../core/api/modelos';

@Service()
export class StreamsApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/streams';

  produzir(cliente: string, produto: string, valor: number) {
    return this.http.post<Resultado<EventoStream>>(`${this.base}/eventos`, {
      cliente,
      produto,
      valor,
    });
  }

  eventos(quantidade: number) {
    return this.http.get<Resultado<Stream>>(`${this.base}/eventos`, { params: { quantidade } });
  }

  grupos() {
    return this.http.get<Resultado<GrupoStream[]>>(`${this.base}/grupos`);
  }

  ler(grupo: string, consumidor: string, quantidade: number) {
    return this.http.post<Resultado<EventoStream[]>>(
      `${this.base}/grupos/${encodeURIComponent(grupo)}/leituras`,
      { consumidor, quantidade },
    );
  }

  confirmar(grupo: string, ids: string[]) {
    return this.http.post<Resultado<Confirmacao>>(
      `${this.base}/grupos/${encodeURIComponent(grupo)}/confirmacoes`,
      { ids },
    );
  }

  pendentes(grupo: string) {
    return this.http.get<Resultado<Pendente[]>>(
      `${this.base}/grupos/${encodeURIComponent(grupo)}/pendentes`,
    );
  }

  apagar() {
    return this.http.delete<Resultado<Remocao>>(this.base);
  }
}
