import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { Fila, Limpeza, Resultado, Tarefa } from '../../core/api/modelos';

@Service()
export class ListasApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/filas';

  fila() {
    return this.http.get<Resultado<Fila>>(this.base);
  }

  enfileirar(descricao: string, urgente: boolean) {
    return this.http.post<Resultado<Tarefa>>(`${this.base}/tarefas`, { descricao, urgente });
  }

  /** `dados` vem null quando a fila está vazia. */
  processarProxima() {
    return this.http.post<Resultado<Tarefa | null>>(`${this.base}/processamentos`, null);
  }

  esvaziar() {
    return this.http.delete<Resultado<Limpeza>>(this.base);
  }
}
