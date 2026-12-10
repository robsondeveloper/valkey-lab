import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { Exemplos, InfoServidor, Limpeza, Ping, Resultado } from '../../core/api/modelos';

@Service()
export class SistemaApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/sistema';

  info() {
    return this.http.get<Resultado<InfoServidor>>(`${this.base}/info`);
  }

  ping() {
    return this.http.get<Resultado<Ping>>(`${this.base}/ping`);
  }

  popularExemplos() {
    return this.http.post<Resultado<Exemplos>>(`${this.base}/exemplos`, null);
  }

  limparLaboratorio() {
    return this.http.delete<Resultado<Limpeza>>(`${this.base}/dados`);
  }
}
