import { DatePipe } from '@angular/common';
import {
  Component,
  DestroyRef,
  ElementRef,
  afterRenderEffect,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { FormField, form, maxLength, required, submit } from '@angular/forms/signals';
import { concatMap, firstValueFrom, from } from 'rxjs';
import { Fila, Tarefa } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { ComandoDoc, TabelaComandos } from '../../../shared/ui/tabela-comandos/tabela-comandos';
import { ListasApi } from '../listas-api';

const EXEMPLOS = [
  'Enviar e-mail de boas-vindas',
  'Gerar miniatura da foto',
  'Emitir nota fiscal',
  'Recalcular frete',
  'Sincronizar estoque',
  'Notificar entregador',
];

const INTERVALO_WORKER_MS = 2000;

@Component({
  selector: 'app-listas-page',
  imports: [PaginaCabecalho, TabelaComandos, FormField, DatePipe],
  templateUrl: './listas-page.html',
  styleUrl: './listas-page.scss',
  host: { class: 'pagina', 'data-tipo': 'list' },
})
export class ListasPage {
  private readonly api = inject(ListasApi);
  private readonly trilho = viewChild<ElementRef<HTMLElement>>('celulas');
  private worker: ReturnType<typeof setInterval> | null = null;
  private exemplo = 0;

  protected readonly nova = signal({ descricao: '', urgente: false });
  protected readonly novaForm = form(this.nova, (t) => {
    required(t.descricao, { message: 'Descreva a tarefa' });
    maxLength(t.descricao, 120, { message: 'Até 120 caracteres' });
  });

  protected readonly fila = signal<Fila | null>(null);
  protected readonly processada = signal<{ tarefa: Tarefa | null } | null>(null);
  protected readonly workerLigado = signal(false);
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);

  /** Índice da próxima tarefa: a última posição (RIGHT). */
  protected readonly indiceProxima = computed(() => (this.fila()?.pendentes.length ?? 0) - 1);

  protected readonly comandos: ComandoDoc[] = [
    {
      comando: 'LPUSH lista valor',
      complexidade: 'O(1)',
      descricao: 'Insere à esquerda (fim da fila neste lab).',
    },
    {
      comando: 'RPUSH lista valor',
      complexidade: 'O(1)',
      descricao: 'Insere à direita: a tarefa urgente vira a próxima.',
    },
    {
      comando: 'LMOVE origem destino RIGHT LEFT',
      complexidade: 'O(1)',
      descricao: 'Tira da direita de uma lista e põe na esquerda de outra, atomicamente.',
    },
    {
      comando: 'LRANGE lista 0 -1',
      complexidade: 'O(S+N)',
      descricao: 'Lê um intervalo; índices negativos contam do fim.',
    },
    { comando: 'LLEN lista', complexidade: 'O(1)', descricao: 'Tamanho da lista.' },
    {
      comando: 'LTRIM lista 0 9',
      complexidade: 'O(N)',
      descricao: 'Mantém só os 10 primeiros: uma lista com tamanho máximo.',
    },
  ];

  constructor() {
    this.carregar();
    inject(DestroyRef).onDestroy(() => this.pararWorker());
    // A próxima tarefa fica na ponta direita: mantém essa ponta sempre visível.
    afterRenderEffect(() => {
      this.fila();
      const elemento = this.trilho()?.nativeElement;
      if (elemento) elemento.scrollLeft = elemento.scrollWidth;
    });
  }

  protected carregar(): void {
    this.api.fila().subscribe({
      next: (r) => this.fila.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected enfileirar(evento: Event): void {
    evento.preventDefault();
    submit(this.novaForm, async () => {
      const { descricao, urgente } = this.nova();
      try {
        await firstValueFrom(this.api.enfileirar(descricao.trim(), urgente));
        this.nova.set({ descricao: '', urgente: false });
        this.novaForm().reset();
        this.carregar();
      } catch (e) {
        this.erro.set(mensagemDeErro(e));
      }
      return undefined;
    });
  }

  protected enfileirarExemplos(): void {
    const lote = [0, 1, 2].map(() => EXEMPLOS[this.exemplo++ % EXEMPLOS.length]);
    this.ocupado.set(true);
    this.erro.set(null);
    from(lote)
      .pipe(concatMap((descricao) => this.api.enfileirar(descricao, false)))
      .subscribe({
        error: (e) => {
          this.erro.set(mensagemDeErro(e));
          this.ocupado.set(false);
        },
        complete: () => {
          this.ocupado.set(false);
          this.carregar();
        },
      });
  }

  protected processar(): void {
    this.erro.set(null);
    this.api.processarProxima().subscribe({
      next: (r) => {
        this.processada.set({ tarefa: r.dados });
        if (!r.dados && this.workerLigado()) {
          this.pararWorker();
        }
        this.carregar();
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.pararWorker();
      },
    });
  }

  protected alternarWorker(): void {
    if (this.workerLigado()) {
      this.pararWorker();
      return;
    }
    this.workerLigado.set(true);
    this.processar();
    this.worker = setInterval(() => this.processar(), INTERVALO_WORKER_MS);
  }

  protected esvaziar(): void {
    this.pararWorker();
    this.api.esvaziar().subscribe({
      next: () => {
        this.processada.set(null);
        this.carregar();
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  private pararWorker(): void {
    if (this.worker) {
      clearInterval(this.worker);
      this.worker = null;
    }
    this.workerLigado.set(false);
  }
}
