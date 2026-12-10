import { Component, output } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { MODULOS, ModuloLab } from '../../core/modulos';
import { TipoTag } from '../../shared/ui/tipo-tag/tipo-tag';
import { StatusServidor } from '../status-servidor';

interface GrupoNav {
  nome: ModuloLab['grupo'];
  modulos: ModuloLab[];
}

/** Barra lateral desenhada como um keyspace: cada página é o padrão de chave que ela usa. */
@Component({
  selector: 'app-navegacao',
  imports: [RouterLink, RouterLinkActive, TipoTag, StatusServidor],
  templateUrl: './navegacao.html',
  styleUrl: './navegacao.scss',
})
export class Navegacao {
  /** Emitido ao escolher um link (fecha o menu no celular). */
  readonly navegou = output<void>();

  protected readonly grupos: GrupoNav[] = (
    ['Estruturas de dados', 'Mensageria', 'Ferramentas'] as const
  ).map((nome) => ({ nome, modulos: MODULOS.filter((m) => m.grupo === nome) }));
}
