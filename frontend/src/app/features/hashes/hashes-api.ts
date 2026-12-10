import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { Carrinho, Produto, Remocao, Resultado } from '../../core/api/modelos';

@Service()
export class HashesApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/carrinhos';

  produtos() {
    return this.http.get<Produto[]>(`${this.base}/produtos`);
  }

  carrinho(usuario: string) {
    return this.http.get<Resultado<Carrinho>>(`${this.base}/${encodeURIComponent(usuario)}`);
  }

  alterarQuantidade(usuario: string, produtoId: string, quantidade: number) {
    return this.http.post<Resultado<Carrinho>>(
      `${this.base}/${encodeURIComponent(usuario)}/itens`,
      { produtoId, quantidade },
    );
  }

  removerItem(usuario: string, produtoId: string) {
    return this.http.delete<Resultado<Carrinho>>(
      `${this.base}/${encodeURIComponent(usuario)}/itens/${encodeURIComponent(produtoId)}`,
    );
  }

  esvaziar(usuario: string) {
    return this.http.delete<Resultado<Remocao>>(`${this.base}/${encodeURIComponent(usuario)}`);
  }
}
