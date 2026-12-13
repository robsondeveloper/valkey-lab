import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, maxLength, min, required, submit } from '@angular/forms/signals';
import { concatMap, firstValueFrom, forkJoin, from } from 'rxjs';
import { EventoStream, GrupoStream, Pendente, Stream } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarMoeda } from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { ComandoDoc, TabelaComandos } from '../../../shared/ui/tabela-comandos/tabela-comandos';
import { StreamsApi } from '../streams-api';

interface GrupoDemo {
  nome: string;
  descricao: string;
  consumidores: string[];
}

const CLIENTES = ['ana', 'bruno', 'carla', 'davi', 'elisa', 'fabio'];
const PRODUTOS = ['teclado', 'mouse', 'monitor', 'headset', 'webcam', 'cadeira'];

@Component({
  selector: 'app-streams-page',
  imports: [PaginaCabecalho, TabelaComandos, FormField, DatePipe],
  templateUrl: './streams-page.html',
  styleUrl: './streams-page.scss',
  host: { class: 'pagina', 'data-tipo': 'stream' },
})
export class StreamsPage {
  private readonly api = inject(StreamsApi);

  protected readonly gruposDemo: GrupoDemo[] = [
    {
      nome: 'faturamento',
      descricao: 'Emite a nota de cada pedido. Dois consumidores dividem o trabalho.',
      consumidores: ['fat-1', 'fat-2'],
    },
    {
      nome: 'estoque',
      descricao: 'Baixa o estoque. Recebe os MESMOS eventos, de forma independente.',
      consumidores: ['est-1'],
    },
  ];

  protected readonly pedido = signal({ cliente: 'ana', produto: 'teclado', valor: 199.9 });
  protected readonly pedidoForm = form(this.pedido, (p) => {
    required(p.cliente, { message: 'Informe o cliente' });
    maxLength(p.cliente, 60, { message: 'Até 60 caracteres' });
    required(p.produto, { message: 'Informe o produto' });
    maxLength(p.produto, 60, { message: 'Até 60 caracteres' });
    min(p.valor, 0.01, { message: 'O valor deve ser maior que zero' });
  });

  protected readonly stream = signal<Stream | null>(null);
  protected readonly infoGrupos = signal<GrupoStream[]>([]);
  /** Último lote entregue a cada consumidor: chave "grupo/consumidor". */
  protected readonly leituras = signal<Record<string, EventoStream[]>>({});
  protected readonly pendentes = signal<Record<string, Pendente[]>>({});
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly confirmandoApagar = signal(false);

  protected readonly gruposExistentes = computed(
    () => new Set(this.infoGrupos().map((g) => g.nome)),
  );

  protected readonly formatarMoeda = formatarMoeda;

  protected readonly comandos: ComandoDoc[] = [
    {
      comando: 'XADD chave * campo valor …',
      complexidade: 'O(1)',
      descricao: 'Acrescenta um evento; * pede ao servidor um ID novo (ms-sequência).',
    },
    {
      comando: 'XREVRANGE chave + - COUNT n',
      complexidade: 'O(N)',
      descricao: 'Os n eventos mais recentes (N = devolvidos).',
    },
    { comando: 'XLEN chave', complexidade: 'O(1)', descricao: 'Quantidade de eventos no stream.' },
    {
      comando: 'XGROUP CREATE chave g 0 MKSTREAM',
      complexidade: 'O(1)',
      descricao: 'Cria o grupo lendo desde o início (0) — ou só o que chegar ($).',
    },
    {
      comando: 'XREADGROUP GROUP g c COUNT n STREAMS chave >',
      complexidade: 'O(M)',
      descricao: '> = eventos nunca entregues a este grupo. Ficam pendentes para c.',
    },
    {
      comando: 'XACK chave g id …',
      complexidade: 'O(1)/id',
      descricao: 'Confirma o processamento e tira da lista de pendentes.',
    },
    {
      comando: 'XPENDING chave g - + 50',
      complexidade: 'O(N)',
      descricao: 'Entregues e ainda não confirmados: quem pegou, há quanto tempo.',
    },
    {
      comando: 'XINFO GROUPS chave',
      complexidade: 'O(1)',
      descricao: 'Grupos, consumidores, pendentes e atraso (lag).',
    },
  ];

  constructor() {
    this.atualizarTudo();
  }

  protected atualizarTudo(): void {
    this.api.eventos(20).subscribe({
      next: (r) => this.stream.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
    this.atualizarGrupos();
  }

  private atualizarGrupos(): void {
    this.api.grupos().subscribe({
      next: (r) => {
        this.infoGrupos.set(r.dados);
        const existentes = this.gruposDemo.filter((g) => r.dados.some((i) => i.nome === g.nome));
        if (!existentes.length) {
          this.pendentes.set({});
          return;
        }
        forkJoin(existentes.map((g) => this.api.pendentes(g.nome))).subscribe({
          next: (respostas) => {
            const mapa: Record<string, Pendente[]> = {};
            existentes.forEach((g, i) => (mapa[g.nome] = respostas[i].dados));
            this.pendentes.set(mapa);
          },
          error: (e) => this.erro.set(mensagemDeErro(e)),
        });
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected produzir(evento: Event): void {
    evento.preventDefault();
    submit(this.pedidoForm, async () => {
      const { cliente, produto, valor } = this.pedido();
      try {
        await firstValueFrom(this.api.produzir(cliente.trim(), produto.trim(), valor));
        this.atualizarTudo();
      } catch (e) {
        this.erro.set(mensagemDeErro(e));
      }
      return undefined;
    });
  }

  protected produzirLote(): void {
    const sortear = <T>(lista: T[]) => lista[Math.floor(Math.random() * lista.length)];
    const lote = Array.from({ length: 5 }, () => ({
      cliente: sortear(CLIENTES),
      produto: sortear(PRODUTOS),
      valor: Math.round((50 + Math.random() * 850) * 100) / 100,
    }));
    this.ocupado.set(true);
    this.erro.set(null);
    from(lote)
      .pipe(concatMap((p) => this.api.produzir(p.cliente, p.produto, p.valor)))
      .subscribe({
        error: (e) => {
          this.erro.set(mensagemDeErro(e));
          this.ocupado.set(false);
        },
        complete: () => {
          this.ocupado.set(false);
          this.atualizarTudo();
        },
      });
  }

  protected ler(grupo: string, consumidor: string, quantidade: number): void {
    this.erro.set(null);
    this.api.ler(grupo, consumidor, quantidade).subscribe({
      next: (r) => {
        this.leituras.update((mapa) => ({ ...mapa, [`${grupo}/${consumidor}`]: r.dados }));
        this.atualizarGrupos();
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected confirmar(grupo: string, ids: string[]): void {
    if (!ids.length) return;
    this.api.confirmar(grupo, ids).subscribe({
      next: () => this.atualizarGrupos(),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected idsPendentes(grupo: string): string[] {
    return (this.pendentes()[grupo] ?? []).map((p) => p.id);
  }

  protected apagar(): void {
    if (!this.confirmandoApagar()) {
      this.confirmandoApagar.set(true);
      return;
    }
    this.confirmandoApagar.set(false);
    this.api.apagar().subscribe({
      next: () => {
        this.leituras.set({});
        this.atualizarTudo();
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected valor(evento: EventoStream): number {
    return Number(evento.campos['valor'] ?? 0);
  }

  protected segundos(ms: number): string {
    return ms < 1000 ? `${ms} ms` : `${Math.round(ms / 1000)} s`;
  }
}
