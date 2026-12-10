import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { Chave, Console, Remocao, Resultado, ValorChave } from '../../core/api/modelos';

@Service()
export class ExploradorApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/explorador';

  chaves(padrao: string, limite: number) {
    return this.http.get<Resultado<Chave[]>>(`${this.base}/chaves`, {
      params: { padrao, limite },
    });
  }

  valor(chave: string) {
    return this.http.get<Resultado<ValorChave>>(`${this.base}/valor`, { params: { chave } });
  }

  remover(chave: string) {
    return this.http.delete<Resultado<Remocao>>(`${this.base}/chaves`, { params: { chave } });
  }

  executar(comando: string) {
    return this.http.post<Resultado<Console>>(`${this.base}/console`, { comando });
  }
}
