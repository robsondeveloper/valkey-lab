import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { Contador, RateLimit, Remocao, Resultado } from '../../core/api/modelos';

export interface RequisicaoRateLimit {
  usuario: string;
  limite: number;
  janelaSegundos: number;
}

@Service()
export class ContadoresApi {
  private readonly http = inject(HttpClient);

  listar() {
    return this.http.get<Resultado<Contador[]>>('/api/contadores');
  }

  incrementar(nome: string, passo: number) {
    return this.http.post<Resultado<Contador>>(
      `/api/contadores/${encodeURIComponent(nome)}/incrementar`,
      null,
      { params: { passo } },
    );
  }

  decrementar(nome: string, passo: number) {
    return this.http.post<Resultado<Contador>>(
      `/api/contadores/${encodeURIComponent(nome)}/decrementar`,
      null,
      { params: { passo } },
    );
  }

  remover(nome: string) {
    return this.http.delete<Resultado<Remocao>>(`/api/contadores/${encodeURIComponent(nome)}`);
  }

  /** Responde 200 quando permitido e 429 quando bloqueado — o corpo é o mesmo envelope nos dois casos. */
  requisicao(corpo: RequisicaoRateLimit) {
    return this.http.post<Resultado<RateLimit>>('/api/rate-limit/requisicoes', corpo);
  }
}
