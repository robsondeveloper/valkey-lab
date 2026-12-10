import { Component, input } from '@angular/core';
import { TipoModulo } from '../../../core/modulos';
import { TipoTag } from '../tipo-tag/tipo-tag';

/**
 * Cabeçalho padrão das páginas: o tipo de dado + o padrão de chave que a página manipula,
 * o título e um parágrafo de abertura (conteúdo projetado).
 */
@Component({
  selector: 'app-pagina-cabecalho',
  imports: [TipoTag],
  template: `
    <p class="chave-linha">
      <app-tipo-tag [tipo]="tipo()" [rotulo]="rotulo()" />
      <code>{{ padrao() }}</code>
    </p>
    <h1>{{ titulo() }}</h1>
    <div class="abertura"><ng-content /></div>
  `,
  styleUrl: './pagina-cabecalho.scss',
  host: { '[attr.data-tipo]': 'tipo()' },
})
export class PaginaCabecalho {
  readonly tipo = input.required<TipoModulo>();
  readonly padrao = input.required<string>();
  readonly titulo = input.required<string>();
  /** Texto alternativo da etiqueta de tipo. */
  readonly rotulo = input<string>();
}
