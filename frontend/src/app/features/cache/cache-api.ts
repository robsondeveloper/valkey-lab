import { HttpClient, HttpContext } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { Cidade, ClimaResultado, EntradaCache, Remocao, Resultado } from '../../core/api/modelos';
import { SILENCIOSO } from '../../core/terminal/terminal-interceptor';

@Service()
export class CacheApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/cache';

  cidades() {
    return this.http.get<Cidade[]>(`${this.base}/cidades`);
  }

  consultarClima(cidadeId: string, ttl: number) {
    return this.http.get<Resultado<ClimaResultado>>(
      `${this.base}/clima/${encodeURIComponent(cidadeId)}`,
      { params: { ttl } },
    );
  }

  /** @param silencioso true para o auto-refresh da contagem regressiva (não polui o terminal). */
  entradas(silencioso = false) {
    return this.http.get<Resultado<EntradaCache[]>>(`${this.base}/clima`, {
      context: new HttpContext().set(SILENCIOSO, silencioso),
    });
  }

  invalidar(cidadeId: string) {
    return this.http.delete<Resultado<Remocao>>(
      `${this.base}/clima/${encodeURIComponent(cidadeId)}`,
    );
  }
}
