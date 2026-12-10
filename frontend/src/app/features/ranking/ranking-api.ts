import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { JogadorRanking, Ranking, Remocao, Resultado } from '../../core/api/modelos';

@Service()
export class RankingApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/ranking';

  ranking(top: number) {
    return this.http.get<Resultado<Ranking>>(this.base, { params: { top } });
  }

  pontuar(jogador: string, pontos: number) {
    return this.http.post<Resultado<JogadorRanking>>(`${this.base}/pontuacoes`, {
      jogador,
      pontos,
    });
  }

  jogador(jogador: string) {
    return this.http.get<Resultado<JogadorRanking>>(
      `${this.base}/jogadores/${encodeURIComponent(jogador)}`,
    );
  }

  remover(jogador: string) {
    return this.http.delete<Resultado<Remocao>>(
      `${this.base}/jogadores/${encodeURIComponent(jogador)}`,
    );
  }

  faixa(min: number, max: number) {
    return this.http.get<Resultado<JogadorRanking[]>>(`${this.base}/faixa`, {
      params: { min, max },
    });
  }
}
