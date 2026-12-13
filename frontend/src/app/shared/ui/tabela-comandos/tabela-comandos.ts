import { Component, input } from '@angular/core';

export interface ComandoDoc {
  /** Sintaxe resumida, ex.: "SET chave valor EX segundos". */
  comando: string;
  /** Complexidade de tempo, ex.: "O(1)". */
  complexidade: string;
  descricao: string;
}

/** Tabela "Comandos usados nesta página", presente em todas as páginas. */
@Component({
  selector: 'app-tabela-comandos',
  template: `
    <h3>Comandos usados nesta página</h3>
    <div class="rolagem-x">
      <table class="tabela">
        <thead>
          <tr>
            <th scope="col">Comando</th>
            <th scope="col">Custo</th>
            <th scope="col">O que faz</th>
          </tr>
        </thead>
        <tbody>
          @for (item of comandos(); track item.comando) {
            <tr>
              <td>
                <code>{{ item.comando }}</code>
              </td>
              <td class="custo">{{ item.complexidade }}</td>
              <td>{{ item.descricao }}</td>
            </tr>
          }
        </tbody>
      </table>
    </div>
  `,
  styles: `
    :host {
      display: grid;
      gap: 8px;
    }
    .tabela {
      font-size: 0.84rem;
    }
    .tabela td,
    .tabela th {
      padding: 6px 6px;
    }
    code {
      white-space: nowrap;
    }
    .custo {
      font-family: var(--fonte-mono);
      font-size: 0.8rem;
      white-space: nowrap;
      color: var(--tinta);
    }
  `,
})
export class TabelaComandos {
  readonly comandos = input.required<readonly ComandoDoc[]>();
}
