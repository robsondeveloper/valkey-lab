import {
  Component,
  ElementRef,
  afterRenderEffect,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormField, form, max, min, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { Chave, EventoStream, MembroZset, ValorChave } from '../../../core/api/modelos';
import { TipoModulo } from '../../../core/modulos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarTtl } from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { ComandoDoc, TabelaComandos } from '../../../shared/ui/tabela-comandos/tabela-comandos';
import { TipoTag } from '../../../shared/ui/tipo-tag/tipo-tag';
import { ExploradorApi } from '../explorador-api';
import { formatarResposta } from '../formatar-resposta';

interface LinhaConsole {
  id: number;
  comando: string;
  linhas: string[];
  tipo: 'ok' | 'erro' | 'bloqueado';
}

const TIPOS_CONHECIDOS = new Set(['string', 'hash', 'list', 'set', 'zset', 'stream']);

@Component({
  selector: 'app-explorador-page',
  imports: [PaginaCabecalho, TabelaComandos, TipoTag, FormField],
  templateUrl: './explorador-page.html',
  styleUrl: './explorador-page.scss',
  host: { class: 'pagina', 'data-tipo': 'sistema' },
})
export class ExploradorPage {
  private readonly api = inject(ExploradorApi);
  private readonly saida = viewChild<ElementRef<HTMLElement>>('saida');
  private readonly entradaConsole = viewChild<ElementRef<HTMLInputElement>>('entradaConsole');
  private sequencia = 0;

  // ---------- SCAN ----------
  protected readonly busca = signal({ padrao: 'lab:*', limite: 200 });
  protected readonly buscaForm = form(this.busca, (b) => {
    required(b.padrao, { message: 'Informe um padrão (ex.: lab:*)' });
    min(b.limite, 1, { message: 'Mínimo 1' });
    max(b.limite, 1000, { message: 'Máximo 1000' });
  });
  protected readonly chaves = signal<Chave[] | null>(null);
  protected readonly filtroTipo = signal<string | null>(null);
  protected readonly chavesFiltradas = computed(() => {
    const tipo = this.filtroTipo();
    const lista = this.chaves() ?? [];
    return tipo ? lista.filter((c) => c.tipo === tipo) : lista;
  });
  protected readonly contagemPorTipo = computed(() => {
    const mapa = new Map<string, number>();
    for (const c of this.chaves() ?? []) mapa.set(c.tipo, (mapa.get(c.tipo) ?? 0) + 1);
    return [...mapa.entries()].sort((a, b) => a[0].localeCompare(b[0]));
  });

  // ---------- Valor ----------
  protected readonly selecionada = signal<ValorChave | null>(null);
  protected readonly confirmandoRemocao = signal(false);
  protected readonly erro = signal<string | null>(null);

  // ---------- Console ----------
  protected readonly console = signal({ comando: '' });
  protected readonly consoleForm = form(this.console);
  protected readonly saidaConsole = signal<LinhaConsole[]>([]);
  private readonly historico: string[] = [];
  private posicaoHistorico = 0;
  protected readonly exemplos = [
    'PING',
    'DBSIZE',
    'INFO keyspace',
    'TYPE lab:ranking',
    'ZRANGE lab:ranking 0 -1 WITHSCORES',
    'HGETALL lab:carrinho:ana',
    'OBJECT ENCODING lab:ranking',
    'MEMORY USAGE lab:ranking',
    'SET lab:teste "olá mundo" EX 60',
    'TTL lab:teste',
  ];

  protected readonly formatarTtl = formatarTtl;

  protected readonly comandos: ComandoDoc[] = [
    {
      comando: 'SCAN cursor MATCH p COUNT n',
      complexidade: 'O(1)/chamada',
      descricao: 'Itera o keyspace em lotes; repete até o cursor voltar a 0.',
    },
    {
      comando: 'TYPE chave',
      complexidade: 'O(1)',
      descricao: 'Tipo do valor: string, hash, list, set, zset, stream.',
    },
    {
      comando: 'TTL chave',
      complexidade: 'O(1)',
      descricao: 'Tempo de vida restante em segundos.',
    },
    {
      comando: 'GET / HGETALL / LRANGE / SMEMBERS / ZRANGE / XRANGE',
      complexidade: 'O(1) a O(N)',
      descricao: 'Leitura adequada a cada tipo.',
    },
    {
      comando: 'DEL chave',
      complexidade: 'O(N)',
      descricao: 'Remove; N = elementos de uma coleção.',
    },
    {
      comando: 'UNLINK chave',
      complexidade: 'O(1)',
      descricao: 'Remove em segundo plano — melhor para chaves enormes.',
    },
  ];

  constructor() {
    this.escanear();
    afterRenderEffect(() => {
      this.saidaConsole();
      const elemento = this.saida()?.nativeElement;
      if (elemento) elemento.scrollTop = elemento.scrollHeight;
    });
  }

  protected escanearForm(evento: Event): void {
    evento.preventDefault();
    submit(this.buscaForm, async () => {
      this.escanear();
      return undefined;
    });
  }

  protected escanear(): void {
    const { padrao, limite } = this.busca();
    this.erro.set(null);
    this.api.chaves(padrao, limite).subscribe({
      next: (r) => {
        this.chaves.set(r.dados);
        const atual = this.selecionada();
        if (atual && !r.dados.some((c) => c.chave === atual.chave)) this.selecionada.set(null);
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected abrir(chave: string): void {
    this.confirmandoRemocao.set(false);
    this.api.valor(chave).subscribe({
      next: (r) => this.selecionada.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected remover(): void {
    const atual = this.selecionada();
    if (!atual) return;
    if (!this.confirmandoRemocao()) {
      this.confirmandoRemocao.set(true);
      return;
    }
    this.confirmandoRemocao.set(false);
    this.api.remover(atual.chave).subscribe({
      next: () => {
        this.selecionada.set(null);
        this.escanear();
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected tipoVisual(tipo: string): TipoModulo | string {
    return TIPOS_CONHECIDOS.has(tipo) ? (tipo as TipoModulo) : 'sistema';
  }

  // ---------- Leitura tipada do valor ----------
  protected comoTexto(valor: unknown): string {
    if (typeof valor !== 'string') return JSON.stringify(valor, null, 2);
    try {
      return JSON.stringify(JSON.parse(valor), null, 2);
    } catch {
      return valor;
    }
  }

  protected comoHash(valor: unknown): [string, string][] {
    return Object.entries((valor ?? {}) as Record<string, string>);
  }

  protected comoLista(valor: unknown): string[] {
    return Array.isArray(valor) ? (valor as string[]) : [];
  }

  protected comoZset(valor: unknown): MembroZset[] {
    return Array.isArray(valor) ? (valor as MembroZset[]) : [];
  }

  protected comoStream(valor: unknown): EventoStream[] {
    return Array.isArray(valor) ? (valor as EventoStream[]) : [];
  }

  protected camposEvento(evento: EventoStream): string {
    return Object.entries(evento.campos)
      .map(([k, v]) => `${k}=${v}`)
      .join('  ');
  }

  // ---------- Console ----------
  protected async executar(evento: Event): Promise<void> {
    evento.preventDefault();
    const comando = this.console().comando.trim();
    if (!comando) return;
    this.historico.push(comando);
    this.posicaoHistorico = this.historico.length;
    this.console.set({ comando: '' });
    try {
      const r = await firstValueFrom(this.api.executar(comando));
      this.adicionarSaida(
        comando,
        r.dados.erro ? [`(error) ${r.dados.erro}`] : formatarResposta(r.dados.resposta),
        r.dados.erro ? 'erro' : 'ok',
      );
      if (!r.dados.erro && this.chaves() !== null) this.escanear();
    } catch (e) {
      const bloqueado = e instanceof HttpErrorResponse && e.status === 400;
      this.adicionarSaida(
        comando,
        [`(${bloqueado ? 'bloqueado' : 'erro'}) ${mensagemDeErro(e)}`],
        bloqueado ? 'bloqueado' : 'erro',
      );
    }
  }

  protected navegarHistorico(evento: KeyboardEvent): void {
    if (evento.key !== 'ArrowUp' && evento.key !== 'ArrowDown') return;
    if (!this.historico.length) return;
    evento.preventDefault();
    const passo = evento.key === 'ArrowUp' ? -1 : 1;
    this.posicaoHistorico = Math.min(
      this.historico.length,
      Math.max(0, this.posicaoHistorico + passo),
    );
    this.console.set({ comando: this.historico[this.posicaoHistorico] ?? '' });
  }

  protected usarExemplo(comando: string): void {
    this.console.set({ comando });
    this.entradaConsole()?.nativeElement.focus();
  }

  protected limparConsole(): void {
    this.saidaConsole.set([]);
  }

  private adicionarSaida(comando: string, linhas: string[], tipo: LinhaConsole['tipo']): void {
    this.saidaConsole.update((lista) =>
      [...lista, { id: ++this.sequencia, comando, linhas, tipo }].slice(-60),
    );
  }
}
