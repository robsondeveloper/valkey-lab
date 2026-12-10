import { HttpClient, HttpParams } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  Curso,
  MembroConjunto,
  OperacaoConjunto,
  Resultado,
  TipoOperacaoConjunto,
} from '../../core/api/modelos';

@Service()
export class ConjuntosApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/conjuntos';

  cursos() {
    return this.http.get<Resultado<Curso[]>>(`${this.base}/cursos`);
  }

  inscrever(curso: string, aluno: string) {
    return this.http.post<Resultado<MembroConjunto>>(
      `${this.base}/cursos/${encodeURIComponent(curso)}/alunos`,
      { aluno },
    );
  }

  desinscrever(curso: string, aluno: string) {
    return this.http.delete<Resultado<MembroConjunto>>(
      `${this.base}/cursos/${encodeURIComponent(curso)}/alunos/${encodeURIComponent(aluno)}`,
    );
  }

  operacao(tipo: TipoOperacaoConjunto, cursos: string[]) {
    let params = new HttpParams().set('tipo', tipo);
    for (const curso of cursos) {
      params = params.append('cursos', curso);
    }
    return this.http.get<Resultado<OperacaoConjunto>>(`${this.base}/operacoes`, { params });
  }
}
