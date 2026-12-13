import { DatePipe } from '@angular/common';
import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { FormField, form, max, min, required } from '@angular/forms/signals';
import { Cidade, ClimaResultado, EntradaCache } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import {
  faixaLatencia,
  formatarDuracao,
  formatarTtl,
  larguraLatencia,
} from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { ComandoDoc, TabelaComandos } from '../../../shared/ui/tabela-comandos/tabela-comandos';
import { CacheApi } from '../cache-api';

interface Consulta {
  id: number;
  cidade: string;
  origem: ClimaResultado['origem'];
  duracaoMs: number;
}

interface EntradaViva extends EntradaCache {
  restante: number;
}

@Component({
  selector: 'app-cache-page',
  imports: [PaginaCabecalho, TabelaComandos, FormField, DatePipe],
  templateUrl: './cache-page.html',
  styleUrl: './cache-page.scss',
  host: { class: 'pagina', 'data-tipo': 'string' },
})
export class CachePage {
  private readonly api = inject(CacheApi);
  private sequencia = 0;

  protected readonly cidades = signal<Cidade[]>([]);
  protected readonly configuracao = signal({ ttl: 30 });
  protected readonly configForm = form(this.configuracao, (c) => {
    required(c.ttl, { message: 'Informe o TTL' });
    min(c.ttl, 5, { message: 'Mínimo de 5 segundos' });
    max(c.ttl, 300, { message: 'Máximo de 300 segundos' });
  });

  protected readonly consultando = signal<string | null>(null);
  protected readonly ultimo = signal<{ resultado: ClimaResultado; duracaoMs: number } | null>(null);
  protected readonly historico = signal<Consulta[]>([]);
  protected readonly erro = signal<string | null>(null);

  private readonly entradas = signal<EntradaCache[]>([]);
  private readonly recebidoEm = signal(Date.now());
  private readonly agora = signal(Date.now());
  private atualizandoSilencioso = false;

  /** TTL de cada chave descontado localmente a cada segundo (sem ir ao servidor). */
  protected readonly entradasVivas = computed<EntradaViva[]>(() => {
    const decorrido = Math.floor((this.agora() - this.recebidoEm()) / 1000);
    return this.entradas().map((e) => ({
      ...e,
      restante: e.ttlRestante < 0 ? e.ttlRestante : Math.max(0, e.ttlRestante - decorrido),
    }));
  });

  protected readonly emCache = computed(() => {
    const mapa = new Map<string, number>();
    for (const e of this.entradasVivas()) {
      if (e.restante !== 0) mapa.set(e.cidadeId, e.restante);
    }
    return mapa;
  });

  protected readonly formatarDuracao = formatarDuracao;
  protected readonly formatarTtl = formatarTtl;
  protected readonly larguraLatencia = larguraLatencia;
  protected readonly faixaLatencia = faixaLatencia;

  protected readonly comandos: ComandoDoc[] = [
    {
      comando: 'GET chave',
      complexidade: 'O(1)',
      descricao: 'Lê o valor; retorna nil se a chave não existe (cache miss).',
    },
    {
      comando: 'SET chave valor EX s',
      complexidade: 'O(1)',
      descricao: 'Grava o valor e o tempo de vida em uma única operação atômica.',
    },
    {
      comando: 'TTL chave',
      complexidade: 'O(1)',
      descricao: 'Segundos restantes; -1 = sem expiração, -2 = não existe.',
    },
    {
      comando: 'DEL chave',
      complexidade: 'O(1)*',
      descricao: 'Invalida o cache na hora. *O(1) para strings.',
    },
    {
      comando: 'SCAN 0 MATCH lab:cache:* ',
      complexidade: 'O(1)/chamada',
      descricao: 'Lista as chaves em cache sem bloquear o servidor.',
    },
  ];

  constructor() {
    this.api.cidades().subscribe({
      next: (lista) => this.cidades.set(lista),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
    this.atualizarEntradas();

    const relogio = setInterval(() => {
      this.agora.set(Date.now());
      // Quando alguma chave chega a 0, confirma no servidor que ela expirou.
      if (!this.atualizandoSilencioso && this.entradasVivas().some((e) => e.restante === 0)) {
        this.atualizarEntradas(true);
      }
    }, 1000);
    inject(DestroyRef).onDestroy(() => clearInterval(relogio));
  }

  protected consultar(cidade: Cidade): void {
    if (this.configForm().invalid()) {
      return;
    }
    this.consultando.set(cidade.id);
    this.erro.set(null);
    this.api.consultarClima(cidade.id, this.configuracao().ttl).subscribe({
      next: (r) => {
        this.ultimo.set({ resultado: r.dados, duracaoMs: r.duracaoMs });
        this.historico.update((lista) =>
          [
            {
              id: ++this.sequencia,
              cidade: cidade.nome,
              origem: r.dados.origem,
              duracaoMs: r.duracaoMs,
            },
            ...lista,
          ].slice(0, 8),
        );
        this.consultando.set(null);
        this.atualizarEntradas();
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.consultando.set(null);
      },
    });
  }

  protected invalidar(cidadeId: string): void {
    this.api.invalidar(cidadeId).subscribe({
      next: () => this.atualizarEntradas(),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected atualizarEntradas(silencioso = false): void {
    this.atualizandoSilencioso = silencioso;
    this.api.entradas(silencioso).subscribe({
      next: (r) => {
        this.entradas.set(r.dados);
        this.recebidoEm.set(Date.now());
        this.agora.set(Date.now());
        this.atualizandoSilencioso = false;
      },
      error: (e) => {
        if (!silencioso) this.erro.set(mensagemDeErro(e));
        // evita martelar o servidor se ele estiver fora do ar
        setTimeout(() => (this.atualizandoSilencioso = false), 5000);
      },
    });
  }
}
