import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, max, min, pattern, required, submit } from '@angular/forms/signals';
import {
  Observable,
  catchError,
  concatMap,
  firstValueFrom,
  map,
  of,
  range,
  throwError,
} from 'rxjs';
import { Contador, RateLimit, Resultado } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarTtl } from '../../../core/util/formatos';
import { criarRelogio, ttlRestante } from '../../../core/util/relogio';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { ComandoDoc, TabelaComandos } from '../../../shared/ui/tabela-comandos/tabela-comandos';
import { ContadoresApi } from '../contadores-api';

const NOME_VALIDO = /^[a-z0-9-]{1,30}$/;

interface Tentativa {
  id: number;
  status: number;
  dados: RateLimit;
}

@Component({
  selector: 'app-contadores-page',
  imports: [PaginaCabecalho, TabelaComandos, FormField],
  templateUrl: './contadores-page.html',
  styleUrl: './contadores-page.scss',
  host: { class: 'pagina', 'data-tipo': 'string' },
})
export class ContadoresPage {
  private readonly api = inject(ContadoresApi);
  private readonly agora = criarRelogio();
  private sequencia = 0;

  // ---------- Contadores ----------
  protected readonly contadores = signal<Contador[]>([]);
  protected readonly erroContadores = signal<string | null>(null);
  protected readonly novoContador = signal({ nome: '', passo: 1 });
  protected readonly novoForm = form(this.novoContador, (c) => {
    required(c.nome, { message: 'Dê um nome ao contador' });
    pattern(c.nome, NOME_VALIDO, { message: 'Use só minúsculas, números e hífen (até 30)' });
    min(c.passo, 1, { message: 'Passo mínimo: 1' });
    max(c.passo, 1000, { message: 'Passo máximo: 1000' });
  });

  // ---------- Rate limit ----------
  protected readonly regra = signal({ usuario: 'ana', limite: 5, janelaSegundos: 10 });
  protected readonly regraForm = form(this.regra, (r) => {
    required(r.usuario, { message: 'Informe o usuário' });
    pattern(r.usuario, NOME_VALIDO, { message: 'Use só minúsculas, números e hífen (até 30)' });
    min(r.limite, 1, { message: 'Limite mínimo: 1' });
    max(r.limite, 100, { message: 'Limite máximo: 100' });
    min(r.janelaSegundos, 1, { message: 'Janela mínima: 1 s' });
    max(r.janelaSegundos, 300, { message: 'Janela máxima: 300 s' });
  });
  protected readonly tentativas = signal<Tentativa[]>([]);
  protected readonly enviando = signal(false);
  protected readonly erroRate = signal<string | null>(null);
  private readonly ultimaEm = signal(Date.now());

  protected readonly ultima = computed(() => this.tentativas()[0] ?? null);
  protected readonly ttlJanela = computed(() => {
    const ultima = this.ultima();
    return ultima ? ttlRestante(ultima.dados.ttlRestante, this.ultimaEm(), this.agora()) : null;
  });
  protected readonly bloqueios = computed(
    () => this.tentativas().filter((t) => t.status === 429).length,
  );

  protected readonly formatarTtl = formatarTtl;

  protected readonly comandos: ComandoDoc[] = [
    {
      comando: 'INCR chave',
      complexidade: 'O(1)',
      descricao: 'Soma 1 e devolve o novo valor. Se a chave não existe, parte de 0.',
    },
    {
      comando: 'INCRBY chave n',
      complexidade: 'O(1)',
      descricao: 'Soma n (inteiro de 64 bits com sinal).',
    },
    {
      comando: 'DECR / DECRBY chave n',
      complexidade: 'O(1)',
      descricao: 'Subtrai; pode ficar negativo.',
    },
    {
      comando: 'MGET k1 k2 …',
      complexidade: 'O(N)',
      descricao: 'Lê vários valores numa só ida ao servidor.',
    },
    {
      comando: 'EXPIRE chave s NX',
      complexidade: 'O(1)',
      descricao: 'Define expiração só se a chave ainda não tiver uma.',
    },
    { comando: 'TTL chave', complexidade: 'O(1)', descricao: 'Quanto falta para a janela acabar.' },
  ];

  constructor() {
    this.carregarContadores();
  }

  protected carregarContadores(): void {
    this.api.listar().subscribe({
      next: (r) => this.contadores.set(r.dados),
      error: (e) => this.erroContadores.set(mensagemDeErro(e)),
    });
  }

  protected alterar(nome: string, passo: number): void {
    this.erroContadores.set(null);
    const chamada =
      passo >= 0 ? this.api.incrementar(nome, passo) : this.api.decrementar(nome, -passo);
    chamada.subscribe({
      next: (r) => this.substituir(r.dados),
      error: (e) => this.erroContadores.set(mensagemDeErro(e)),
    });
  }

  protected zerar(nome: string): void {
    this.api.remover(nome).subscribe({
      next: () => this.contadores.update((lista) => lista.filter((c) => c.nome !== nome)),
      error: (e) => this.erroContadores.set(mensagemDeErro(e)),
    });
  }

  protected criar(evento: Event): void {
    evento.preventDefault();
    submit(this.novoForm, async () => {
      const { nome, passo } = this.novoContador();
      try {
        const r = await firstValueFrom(this.api.incrementar(nome, passo));
        this.substituir(r.dados);
        this.novoContador.set({ nome: '', passo: 1 });
        this.novoForm().reset();
      } catch (e) {
        this.erroContadores.set(mensagemDeErro(e));
      }
      return undefined;
    });
  }

  private substituir(contador: Contador): void {
    this.contadores.update((lista) => {
      const existe = lista.some((c) => c.nome === contador.nome);
      const nova = existe
        ? lista.map((c) => (c.nome === contador.nome ? contador : c))
        : [...lista, contador];
      return nova.sort((a, b) => a.nome.localeCompare(b.nome));
    });
  }

  // ---------- Rate limit ----------
  protected enviar(quantidade: number): void {
    if (this.regraForm().invalid() || this.enviando()) {
      return;
    }
    this.enviando.set(true);
    this.erroRate.set(null);
    range(0, quantidade)
      .pipe(concatMap(() => this.umaRequisicao()))
      .subscribe({
        next: (t) => {
          this.tentativas.update((lista) => [t, ...lista].slice(0, 40));
          this.ultimaEm.set(Date.now());
        },
        error: (e) => {
          this.erroRate.set(mensagemDeErro(e));
          this.enviando.set(false);
        },
        complete: () => this.enviando.set(false),
      });
  }

  protected limparTentativas(): void {
    this.tentativas.set([]);
  }

  /** 200 e 429 viram o mesmo formato: o 429 é a resposta esperada quando o limite estoura. */
  private umaRequisicao(): Observable<Tentativa> {
    return this.api.requisicao(this.regra()).pipe(
      map((r) => ({ id: ++this.sequencia, status: 200, dados: r.dados })),
      catchError((e: unknown) => {
        if (e instanceof HttpErrorResponse && e.status === 429 && e.error?.dados) {
          const corpo = e.error as Resultado<RateLimit>;
          return of({ id: ++this.sequencia, status: 429, dados: corpo.dados });
        }
        return throwError(() => e);
      }),
    );
  }
}
